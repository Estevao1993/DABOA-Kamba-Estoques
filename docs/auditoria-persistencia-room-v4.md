# Auditoria da persistência Room/SQLite — fase 02

**Data da verificação:** 2026-10-26  
**Branch auditada:** `feat/fase-02-categorias`  
**Commit-base auditado:** `fc107b9527a85ef9068fd6e3df24d719afc11b39`  
**Âmbito:** versão Room 4, migrações, entidades do cadastro mestre, testes de migração e exportação de esquemas.  
**Resultado:** auditoria concluída; a persistência do cadastro mestre tem evidência de CI verde, mas a cobertura completa das migrações e a presença dos esquemas exportados não estão demonstradas. Não declarar esta etapa de persistência globalmente homologada.

## Evidência de execução existente

O workflow run `40291491536` (execução #93, commit `fc107b9`) concluiu com sucesso. Os passos reportados como bem-sucedidos incluem testes unitários, compilação das fontes de testes instrumentados, execução de testes instrumentados no emulador Android e compilação debug. O job de publicação experimental foi ignorado. A consulta de artefactos desse run devolveu uma lista vazia; portanto, não há APK/relatórios disponíveis nessa execução por meio dos artefactos consultados.

## Estado do esquema

O ficheiro `app/src/main/java/com/daboa/kamba/estoques/data/local/AppDatabase.kt` (blob `5871fc27b117ebcd65556561c0ab42125a1ce24a`) declara:
- `version = 4`;
- `exportSchema = true`;
- entidades de autenticação, categorias, setores e produtos;
- migrações explícitas `MIGRATION_1_2`, `MIGRATION_2_3` e `MIGRATION_3_4`;
- registo das três migrações no construtor da base de dados.

O `app/build.gradle.kts` (blob `c115f08a7a56169959e80121667b293ed4dba9aa`) configura o KSP com `room.schemaLocation = "$projectDir/schemas"`. Contudo, a árvore recursiva do commit auditado não apresentou ficheiros/caminhos de schema Room versionados. A tentativa anterior de obter `app/schemas/com.daboa.kamba.estoques.data.local.AppDatabase/4.json` também devolveu 404. Isto comprova que o esquema esperado não foi localizado no repositório nesse caminho; não prova, por si só, se a causa é uma regra de ignore, falta de geração ou outro caminho. É necessário resolver e verificar esse ponto.

## Matriz de cobertura das migrações

| Transição | Alteração confirmada no código | Teste encontrado | Resultado da auditoria |
|---|---|---|---|
| 1 → 2 | Cria `stock_categories` e índice único sobre `name_normalized` | Não foi identificado teste de migração dedicado nos ficheiros de teste examinados. Os testes de autenticação usam Room in-memory na versão atual e não demonstram esta transição. | Cobertura de migração não demonstrada. |
| 2 → 3 | Cria `stock_sectors` e índice único sobre `name_normalized` | `SectorRepositoryInstrumentedTest.migrationFromVersion2CreatesSectorsAndProductsAndPreservesCategories` começa numa base v2 e aplica 2→3 e 3→4 em sequência. | Coberta apenas no percurso combinado v2→v4; não isola a transição. |
| 3 → 4 | Cria `stock_products`, índices de categoria/nome/código normalizado e FK para categoria com RESTRICT | O mesmo teste cria uma base v2, aplica ambas as migrações e verifica tabela, índices, FK e `foreign_key_check`. | Evidência útil para o percurso combinado v2→v4, mas não isola 3→4. |

O teste combinado também verifica a preservação de uma categoria já existente durante a passagem v2→v4. Os testes de repositório de categorias, setores e produtos usam bases in-memory da versão atual e não substituem testes de migração a partir de esquemas históricos.

## Coerência de entidades e migração 3 → 4

A entidade `ProductEntity` e a migração 3→4 concordam nos campos essenciais observados: identificador, nome normalizado, código opcional e normalizado, categoria obrigatória, unidade-base, tipo de quantidade, estado ativo e timestamps. A FK de `category_id` para `stock_categories(id)` declara RESTRICT para atualização e eliminação. A migração cria índices para categoria, nome normalizado e código normalizado único.

O cadastro de produtos não armazena saldo e não cria movimentos, em coerência com o âmbito documental desta fase. A validação funcional de unidades/precisão permanece política documental e não está implementada apenas por existir `base_unit` e `quantity_type`.

## Lacunas e ações para fechar a etapa de persistência

1. **Esquemas Room:** identificar por que `app/schemas` não aparece versionado, confirmar regras de ignore e obter o JSON gerado pelo Room/KSP, sem o fabricar manualmente. Rever e versionar o esquema aprovado no local configurado, se essa for a convenção escolhida.
2. **Migração 1→2:** criar teste a partir de uma base v1 realista, verificar a criação de categorias/índice e preservar os dados preexistentes de autenticação.
3. **Migração 2→3:** adicionar teste isolado da transição v2→v3, incluindo tabela/índice e preservação dos dados anteriores.
4. **Migração 3→4:** adicionar teste isolado da transição v3→v4, verificando colunas, índices, FK RESTRICT e integridade referencial. Manter também o teste combinado v2→v4 como proteção de percurso.
5. **Verificação final:** executar o workflow na branch que contém as correções, confirmar testes unitários, instrumentados e compilação, inspecionar os relatórios reais e confirmar que os esquemas gerados estão presentes no commit.

## Conclusão

A auditoria desta etapa está registada. A migração 3→4 tem implementação coerente com as entidades examinadas e há um teste instrumentado que valida o percurso combinado v2→v4; a execução #93 passou. Ainda assim, a etapa **não pode ser declarada tecnicamente fechada** enquanto a exportação/versionamento do esquema Room e a cobertura isolada das transições 1→2, 2→3 e 3→4 não forem resolvidos e verificados por CI. Nenhuma alteração de código foi feita durante a recolha destas evidências.
