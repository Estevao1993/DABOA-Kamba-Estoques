# Decisão arquitetural — Backup e restauro local V1

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Estado:** DECISÃO DE ENGENHARIA ADOTADA PARA IMPLEMENTAÇÃO CONTROLADA  
**Branch:** `feat/backup-restore-v1`  
**Base:** Room 4, aplicação Android nativa  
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

## 2. Conteúdo atual conhecido (Room 4)

A implementação inicial deve classificar explicitamente:
- `auth_users`: incluir os verificadores criptográficos e metadados de conta; nunca credenciais em claro.
- `auth_audit_events`: incluir como histórico local de auditoria, sem segredos.
- `auth_security_state`: excluir; estado de bloqueio/relógio anti-abuso é transitório e específico da instalação.
- `stock_categories`: incluir.
- `stock_sectors`: incluir.\n- `stock_products`: incluir, preservando código opcional, categoria referenciada, unidade-base, tipo de quantidade e estado ativo/inativo.

Qualquer tabela que apareça depois desta decisão exige atualização do contrato lógico, adaptador, validação e testes antes de ser considerada abrangida pelo backup.

## 3. Snapshot lógico e validação

- O snapshot terá versão própria, independente de `AppDatabase.version`.
- Serialização determinística UTF-8, com campos e ordenação definidos pelo formato.
- Cada coleção terá limites explícitos de contagem e tamanho; o parser nunca alocará memória usando comprimentos não validados.
- Validar IDs únicos, índices únicos normalizados, referências, tipos, limites temporais e campos obrigatórios antes de iniciar a transação de restauro.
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

A codificação exata dos inteiros, campos e offsets está fixada em `docs/formato-envelope-backup-v1.md` e `docs/formato-snapshot-backup-v1.md`; os vetores golden e a interoperabilidade continuam como gate de teste.

## 5. Restauração transacional e recuperação após crash

**Decisão final de implementação:** substituir apenas as tabelas geridas pelo backup dentro de uma única transação Room/SQLite na base ativa. Não fazer troca de ficheiros SQLite.

Esta opção é mais segura e simples para o esquema atual: Room/SQLite já fornece atomicidade transacional, inclusive através do WAL/journal. Uma interrupção antes do commit faz o SQLite recuperar a transação anterior; depois do commit, a restauração está concluída. Evita renames de ficheiros, problemas de sidecars WAL/SHM, e uma janela de indisponibilidade entre bases.

Fluxo obrigatório:
1. Descriptografar e autenticar o ficheiro completo antes de abrir qualquer transação de escrita.
2. Validar integralmente versão, campos, limites, IDs únicos, nomes normalizados e a presença de pelo menos um administrador inicial ativo.
3. Mapear todos os registos para entidades Room antes de iniciar a transação.
4. Iniciar `Room.withTransaction`.
5. Apagar apenas as tabelas incluídas no snapshot e inserir o novo conjunto, mantendo a ordem que respeita dependências.
6. Preservar `auth_security_state`: o estado de bloqueio/relógio anti-abuso é local à instalação e não é transportado no backup.
7. Ler novamente todos os registos dentro da mesma transação e comparar todos os campos e bytes de hash/salt com o snapshot esperado.
8. Executar `PRAGMA integrity_check` e `PRAGMA foreign_key_check` antes do commit.
9. Só retornar sucesso depois de `withTransaction` terminar sem exceção.
10. Qualquer erro antes do commit aborta a transação e deixa todas as tabelas anteriores intactas.

O importador não deve executar I/O externo, pedir permissões, navegar SAF ou atualizar UI dentro da transação. O ficheiro é autenticado e validado previamente. A transação deve ser curta e não pode incluir PBKDF2/AES.

**Limite de prova:** testes com exceção injetada antes do commit provam o rollback transacional funcional. Para declarar resistência a encerramento abrupto, adicionar teste instrumentado de recuperação SQLite/WAL em processo interrompido ou evidência equivalente de crash-recovery em API 26 e 35. Não afirmar atomicidade por rename de ficheiros, porque essa abordagem foi descartada.

## 6. Gating de implementação

**Gate A — contrato e vetores:** especificação binária fechada, vetores golden independentes e testes de limites.

**Gate B — KDF:** calibração válida em API 26 e API 35; run atual de calibração é inconclusivo porque API 26 falhou por timeout de boot do emulador e API 35 ainda não tinha terminado na última leitura. Não usar esse run para escolher o custo produtivo.

**Gate C — restore/crash:** prova de rollback com falha injetada antes do commit, persistência após reabertura e recuperação de WAL/journal após encerramento abrupto em API 26 e 35.

**Gate D — dados:** round-trip de utilizadores, auditoria, categorias, setores e produtos; validar FK produto→categoria e prova CI de que entidade persistente não classificada falha.

**Gate E — Android CI:** instrumentação em API 26 e API 35, mais testes unitários determinísticos e artefactos/logs auditáveis.

## 7. Critérios de não regressão

- Backup inválido, frase-senha incorreta, tag/AAD alterada, ficheiro truncado ou versão desconhecida nunca altera a base ativa.
- Qualquer falha antes do commit da transação de restore deixa todas as tabelas anteriores intactas; crash-recovery SQLite/WAL deve ser comprovado em API 26 e 35.
- Não há logs de frases-senha, chaves, payload ou conteúdo pessoal.
- Não há alterações a regras de estoque, saldos ou movimentos.
- Não há APK/release experimental durante esta fase.
- `main` permanece intocada; todo o trabalho ocorre nesta branch.

## 8. Estado

A decisão de engenharia fecha os princípios arquiteturais para prosseguir com implementação e testes controlados. Não equivale a aprovação funcional final, nem prova que backup/restauro já funciona. A fase só será concluída depois de todos os gates e evidências GitHub Actions estarem verdes.


## 9. Pré-condições do emulador Android na CI

A validação instrumentada só pode instalar e executar testes depois de o emulador concluir o boot e o serviço Android `package` estar efetivamente disponível. O check deve rejeitar explicitamente `not found` e confirmar que `cmd package list packages` responde antes de iniciar a instalação/testes. Falhas de arranque do serviço devem preservar logcat e diagnóstico de `dumpsys package`; não devem ser classificadas como falhas dos testes criptográficos ou de restauro. Este gate é exercitado nas APIs 26 e 35.
