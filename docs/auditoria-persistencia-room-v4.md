# Auditoria da persistência Room/SQLite — fase 02

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Auditoria inicial:** 2026-10-26  
**Atualização de evidências:** 2026-10-28  
**Branch de referência:** `feat/fase-02-categorias`  
**Commit de referência após PR #11:** `3172afa01dbd5a7d885862c7eea454b3a57897ed`  
**Âmbito:** Room v4, migrações 1→2, 2→3 e 3→4, esquema exportado e testes instrumentados.  
**Estado atual:** as lacunas específicas identificadas na auditoria inicial foram posteriormente tratadas e verificadas por CI. Isto fecha o âmbito técnico desta auditoria de esquema/migrações; **não equivale à homologação global da persistência nem da aplicação**.

## 1. Histórico e correção do estado anterior

A auditoria inicial, baseada no commit `fc107b9527a85ef9068fd6e3df24d719afc11b39` e na execução #93 (`40291491536`), registou corretamente, naquele momento, que o schema JSON não tinha sido localizado e que os testes dedicados das três transições não estavam demonstrados.

Esse resultado é histórico e foi superado por alterações posteriores. Não deve ser usado como descrição do estado atual sem esta atualização.

## 2. Estado do esquema Room

- O banco declara Room versão 4 e `exportSchema = true`.
- A configuração KSP aponta para `app/schemas`.
- O esquema versionado atual está em `app/schemas/com.daboa.kamba.estoques.data.local.AppDatabase/4.json`.
- O blob do schema confirmado no repositório é `5d775eaf92f769e2967dbf2dc1c0f1af8a3e6e32`.
- A execução de CI #108 confirmou a verificação do schema Room v4 sem divergência e executou o passo de publicação/upload do schema.

Assim, a ausência de schema relatada em 26 de outubro deixou de ser uma lacuna no estado atual verificado.

## 3. Matriz de cobertura das migrações

| Transição | Teste instrumentado | Verificações principais | Estado |
|---|---|---|---|
| 1 → 2 | `migration1To2DirectlyCreatesCategoriesAndPreservesAuthentication()` | Aplica diretamente `MIGRATION_1_2`; verifica criação de categorias/índice e preservação dos dados de autenticação. | Coberta por teste dedicado; CI #107 passou. |
| 2 → 3 | `migration2To3DirectlyCreatesSectorsAndPreservesCategories()` | Aplica diretamente `MIGRATION_2_3`; verifica criação de setores/índice e preservação das categorias. | Coberta por teste dedicado; CI #107 passou. |
| 3 → 4 | `migrationFromVersion3CreatesProductsAndPreservesExistingMasterData()` | Parte de uma base v3; aplica `MIGRATION_3_4`; verifica preservação de categorias/setores, tabela e índices de produtos, FK com RESTRICT e `PRAGMA foreign_key_check`. | Coberta por teste dedicado; a suite instrumentada passou na CI #108. |

Os testes dedicados foram adicionados/confirmados na branch principal da fase 02 e executados pela CI associada. O teste 3→4 também verifica os elementos centrais da integridade referencial. A cobertura descrita aqui refere-se às verificações explícitas desses testes; não afirma que todos os cenários possíveis de migração ou todos os comportamentos dos repositórios estejam cobertos.

## 4. Evidência de CI e integração

### PR #11 — testes diretos de migração

- PR: `test: cobrir transições SQL das migrações Room v4`.
- Commit da branch de testes: `9b4b26b9ad5d8cd1421a0ccf40ec5e17cdb246c8`.
- CI #107, run ID `40622269256`: sucesso.
- O PR #11 foi integrado na branch `feat/fase-02-categorias` pelo merge commit `3172afa01dbd5a7d885862c7eea454b3a57897ed`.

### Verificação após integração

- CI #108, run ID `40623623843`, executada sobre o merge commit `3172afa01dbd5a7d885862c7eea454b3a57897ed`: sucesso.
- Os passos observados incluíram testes unitários, compilação das fontes de testes instrumentados, testes instrumentados no emulador Android, compilação debug e verificação do schema Room v4.
- O upload do schema foi executado. A publicação experimental do APK foi ignorada, conforme esperado; não é evidência de falha.
- Esta atualização não afirma que foi produzido um APK de distribuição por essa execução.

## 5. Limites da conclusão

Com base nos ficheiros, testes e execuções de CI identificados acima, as três transições Room v4 e a presença/verificação do schema versionado já têm evidência positiva. Portanto, as lacunas específicas apontadas pela auditoria de 26 de outubro podem ser consideradas resolvidas dentro do âmbito definido.

Isto **não** demonstra, por si só:
- homologação global de toda a persistência da aplicação;
- cobertura de todos os dados históricos, esquemas alternativos ou cenários de corrupção;
- validação funcional completa dos repositórios de categorias, setores e produtos;
- homologação dos movimentos de stock, inventário ou outras fases ainda fora deste âmbito;
- publicação ou validação de um APK de distribuição.

## Conclusão

**Âmbito desta auditoria: fechado com evidência de CI**, limitado à existência do schema Room v4 versionado, à verificação desse schema e aos testes instrumentados dedicados das transições 1→2, 2→3 e 3→4. A execução #108 passou no commit de integração `3172afa01dbd5a7d885862c7eea454b3a57897ed`.

A conclusão antiga de que essas lacunas permaneciam abertas foi preservada como histórico, mas substituída pelo estado atual comprovado. Não foram alterados código da aplicação, entidades, SQL de migração ou comportamento funcional nesta atualização documental.
