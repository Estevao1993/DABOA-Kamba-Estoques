# Contrato técnico proposto — Backup e restauro local V1

**Estado:** PROPOSTA PARA REVISÃO — NÃO APROVADA  
**Âmbito:** contrato funcional e técnico para cópias locais/offline.  
**Gate:** este documento não autoriza implementação, alteração do esquema Room, migrações, APK ou publicação.

## 1. Objetivos e invariantes
1. Backup iniciado explicitamente por utilizador com permissão própria.
2. Cópia portátil entre instalações/dispositivos compatíveis, sem conta, servidor ou nuvem.
3. Conteúdo cifrado e autenticado antes de sair do armazenamento privado da aplicação.
4. Restauro nunca substitui dados válidos antes de validar integralmente o ficheiro e preparar o conjunto restaurado.
5. Falha em qualquer fase deixa a base ativa anterior utilizável e intacta.
6. Sucesso só depois de confirmar gravação/commit e reabrir/verificar a base restaurada.
7. Backup/restauro não altera regras de estoque nem cria movimentos de ajuste.

## 2. Estratégia de conteúdo: snapshot lógico versionado
**Proposta:** exportar um snapshot lógico canónico da aplicação, em vez de copiar diretamente ficheiros SQLite abertos (.db, -wal, -shm).

Isto evita depender do estado físico de WAL/SHM, permite migrar o formato independentemente do Room e permite importar para um esquema mais recente através de adaptadores explícitos.

O snapshot é produzido a partir de leitura consistente, dentro de transação de leitura/snapshot suportada pela persistência. A aplicação coordena operações concorrentes e fixa o instante lógico da cópia.

Inclui todos os dados de negócio persistidos e implementados na versão de origem: categorias, setores, produtos, unidades/conversões, lotes, saldos/movimentos, inventários/conferências, auditoria e configurações, à medida que existirem. Inclui metadados de origem (versão da aplicação, versão do esquema lógico, instante UTC e identificador aleatório da cópia). Registos locais de utilizadores e verificadores/hash de credenciais só serão incluídos se forem necessários para preservar a administração local; nunca PINs/senhas em texto simples.

Exclui sessões, tokens, cache, logs/diagnósticos, chaves Android Keystore e segredos vinculados ao dispositivo. A lista de entidades incluídas é versionada e testada: entidade nova não pode ser silenciosamente omitida.

## 3. Ficheiro e envelope criptográfico
Formato proposto: envelope binário próprio, com cabeçalho pequeno em claro e payload integralmente cifrado.

Cabeçalho com codificação e ordem de bytes fixas:
- magic bytes: DABOABKP;
- versão maior/menor do envelope;
- identificador do formato do payload;
- identificador do perfil KDF;
- número de iterações PBKDF2, limitado a perfis permitidos;
- salt aleatório de 16 bytes;
- nonce GCM aleatório de 12 bytes;
- comprimento do ciphertext/tag em campo de largura fixa.

O cabeçalho completo, exatamente como gravado, é AAD do AES-GCM. O ciphertext inclui tag de autenticação de 128 bits. Qualquer alteração do cabeçalho ou conteúdo causa falha de autenticação. Campos desconhecidos, comprimentos inválidos, versões futuras e valores fora dos limites são rejeitados antes de alocar recursos com base no valor declarado.

### 3.1 Derivação e cifra
- AES-256-GCM.
- PBKDF2-HMAC-SHA256, primitiva já validada isoladamente em Android API 26 e API 35.
- Salt criptograficamente aleatório de 16 bytes, único por cópia.
- Nonce aleatório de 12 bytes, nunca reutilizado com a mesma chave.
- Tag de 128 bits.
- Frase-senha própria do backup, escolhida pelo utilizador; não reutilizar automaticamente a senha/PIN de login.
- Normalização Unicode NFC e UTF-8, definida no formato para interoperabilidade.
- Sem chave fixa, senha padrão, backdoor ou recuperação pelo suporte.

O teste anterior usou 600.000 iterações como candidato experimental. Esse número NÃO fica aprovado como parâmetro final. A versão do formato identifica um perfil KDF; os parâmetros finais serão calibrados em aparelhos Android representativos, com limites explícitos para impedir consumo arbitrário de CPU. O valor fica no cabeçalho e autenticado como AAD.

### 3.2 Papel do Android Keystore
Keystore não será a única chave de cifragem do ficheiro portátil: uma chave não exportável vinculada ao aparelho impediria restauro noutro dispositivo. Pode proteger segredos locais auxiliares, mas não substitui a frase-senha do backup.

## 4. Destino e permissões
- Android Storage Access Framework (SAF): seletor do sistema para escolher onde criar/abrir o ficheiro.
- Não pedir permissão ampla de armazenamento quando SAF for suficiente.
- Nome sugerido: DABOA-backup-AAAA-MM-DD_HH-mm-ss.dab.
- Extensão/nome/data não provam autenticidade.
- Só anunciar conclusão após terminar a escrita, fechar o descritor e verificar o resultado possível através do URI concedido.
- Temporários ficam em armazenamento privado e são apagados em sucesso/falha.

## 5. Fluxo de criação
1. Verificar permissão específica de backup e reautenticar quando a política exigir.
2. Pedir frase-senha e confirmação.
3. Escolher destino SAF.
4. Coordenar operações concorrentes e capturar snapshot lógico consistente.
5. Validar completude e serializar payload; rejeitar referências inconsistentes.
6. Gerar salt/nonce novos, derivar chave e cifrar com AES-GCM e AAD do cabeçalho.
7. Escrever em temporário privado, validar comprimento/estrutura e copiar para destino.
8. Fechar/verificar escrita; limpar buffers sensíveis e temporários.
9. Registar auditoria sem frase-senha, chave ou conteúdo.

Se o provider SAF não garantir escrita atómica, não alegar atomicidade. Não declarar sucesso antes da conclusão da verificação disponível.

## 6. Fluxo de restauro sem substituição parcial
1. Verificar permissão específica de restauro e exigir confirmação explícita de substituição.
2. Escolher ficheiro via SAF.
3. Ler cabeçalho com limites estritos; rejeitar magic, versões, IDs, comprimentos e parâmetros inválidos/desconhecidos.
4. Pedir frase-senha e derivar chave com perfil permitido.
5. Autenticar/decifrar o ficheiro completo. Senha errada, corrupção ou AAD alterada falham sem expor detalhes criptográficos.
6. Validar payload completo: versão lógica, entidades obrigatórias, limites, integridade referencial, unicidade, consistência de movimentos e ausência de campos proibidos.
7. Migrar snapshot por cadeia explícita para formato lógico atual; nunca migrar destrutivamente a base ativa.
8. Construir base temporária isolada, aplicar constraints e verificar integridade e reabertura.
9. Coordenar fecho dos acessos à base ativa e preservar cópia de recuperação em armazenamento privado.
10. Substituir base ativa por operação controlada, com rollback se instalação, reabertura ou verificação falhar.
11. Confirmar que a app abre e consulta a base restaurada; só então remover temporários de recuperação.
12. Registar ator, instante, origem/versão, resultado e ID da operação; nunca a frase-senha.

A implementação deve definir mecanismo compatível com Room, WAL, processos e ciclo de vida Android. Se não for possível provar rollback fiável, o restauro não pode substituir a base ativa.

## 7. Compatibilidade, migração e conflitos
- Versão maior do envelope desconhecida: rejeitar sem alterar dados.
- Versão antiga conhecida: aceitar apenas com leitor explícito e testado.
- Snapshot antigo: migrar por cadeia determinística e testada.
- Versão futura/desconhecida: rejeitar sem alterar dados.
- Nunca fazer downgrade automático do esquema ativo.
- Restauro substitui o conjunto local após confirmação; não faz merge automático.
- Avisar sobre a data da cópia e sobre perda de alterações posteriores; recomendar backup atual antes de restaurar.

## 8. Frase-senha esquecida
Não existe recuperação nem bypass. Sem frase-senha correta, o conteúdo não pode ser restaurado. Explicar isto antes da criação e recomendar guardar a frase-senha num gestor seguro, separado do ficheiro.

## 9. Segurança operacional
- Nunca registar frase-senha, chave derivada, payload ou conteúdo sensível em Logcat, analytics ou auditoria.
- Limpar buffers sensíveis assim que possível e limitar cópias em memória.
- Limitar tamanho do ficheiro, cabeçalho, parâmetros KDF, quantidade de objetos e tamanho de strings.
- Tratar interrupção, falta de espaço, URI revogado, provider indisponível e processo encerrado como falhas.
- Ficheiro inválido/malicioso nunca altera a base ativa.
- Não confiar em nome, extensão, data ou metadados externos.

## 10. Critérios de aceitação obrigatórios
Os testes devem chamar classes produtivas de exportação, envelope, KDF, cifra, parser, validação, migração e restauro — não reconstruir primitivas diretamente nos testes.

- Round-trip de todas as entidades incluídas, com comparação determinística.
- API 26 e API 35, e versões representativas adicionais antes da distribuição.
- Frase-senha incorreta; ciphertext/tag corrompidos; alteração de cada campo AAD.
- Salt/nonce ausente, comprimento inválido, truncagem e dados anexados.
- Versão antiga suportada e versão futura rejeitada.
- Parâmetros KDF fora da allowlist rejeitados antes da derivação.
- Snapshot sob operações concorrentes e prova de consistência.
- Falha de I/O, falta de espaço, URI revogado e interrupção durante criação.
- Falha em cada fase do restauro, incluindo fecho/troca/reabertura; prova de rollback.
- Base ocupada, WAL, migração de esquema e ficheiro grande.
- Prova de que logs/auditoria não contêm segredos.
- Teste de cobertura falha se entidade persistida não estiver classificada no snapshot.

Guardar SHA do commit, workflow/run, APIs, contagens, logs e artefactos sem dados reais.

## 11. Decisões recomendadas para fechar o contrato

| Tema | Proposta | Estado |
|---|---|---|
| Formato | Snapshot lógico versionado + envelope binário autenticado | Recomendada; aguarda revisão |
| Destino | SAF, ficheiro escolhido pelo utilizador | Recomendada; aguarda revisão |
| Proteção | Frase-senha própria + PBKDF2-HMAC-SHA256 + AES-256-GCM | Recomendada; aguarda revisão |
| PBKDF2 | Perfil versionado e calibrado; 600.000 apenas candidato de teste | Calibração pendente |
| Keystore | Não é a chave única do backup portátil | Recomendada |
| Restauro | Validar/staging e troca controlada com rollback | Recomendada; prova técnica necessária |
| Retenção | Sem retenção automática pela app; utilizador gere os ficheiros | Recomendada; confirmar UX |
| Conflito | Substituição após aviso; sem merge automático | Recomendada; aguarda revisão |
| Permissões | Permissões distintas para backup e restauro, menor privilégio | Recomendada; integrar na matriz |

## 12. Gate e limites
Este contrato só fica aprovado após revisão expressa do proprietário das decisões da secção 11 e da política de permissões. Calibração KDF e prova de troca/rollback são gates técnicos antes da implementação produtiva.

Até lá, não criar serviços produtivos de backup/restauro, não alterar entidades/esquema/migrações Room, não declarar a capacidade implementada e não criar APK/release para esta capacidade.

**Estado final:** proposta preparada para revisão; não aprovada e não implementada.
