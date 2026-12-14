# Protótipo isolado de migração Room v4 → v5

**Projeto:** DABOA Kamba Estoques  
**Estado:** plano de execução e critérios de aceitação — sem alteração da aplicação principal  
**Branch:** `test/room-v4-v5-migration-prototype`  
**Base:** `feat/backup-restore-v1` @ `5bc56f1986c3fb5065a26143f26c72ecf36b57a9`  
**Schema de origem:** `app/schemas/com.daboa.kamba.estoques.data.local.AppDatabase/4.json`  
**Schema v4 identityHash:** `61086d78822bfbd6886520dc29207056`

## 1. Objetivo

Construir uma experiência isolada que prove, com a base Room v4 real do projeto, que uma migração incremental para a futura versão 5 preserva integralmente os dados existentes e não inventa movimentos ou saldos históricos.

Este protótipo não pode ser usado como migração de produção nem alterar `:app`, a base de dados instalada ou a branch principal.

## 2. Contrato de origem confirmado

O schema Room v4 contém exatamente estas seis tabelas:

| Tabela | Chave primária | Preservação exigida |
|---|---|---|
| `auth_users` | `id TEXT` | Todos os campos, incluindo hashes, salts e flags |
| `auth_audit_events` | `id INTEGER AUTOINCREMENT` | Todos os eventos e IDs |
| `auth_security_state` | `id INTEGER` | Todos os valores de segurança locais |
| `stock_categories` | `id TEXT` | Todos os campos e unicidade normalizada |
| `stock_sectors` | `id TEXT` | Todos os campos e unicidade normalizada |
| `stock_products` | `id TEXT` | Todos os campos, FK de categoria e índices |

A origem da verdade para os tipos, nulabilidade, índices e FK é o JSON v4 versionado no repositório, não uma reconstrução manual baseada apenas nas classes Kotlin.

## 3. Regra de segurança para o protótipo

Não criar uma migração v4→v5 definitiva enquanto o contrato físico v5 mantiver decisões normativas em aberto. Em particular, a secção 16.10 da especificação v0.7 mantém pendentes limites numéricos, cutoff de inventário, estados, retenção de auditoria, bootstrap de ADMIN e validação de schema Room/índices parciais.

O trabalho deve separar:
1. **Fixture e baseline v4:** reproduzir o schema v4 real e semear dados determinísticos.
2. **Contrato mínimo de migração experimental:** apenas depois de fechar os campos e defaults da versão v5 que serão efetivamente testados.
3. **Migração experimental:** adicionar estruturas novas sem apagar, reescrever ou reinterpretar os dados v4.
4. **Verificação:** comparar origem e destino e testar integridade/reabertura.

Nenhuma tabela, coluna ou movimento de domínio pode ser inventado para aparentar uma migração concluída.

## 4. Fixture representativa obrigatória

A base v4 preenchida deve conter, no mínimo:
- dois utilizadores, incluindo o administrador inicial; usar hashes e salts sintéticos de teste, nunca credenciais reais;
- eventos de auditoria com utilizador existente e com `user_id NULL`;
- estado de segurança com valores não nulos e `blocked_until_utc_millis NULL`, além de um cenário com valor preenchido;
- pelo menos duas categorias;
- pelo menos dois setores;
- produtos com e sem código, categorias distintas, ambos os tipos `CONTAVEL` e `MENSURAVEL`, e todos os campos de data/estado preenchidos;
- relações válidas entre produtos e categorias.

Também deve existir uma fixture v4 vazia, criada com o schema exportado.

## 5. Verificações obrigatórias

### 5.1 Preservação integral
- Comparar contagens de linhas por tabela antes/depois.
- Comparar todos os campos de cada linha, incluindo BLOBs de `password_hash` e `password_salt` byte a byte.
- Preservar IDs de auditoria e a semântica AUTOINCREMENT.
- Confirmar que `auth_security_state` não é apagada, reinicializada nem substituída.
- Preservar nomes normalizados, códigos nulos e flags.
- Confirmar que setores não são convertidos automaticamente em localizações.

### 5.2 Integridade SQLite
- `PRAGMA foreign_key_check` sem resultados.
- `PRAGMA integrity_check` com resultado `ok`.
- Verificar índices únicos e índices de pesquisa do schema de origem.
- Reabrir a base com Room após a migração e forçar validação do schema.
- Confirmar versão 5 e identidade Room esperada para o destino quando o schema v5 estiver fechado.

### 5.3 Atomicidade e falhas
- Forçar falha depois de pelo menos uma operação DDL e confirmar rollback integral.
- Confirmar que a versão da base não avança em caso de falha.
- Repetir abertura depois do rollback e confirmar que a base v4 continua utilizável.
- Não usar `fallbackToDestructiveMigration`.

### 5.4 Ausência de dados fictícios
- Nenhuma linha em ledger ou movimento histórico é criada a partir de produtos v4.
- Nenhum saldo é inferido.
- Nenhuma localização ou lote é inferido a partir de setor/categoria/produto.
- Produtos v4 preservam os atributos de origem; defaults novos só serão aceites quando forem formalmente definidos e testados.

## 6. Ambientes de execução

Executar testes instrumentados em:
- Android API 26 — mínimo suportado.
- Android API 35 — ambiente Android recente já validado pelo protótipo Room/SQLite.

O workflow deve compilar, executar instrumentação, imprimir relatórios XML/HTML e guardar os artefactos de ambos os ambientes.

## 7. Critérios de conclusão

O protótipo só pode ser considerado aprovado quando:
1. a fixture v4 vazia migra sem erro;
2. a fixture v4 preenchida migra preservando integralmente as seis tabelas;
3. os BLOBs de autenticação e `auth_security_state` são preservados;
4. FK, integridade, índices e reabertura Room passam em API 26 e API 35;
5. o rollback de falha induzida é comprovado;
6. os relatórios XML mostram zero falhas, erros e testes ignorados;
7. os artefactos e SHA do commit testado ficam registados;
8. uma revisão confirma que nenhuma migração foi aplicada à aplicação principal.

## 8. Fora do âmbito desta fase

- Implementar entidades de domínio v5 completas.
- Alterar `AppDatabase` da aplicação.
- Criar ou inferir saldos iniciais.
- Alterar backup/restore V1 ou implementar V2.
- Integrar a branch ou publicar APK de produção.

## 9. Próxima sequência de trabalho

1. Fechar, na especificação, os defaults de migração e os campos mínimos que entram no primeiro schema v5.
2. Criar o módulo de teste isolado com a fixture exata do schema v4.
3. Executar primeiro os testes de baseline e preservação da fixture.
4. Implementar a migração experimental somente no módulo isolado.
5. Executar API 26 e API 35 e rever os relatórios antes de qualquer decisão sobre a aplicação principal.
