# Decisão arquitetural — Backup e restauro local V1

**Estado:** DECISÃO DE ENGENHARIA ADOTADA PARA IMPLEMENTAÇÃO CONTROLADA  
**Branch:** `feat/backup-restore-v1`  
**Base:** Room 3, aplicação Android nativa  
**Data:** 2026-11-03  
**Limite:** esta decisão não declara a funcionalidade implementada nem autoriza publicação.

## 1. Decisões fechadas

1. O backup será um **snapshot lógico versionado**, não uma cópia direta da base SQLite ativa.
2. O ficheiro terá envelope binário próprio, com cabeçalho de formato estrito e payload integralmente autenticado/cifrado.
3. A cifra será AES-256-GCM, nonce aleatório de 12 bytes e tag de 128 bits. O cabeçalho binário exato será fornecido como AAD.
4. A chave será derivada de uma frase-senha exclusiva do backup com PBKDF2-HMAC-SHA256 e salt aleatório de 16 bytes. A frase-senha não será reutilizada automaticamente do login/PIN.
5. O formato terá identificador de perfil KDF. O leitor aceitará apenas perfis explicitamente permitidos; nunca aceitará iterações arbitrárias indicadas pelo ficheiro.
6. 600.000 iterações permanece **candidato experimental**, não parâmetro produtivo aprovado. O código de produção não pode fixar esse valor até haver calibração reproduzível em dispositivos representativos e decisão documentada.
7. Android Keystore não será a única chave do backup portátil. Nenhuma chave vinculada ao dispositivo será necessária para recuperar o ficheiro noutro dispositivo.
8. SAF será a interface de escolha de origem/destino. Não será pedida permissão ampla de armazenamento quando SAF for suficiente.
9. Restauro será substituição integral após confirmação explícita; não haverá merge automático nem criação de movimentos de ajuste.
10. Não haverá downgrade automático do esquema Room. Snapshot mais recente/desconhecido será rejeitado sem tocar na base ativa.
11. Dados locais de utilizadores e verificadores (hash, salt, esquema e custo) serão incluídos para preservar o acesso administrativo entre instalações; PIN/senha em texto simples, sessões, tokens, estado transitório de bloqueio, chaves Keystore e caches serão excluídos.
12. A lista de tabelas/entidades será uma allowlist explícita e testada. A adição de entidade persistente sem classificação deve fazer o teste de cobertura falhar.

## 2. Conteúdo inicial conhecido (Room 3)

A implementação inicial deve classificar explicitamente:
- `auth_users`: incluir os verificadores criptográficos e metadados de conta; nunca credenciais em claro.
- `auth_audit_events`: incluir como histórico local de auditoria, sem segredos.
- `auth_security_state`: excluir; estado de bloqueio/relógio anti-abuso é transitório e específico da instalação.
- `stock_categories`: incluir.
- `stock_sectors`: incluir.

Qualquer tabela que apareça depois desta decisão exige atualização do contrato lógico, adaptador, validação e testes antes de ser considerada abrangida pelo backup.

## 3. Snapshot lógico e validação

- O snapshot terá versão própria, independente de `AppDatabase.version`.
- Serialização determinística UTF-8, com campos e ordenação definidos pelo formato.
- Cada coleção terá limites explícitos de contagem e tamanho; o parser nunca alocará memória usando comprimentos não validados.
- Validar IDs únicos, índices únicos normalizados, referências, tipos, limites temporais e campos obrigatórios antes de criar qualquer base temporária.
- O snapshot deve ser capturado num ponto consistente. A implementação deve impedir operações concorrentes de escrita durante a exportação ou usar transação de leitura consistente comprovada.
- Payload desconhecido, entidade não classificada, versão futura ou campo obrigatório ausente resulta em rejeição.

## 4. Envelope binário

Contrato de alto nível:
- Magic: ASCII `DABOABKP`.
- Versão maior/menor do envelope.
- ID do formato lógico.
- ID do perfil KDF e parâmetros definidos por esse perfil.
- Salt: 16 bytes.
- Nonce GCM: 12 bytes.
- Comprimento do ciphertext/tag: inteiro unsigned de largura fixa e byte order definido.
- Ciphertext seguido da tag GCM de 16 bytes (conforme representação do provider, sem duplicação).
- Cabeçalho integral, exatamente como armazenado, é AAD.

O parser valida magic, versão, IDs, perfil KDF, limites de tamanho, comprimentos e ausência de bytes finais antes de derivar a chave ou iniciar a cifra. A versão maior desconhecida é rejeitada. A autenticação falhada não revela se a causa foi frase-senha incorreta ou adulteração.

A codificação exata dos inteiros, campos e offsets será fixada por constantes e vetores binários golden tests antes da implementação do leitor/escritor.

## 5. Restauração transacional e recuperação após crash

A base ativa nunca será aberta a partir de dados parcialmente restaurados.

Fluxo obrigatório:
1. Descriptografar e autenticar todo o ficheiro antes de tocar no banco ativo.
2. Validar completamente o snapshot.
3. Construir um banco Room temporário isolado, com nome distinto, no mesmo diretório de banco da aplicação.
4. Aplicar constraints e verificar contagens, índices, integridade SQLite e reabertura pelo Room.
5. Fechar todas as instâncias Room e confirmar checkpoint/ausência de WAL pendente antes da troca.
6. Criar uma cópia de recuperação do banco ativo e persistir um journal de recuperação com operação e fase.
7. Substituir o banco por operações de rename no mesmo filesystem, com journal durável e diretório sincronizado quando suportado.
8. Reabrir e verificar a base instalada antes de marcar a operação como concluída.
9. Remover a cópia de recuperação apenas depois da verificação final.
10. Se o processo reiniciar com journal incompleto, a rotina de recuperação deve restaurar a cópia anterior ou concluir a troca de forma determinística **antes de qualquer acesso a Room**.

A substituição de dois nomes de ficheiro não é presumida atómica como conjunto. A segurança depende do journal, das fases idempotentes e do recovery executado antes de `AppDatabase.getInstance`. Se a ordem de inicialização atual não puder garantir esse gate, a funcionalidade não pode ser ativada.

WAL/SHM, journal, banco temporário, cópia anterior e journal de recuperação terão regras explícitas de limpeza. Nenhum ficheiro temporário será apagado enquanto o recovery depender dele.

## 6. Gating de implementação

**Gate A — contrato e vetores:** especificação binária fechada, vetores golden independentes e testes de limites.

**Gate B — KDF:** calibração válida em API 26 e API 35; run atual de calibração é inconclusivo porque API 26 falhou por timeout de boot do emulador e API 35 ainda não tinha terminado na última leitura. Não usar esse run para escolher o custo produtivo.

**Gate C — restore/crash:** prova por testes de falha injetada em cada transição do journal, incluindo encerramento abrupto entre renames, antes de habilitar restauro.

**Gate D — dados:** round-trip de todas as entidades classificadas e prova de que entidade persistente não classificada falha no teste.

**Gate E — Android CI:** instrumentação em API 26 e API 35, mais testes unitários determinísticos e artefactos/logs auditáveis.

## 7. Critérios de não regressão

- Backup inválido, frase-senha incorreta, tag/AAD alterada, ficheiro truncado ou versão desconhecida nunca altera a base ativa.
- Qualquer falha/interrupção durante restore deixa o banco anterior recuperável e disponível após recovery.
- Não há logs de frases-senha, chaves, payload ou conteúdo pessoal.
- Não há alterações a regras de estoque, saldos ou movimentos.
- Não há APK/release experimental durante esta fase.
- `main` permanece intocada; todo o trabalho ocorre nesta branch.

## 8. Estado

A decisão de engenharia fecha os princípios arquiteturais para prosseguir com implementação e testes controlados. Não equivale a aprovação funcional final, nem prova que backup/restauro já funciona. A fase só será concluída depois de todos os gates e evidências GitHub Actions estarem verdes.
