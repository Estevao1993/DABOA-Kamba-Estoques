# 07. Room, SQLite e estratégia de migrações

## 7.1 Estrutura de AppDatabase

A futura estrutura da base em Room deve seguir esta organização:

- `AppDatabase` com `entities = [ ... ]`
- `version = X` a ser definida na implementação final
- `exportSchema = true` em ambiente de desenvolvimento

## 7.2 Organização recomendada por domínio

- `data/dao/`
- `data/entity/`
- `data/converter/`
- `data/migration/`
- `data/repository/`
- `data/typeconverter/`

## 7.3 Entidades e DAOs

### DAOs recomendados

- `EstabelecimentoDao`
- `ArmazemDao`
- `SectorDao`
- `LocalizacaoDao`
- `CategoriaDao`
- `ProdutoDao`
- `ApresentacaoDao`
- `ConversaoDao`
- `LoteDao`
- `UsuarioDao`
- `PerfilDao`
- `PermissaoDao`
- `SessaoEstoqueInicialDao`
- `MovimentoEstoqueDao`
- `TransferenciaDao`
- `InventarioSessaoDao`
- `InventarioContagemDao`
- `AuditoriaDao`
- `BackupDao`

### Consultas críticas

- saldo por produto/localização
- saldo por lote
- histórico de movimentos por produto
- contagens e divergências por sessão
- transferências por estado
- auditoria por entidade e data

## 7.4 Room relationships

Usar `@Entity`, `@ForeignKey`, `@Index`, `@TypeConverters` e `@Relation` conforme necessário. Um desenho tipicamente recomendado:

- `@Entity` para catálogo e operações
- `@Relation` apenas para consultas de leitura
- evitar duplicação em entidades de projeção de saldo

## 7.5 Estratégia de tipos e conversão

- usar `Int` para valores escalares de quantidade em unidade-base
- usar `String` para timestamps ISO-8601 ou `Long` epoch em ms
- usar `TypeConverter` para serializar JSON de payloads de auditoria ou offline
- usar `@JvmInline` e wrappers de domínio apenas na camada de domínio, nunca em base como `Float`

## 7.6 Estratégia de migrações

### Regra geral

- cada alteração de esquema deve ter uma `Migration` explícita
- migrações devem ser testadas em ambiente de integração
- qualquer alteração em `table` ou `column` deve manter compatibilidade com histórico

### Recomendações estruturais

- `Migration(1,2)` etc, cada com `execSQL`
- nunca reescrever dados históricos em migração sem intenção explícita
- qualquer coluna de snapshot ou referência deve ser tratada como imutável a partir do momento de gravação

## 7.7 Versionamento do esquema

- `version` da base deve ser incrementada sempre que houver mudança do schema
- `fallbackToDestructiveMigration()` não deve ser usado na V1.0 em ambientes de produção
- a aplicação deve registrar e validar esquema ativo

## 7.8 Tratamento de dados históricos

- manter histórico de conversões e movimentos
- separar “estado atual” de “histórico lógico”
- não apagar ou sobrepor registros antigos ao alterar um fator ou ajuste

## 7.9 Testes de migração

Os testes de migração devem incluir:

- criação do esquema antigo
- inserção de dados de amostra
- execução da migração
- verificação de `SELECT` dos dados históricos
- validação de chaves estrangeiras e `UNIQUE`

## 7.10 Consultas críticas e desempenho

- índices em produto, local, lote, data_operacao e estado
- consultas por intervalo de tempo devem usar `BETWEEN` com índice
- evitar consultas sem filtro em `movimentos_estoque`
- usar `LIMIT` e paginação em listagens de eventos

## 7.11 Recomendação final

A base deve ser desenhada para serem simples as operações de entrada, saída, transferência, inventário e auditoria. O armazenamento definitivo deve seguir o desenho do modelo físico proposto, mas sem alterar o código actual da app Main.
