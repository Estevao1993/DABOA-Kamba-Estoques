# 07. Room, SQLite e estratégia de migrações

## 7.1 Estrutura de AppDatabase

A futura estrutura da base em Room deve seguir esta organização:

- `AppDatabase` com entidades agrupadas por domínio
- `version = X` a definir na implementação final
- `exportSchema = true` em ambiente de desenvolvimento

## 7.2 Organização recomendada por domínio

- `data/entity/`
- `data/dao/`
- `data/converter/`
- `data/migration/`
- `data/repository/`
- `data/typeconverter/`

## 7.3 Entidades e DAOs recomendados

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
- `UsuarioPermissaoDao`
- `EstoqueInicialSessaoDao`
- `EstoqueInicialItemDao`
- `MovimentoEstoqueDao`
- `MovimentoLinhaDao`
- `TransferenciaDao`
- `TransferenciaEtapaDao`
- `MovimentoDependenciaDao`
- `InventarioSessaoDao`
- `InventarioContagemDao`
- `InventarioDivergenciaDao`
- `AjusteEstoqueDao`
- `ReversaoMovimentoDao`
- `AuditoriaDao`
- `BackupDao`
- `OfflineEventDao`

## 7.4 Estrutura das relações em Room

- `@Entity` para as tabelas do livro de stock e catálogo
- `@Relation` apenas em queries de leitura ou união de dados
- `@ForeignKey` em todas as tabelas com relacionamento
- `@Index` em campos de pesquisa, filtro, ordenação e chave estrangeira
- nenhuma tabela deve duplicar a fonte de verdade de stock

## 7.5 Representação decimal exacta em Room

- usar `Int` ou `Long` para quantidades em escala fixa
- nunca usar `Float` ou `Double` em entidades relacionadas a stock
- usar `TypeConverter` para serializar valores fora do núcleo, quando necessário
- em valores de domínio real, a lógica de conversão deve permanecer em camada de domínio

## 7.6 Estratégia de migrações

### Regra geral

- cada alteração de esquema deve ter uma `Migration` explícita
- qualquer alteração em tabela, coluna ou chave deve ser testada
- `fallbackToDestructiveMigration()` não deve ser usado em produção

### Regras esperadas

- `Migration(1,2)` para cada mudança de esquema
- preservar colunas críticas, sobretudo snapshots, FK e referências históricas
- não apagar colunas com dados históricos sem migração explícita

## 7.7 Versionamento do esquema

- `version` do esquema deve ser incrementada em cada alteração de schema
- `exportSchema = true` deve ser usado para diffs de schema aprovados
- as migrações devem ser testadas antes da integração na app

## 7.8 Tratamento de dados históricos

- manter histórico de conversões e movimentos
- separar “estado atual” de “histórico lógico”
- não sobrepor registros antigos ao mudar factor de conversão ou ajustar divergência

## 7.9 Testes de migração

Os testes devem cobrir:

- criação do esquema antigo
- inserção de dados de amostra
- execução da migração
- validação de `SELECT` em dados históricos
- validação de `UNIQUE`, `FK` e índices

## 7.10 Consultas críticas e desempenho

- índices em `produto_id`, `lote_id`, `data_operacao`, `estado`, `transferencia_id`
- paginação em listagens de eventos por data
- filtros por intervalo com `BETWEEN` sobre coluna indexada
- evitar leituras sem filtro em `movimentos_estoque`

## 7.11 Recomendação final

A base deve ser desenhada para manter a integridade do livro de movimentos e a compatibilidade de migração. O desenho físico proposto deve ser visto como uma proposta documental e não como implementação em código.
