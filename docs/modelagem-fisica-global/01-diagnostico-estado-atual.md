# 01. Diagnóstico do estado actual

## 1.1 Sumário executivo

A main do repositório foi analisada no SHA `c2622bd28d9ee3613440105f078455fd4d49309a`. O estado actual confirma que a base tecnológica foi aprovada e que as políticas de negócio essenciais foram consolidadas documentalmente. No entanto, o esquema físico da base de dados continua sem aprovação final.

A revisão documental foi ajustada para remover ambiguidade na estrutura de movimentos, transferências e reversões. A proposta física mantém o escopo documental e separa claramente o que está consolidado do que é apenas recomendação técnica a validar.

## 1.2 Estado da main

### Decisão funcional consolidada

- Android nativo
- Kotlin
- Jetpack Compose
- SQLite local com Room como tecnologia-base
- Funcionamento essencial offline
- Autenticação local e controlo de acesso local
- Modelo lógico de unidades e conversões documentado e integrado

### Decisão funcional ainda pendente ou dependente de validação

- matriz detalhada de permissões por operação
- lotes obrigatórios e regras de validade/FEFO por produto
- reversões com movimentos posteriores dependentes
- ordenação temporal em operação offline
- correção e desativação de produtos
- backup/restauro detalhado e seguro
- precisão excepcional acima de 3 casas decimais

### Estrutura já existente na main

Com base na análise documental, a main contém:

- documentação formal dos requisitos
- consolidação de decisões operacionais
- modelo lógico de quantidades e conversões
- propostas de políticas de saldo, conferência, inventário e reversões

Não há evidência na main de entidades Room completas, DAOs, AppDatabase final, migrações aprovadas, nem testes de persistência implementados.

### Estrutura existente apenas noutras branches

A branch `feat/fase-02-produtos-arquitetura` mostra um ponto de partida de produto com campos como `base_unit` e `quantity_type` e uma `AppDatabase` v4. Esse material não demonstra integração em main e não cobre a totalidade do modelo físico proposto.

## 1.3 Diagnóstico por categoria

### 1.3.1 Produtos, categorias e sectores

- requisito documental presente
- ausência de estrutura física final na main
- necessidade de separar produto, categoria, estabelecimento, armazém, sector e localização lógica

### 1.3.2 Unidades e conversões

- concluído documentalmente: unidade-base explícita por produto, factor exacto e sem arredondamento silencioso
- falta de esquema físico SQL/Room para tipos, constraints, snapshots históricos e integrações

### 1.3.3 Quantidades e precisão

- decisão documental: contáveis inteiros; mensuráveis até 3 casas decimais
- necessidade de fixar representação exacta em SQLite
- recomendação: usar `INTEGER` escalado; nunca `REAL`, `FLOAT` ou `DOUBLE` para stock

### 1.3.4 Movimentos e reversões

- regra documental: movimentos confirmados não são apagados nem alterados silenciosamente
- recomendação: reversão via evento compensatório com ligação ao original
- esta proposta reforça que a reversão não é um “estado” que substitui o movimento original

### 1.3.5 Inventário e conferência

- contagem e ajuste mantêm-se separados
- conferência usa corte temporal explícito
- estrutura física deve preservar o corte, evitando sobrescrita de eventos anteriores

### 1.3.6 Utilizadores, permissões e auditoria

- requisito presente, mas não fechado em matriz detalhada
- necessidade de modelo de utilizadores, papéis, autorizações e log de auditoria

### 1.3.7 Offline e temporalidade

- os requisitos reconhecem operação essencial offline
- a persistência deve preservar ordem interna, hora local e identificadores estáveis
- recomendação: evitar dependência exclusiva do relógio do dispositivo

## 1.4 Estratificação entre decisões

### 1.4.1 Decisões funcionais consolidadas

- operações offline
- base tecnológica Room/SQLite
- unidade-base por produto
- conversões explícitas e versionadas
- movimentos confirmados imutáveis
- conferência com corte temporal
- regra diferenciada para saldo negativo

### 1.4.2 Decisões ainda pendentes

- permissões detalhadas por operação
- lote obrigatório e regras FEFO/validade por produto
- autoaprovação e segunda aprovação
- regras de backup/restauro
- integração final do relógio e da ordenação temporal
- critérios finais de homologação

### 1.4.3 Estrutura já existente no código da main

- documentação e decisões
- sem implementação final de Room

### 1.4.4 Estrutura apenas noutras branches

- entidade de produto parcial
- `AppDatabase` de branch de desenvolvimento
- sem prova de integração em main

### 1.4.5 Proposta nova

A estrutura física abaixo documentada é uma proposta técnica a validar, não um estado já aprovado.


## 1.5 Actualização de diagnóstico — branches de desenvolvimento, 2026-11-01

A análise da main em c2622bd permanece um retrato histórico da linha principal. A inspecção posterior das branches identificou uma fundação de catálogo mais avançada: feat/fase-02-categorias@6b3e09e contém AppDatabase Room v4, cadeia de migrações 1→2→3→4 e schema exportado v4; o CI desse SHA terminou com sucesso no run 40654352486. Os principais ficheiros AppDatabase, ProductRepository, ProductManagementScreen e ProductRepositoryInstrumentedTest têm blobs idênticos aos encontrados em feat/fase-02-produtos-arquitetura@ae10faf, cujo CI push terminou com sucesso no run 40289629502.

A branch feat/fase-02-setores@4757fa0 permanece em Room v3 e não contém o catálogo de produtos v4. As branches categorias e produtos têm histórico divergente (31 commits à frente / 20 atrás no compare observado), pelo que não se deve executar merge automático. A branch de categorias é usada apenas como baseline de leitura provisória; não houve integração.

O schema v4 exportado contém seis tabelas de autenticação e catálogo (auth_users, auth_audit_events, auth_security_state, stock_categories, stock_sectors, stock_products). Não contém ainda o modelo físico global de estabelecimentos/armazéns/localizações, lotes, movimentos, transferências, inventário, permissões com escopo ou backup/restauro. Categorias não têm estabelecimento_id, sectores não têm armazem_id e produtos usam base_unit TEXT com category_id FK simples. A evolução global terá de partir de v4 com migração compatível, preservando dados e bloqueando qualquer mapeamento legado ambíguo.

O relatório detalhado e os SHAs/blob hashes estão em 11-reconciliacao-branches-e-room-v4.md. O esquema físico global continua NÃO APROVADO; não foram alterados ficheiros Kotlin, executados testes nesta branch documental, nem efectuado merge/release.


## 1.6 Prevalência das decisões consolidadas — 2026-11-02

As secções 1.2–1.4 são um retrato histórico da main no SHA indicado e não devem ser usadas como lista actual de decisões pendentes. A baseline funcional PO-01 a PO-13 está fechada nos documentos de decisão e na secção 10.8 de 10-pendencias-decisoes-pendentes.md. O estado Room v4 mais recente conhecido é o descrito na secção 1.5 e no documento 11. O modelo físico candidato está no documento 12 e o resultado da revisão integrada no documento 13. O modelo continua NÃO APROVADO; a presença do candidato não autoriza implementação global nem merge.
