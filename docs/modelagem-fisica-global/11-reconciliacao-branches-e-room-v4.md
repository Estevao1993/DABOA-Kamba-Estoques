# Reconciliação técnica das branches e estado Room — DABOA Kamba Estoques

**Data da consulta:** 2026-11-01  
**Branch documental:** docs/modelagem-fisica-global-2026-11-01  
**Natureza:** diagnóstico read-only; nenhuma branch foi integrada, reescrita ou apagada.

## 1. Referências observadas

| Branch | HEAD observado | Estado Room observado | Evidência Actions mais recente consultada |
|---|---|---|---|
| feat/fase-02-categorias | 6b3e09e93baae00dad7c509f338121ff754ac1dc | AppDatabase v4; MIGRATION_1_2, 2_3 e 3_4; schema exportado 4.json | run 40654352486 — completed/success, push, SHA 6b3e09e |
| feat/fase-02-produtos-arquitetura | ae10fafbd69bd3b2001c7a247c0864d5971aa147 | AppDatabase v4; mesma cadeia 1→2→3→4 | run 40289629502 — completed/success, push, SHA ae10faf |
| feat/fase-02-setores | 4757fa04a41e430562bda97a5e9f82a38ebc3092 | AppDatabase v3; categorias e sectores; sem migração de produtos v3→v4 | run 40125469859 — completed/success, pull_request, SHA 4757fa0 |

Os resultados acima demonstram que existiram execuções Actions concluídas com sucesso para os SHAs indicados. Não substituem uma nova execução no SHA documental actual nem provam que todos os testes planeados para o modelo global existam.

## 2. Comparação entre categorias e produtos

A comparação GitHub entre feat/fase-02-categorias e feat/fase-02-produtos-arquitetura devolveu histórico divergente (31 commits à frente e 20 atrás, relativamente ao ponto de comparação; merge-base 9fa92888ec5b49f4e14d46e57f8f3132447ab95c). Isto impede tratar uma branch como simples fast-forward da outra.

Apesar da divergência histórica, os seguintes artefactos de código foram lidos nas duas branches e têm o mesmo blob SHA, portanto o conteúdo actual é idêntico:

- AppDatabase.kt — 5871fc27b117ebcd65556561c0ab42125a1ce24a
- ProductRepository.kt — 558aac8a50acf58c2acd5a169433013035b19568
- ProductManagementScreen.kt — d57e5577e4885d5518cf28abc0ca13bed9ae7d89
- ProductRepositoryInstrumentedTest.kt — 7e23c0175f39881321d81617e44d8fb45023154e

A branch feat/fase-02-categorias contém também app/schemas/com.daboa.kamba.estoques.data.local.AppDatabase/4.json (blob 5d775eaf92f769e2967dbf2dc1c0f1af8a3e6e32). O caminho equivalente não foi encontrado na branch de produtos durante esta consulta; por isso, a branch de categorias oferece a evidência documental Room v4 mais completa.

A comparação reporta diferenças adicionais em workflow, README, AuthPreparationScreen, testes de sectores e documentos. Estas diferenças têm de ser revistas antes de qualquer integração; não devem ser descartadas com um merge automático.

## 3. Estado da branch de sectores

feat/fase-02-setores está em Room v3 e não contém ProductEntity/ProductRepository nem MIGRATION_3_4. A branch de categorias já contém sectores, produtos, AppDatabase v4 e migração contínua. Assim, feat/fase-02-setores é referência histórica para a implementação de sectores, mas não é baseline adequada para continuar o modelo físico integrado.

## 4. Baseline de código recomendada para a modelagem

Para leitura e reconciliação do estado implementado, adoptar provisoriamente feat/fase-02-categorias no SHA 6b3e09e como baseline de evidência, porque reúne Room v4, schema exportado v4, catálogo de categorias/sectores/produtos e uma execução Actions concluída com sucesso. A branch feat/fase-02-produtos-arquitetura mantém-se como linha divergente a reconciliar; não se declara descartada nem integrada.

Esta selecção é apenas uma referência de análise, não uma decisão de merge. Nenhuma branch deve ser fundida ou apagada sem autorização específica.

## 5. Limites encontrados face ao modelo físico global

O código v4 observado implementa autenticação, categorias, sectores e cadastro de produtos. O AppDatabase contém AuthUserEntity, AuthAuditEventEntity, AuthSecurityStateEntity, CategoryEntity, SectorEntity e ProductEntity. ProductEntity guarda nome/código normalizados, categoria, unidade-base, tipo de quantidade e estado activo.

Não foram observadas, nestas entidades v4, as tabelas globais propostas para estabelecimentos/armazéns/localizações, lotes, estoque inicial, livro de movimentos/linhas, transferências/trânsito, inventário/contagens/divergências/ajustes, permissões com escopo, auditoria operacional geral ou backup/restauro. Portanto, Room v4 é uma fundação de catálogo, não a implementação do modelo físico global.

Há ainda uma diferença conceptual relevante: ProductEntity actual guarda base_unit como texto e quantity_type, enquanto a proposta global usa unidade-base referenciada e precisão/configuração por produto. A evolução terá de preservar dados e desenhar migração explícita; não se deve alterar a entidade actual por simples alinhamento documental.

## 6. Decisão de coordenação e próximos passos

1. Usar feat/fase-02-categorias@6b3e09e como baseline de leitura para modelar a integração futura, sem merge.
2. Reconciliar as diferenças exclusivas de workflow, AuthPreparationScreen, testes e documentação entre categorias e produtos.
3. Confirmar o schema exportado v4 contra as entidades e MIGRATION_3_4; a presença do JSON é evidência de exportação, não prova de testes de migração completos.
4. Produzir o esquema físico candidato como evolução versionada a partir de Room v4, preservando autenticação, categorias, sectores e produtos existentes.
5. Mapear cada entidade proposta para migração, constraints, triggers, índices, DAO/repositório e testes Room instrumentados.
6. Só depois da revisão integrada e aprovação formal do esquema físico iniciar implementação global.

**Conclusão:** há uma fundação funcional Room v4 com CI de branch bem-sucedido, mas o modelo físico global ainda não está implementado. A divergência histórica das branches é real, porém os principais ficheiros actuais de catálogo são idênticos nas branches de categorias e produtos. Não foi efectuado merge, alteração de código, build ou teste nesta auditoria.

## 5.1 Leitura do schema exportado Room v4

O ficheiro exportado app/schemas/com.daboa.kamba.estoques.data.local.AppDatabase/4.json foi lido e analisado. Declara schemaVersion 4 e identityHash 61086d78822bfbd6886520dc29207056, com seis tabelas: auth_users, auth_audit_events, auth_security_state, stock_categories, stock_sectors e stock_products.

- auth_users guarda credenciais derivadas (hash/salt/esquema/custo), estado e timestamps; não contém PIN em texto claro.
- auth_audit_events guarda tipo, actor opcional, instante UTC e código de resultado.
- auth_security_state guarda tentativas, janela, bloqueio e último instante observado.
- stock_categories tem nome normalizado único, mas não tem estabelecimento_id.
- stock_sectors tem nome normalizado único, mas não tem armazem_id nem relação a estabelecimento.
- stock_products tem category_id obrigatório com FK RESTRICT para stock_categories, base_unit como TEXT, quantity_type e código normalizado único; não tem estabelecimento_id, precisão_decimal, unidade-base referenciada ou exigência de lote.

Isto confirma lacunas de propriedade e granularidade relativamente ao modelo global: a migração futura terá de introduzir estabelecimento, armazém, sector ligado a armazém, localização, unidade-base/precisão e lote de forma compatível. A migração não pode inferir relações que não existiam sem estratégia explícita e testada; se a correspondência de registos legados for ambígua, deve bloquear e encaminhar para revisão conforme PO-13.

O schema JSON confirma a estrutura exportada; não substitui a validação de MigrationTestHelper nem a execução instrumentada das migrações reais.


## 7. Estratégia de migração compatível — DEC-FIS-ID-01

A modelagem global adopta PK/FK TEXT UUID para entidades de domínio, preservando os IDs já existentes em auth_users, stock_categories, stock_sectors e stock_products. auth_audit_events e auth_security_state são preservadas. A entidade conceptual utilizadores corresponde à tabela física auth_users; categorias/sectores/produtos correspondem a stock_categories/stock_sectors/stock_products.

A proposta de evolução é faseada: 4→5 cria escopo institucional, armazém/localização e unidades, atribuindo os registos legados a um estabelecimento/armazém placeholder único marcado para revisão; 5→6 cria lotes, abertura, movimentos e trânsito; 6→7 cria inventário, permissões, aprovações, auditoria geral, backup e offline. Nenhuma quantidade/movimento é inventada, porque v4 não tem livro de stock. Unidades legadas são mapeadas apenas para códigos suportados (un, kg, g, L, mL, m); qualquer código desconhecido ou integridade ambígua bloqueia migração e exige revisão.

Os números 5–7 são plano candidato, não schema aprovado. A cadeia final terá schemas exportados e MigrationTestHelper por passo, sem fallback destrutivo.
