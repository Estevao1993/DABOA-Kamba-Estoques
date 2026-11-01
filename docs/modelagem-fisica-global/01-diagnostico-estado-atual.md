# 01. Diagnóstico do estado actual

## 1.1 Sumário executivo

A main do repositório foi analisada no SHA `c2622bd28d9ee3613440105f078455fd4d49309a`. O estado actual confirma que a base tecnológica foi aprovada e que as políticas de negócio essenciais foram consolidadas documentalmente. Contudo, o esquema físico da base de dados continua sem aprovação final.

O repositório mostra documentação robusta em `docs/`, mas sem implementação Room no código principal da main. A análise das branches revelou implementações parciais em branches de desenvolvimento, especialmente `feat/fase-02-produtos-arquitetura`, sem integração demonstrada na main.

## 1.2 Estado da main

### Decisão funcional consolidada

- Android nativo
- Kotlin
- Jetpack Compose
- SQLite local com Room como tecnologia-base
- Funcionamento essencial offline
- Autenticação local e controlo de acesso local
- Modelo lógico de unidades e conversões já documentado e integrado

### Decisão funcional ainda pendente ou dependente de validação

- Matriz detalhada de permissões por operação
- Lotes obrigatórios e regras de vencimento por produto
- Reversões com movimentos posteriores dependentes
- Ordenação temporal em operação offline
- Correção e desativação de produtos
- Backup/restauro detalhado e seguro
- Precisão excepcional acima de 3 casas decimais

### Estrutura já existente na main

Com base na análise documental, a main contém:

- documentação formal dos requisitos
- consolidação de decisões operacionais
- modelo lógico de quantidades e conversões
- propostas de políticas de saldo, conferência, inventário e reversões

Não há evidência na main de entidades Room completas, DAOs, AppDatabase final, migrações aprovadas ou testes de persistência implementados.

### Estrutura existente apenas noutras branches

A branch `feat/fase-02-produtos-arquitetura` mostra um ponto de partida de produto com campos como `base_unit` e `quantity_type`, e uma `AppDatabase` versão 4. No entanto, esse material não é evidência de integração em main e não cobre o conjunto de requisitos do modelo físico global.

## 1.3 Diagnóstico por categoria

### 1.3.1 Produtos, categorias e sectores

- Requisito documental presente
- Ausência de estrutura física final na main
- Necessidade de separar produto, categoria, armazém, sector e localização lógica

### 1.3.2 Unidades e conversões

- Conclusão documental: unidade-base explícita por produto, factor exacto, ausência de arredondamento oculto
- Falta de esquema físico SQL/Room que fixe tipos, constraints e snapshots históricos

### 1.3.3 Quantidades e precisão

- Definido o princípio: contáveis inteiros; mensuráveis até 3 casas decimais
- Necessário definir a estrutura física exacta: tipo `INTEGER`, `TEXT` com escala, ou `NUMERIC`/`REAL` com validação
- Recomendação técnica: evitar `Float`/`Double` em qualquer camada de domínio

### 1.3.4 Movimentos e reversões

- Reconhecida a regra: movimentos confirmados não são apagados ou alterados silenciosamente
- Recomendação: criar compensação por evento de reversão com ligação ao movimento original

### 1.3.5 Inventário e conferência

- Contagem deve ser separada do ajuste
- A conferência usa corte temporal explícito e delta aplicado ao saldo corrente
- A estrutura física deve preservar o corte e evitar sobrescrita de eventos anteriores

### 1.3.6 Utilizadores, permissões e auditoria

- Requisito presente, mas não fechado em matriz de permissões detalhada
- Necessidade de modelo de utilizadores, papéis, autorizações e log de auditoria

### 1.3.7 Offline e temporalidade

- Os requisitos reconhecem operação essencial offline
- O modelo físico deve preservar hora local, ordem interna e identificadores estáveis
- Recomendação: evitar dependência exclusiva do relógio do dispositivo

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
- lote obrigatório e regras FEFO/validade
- autoaprovação e segunda aprovação
- regras de backup/restauro
- integração final do relógio e da ordenação temporal
- critérios finais de homologação

### 1.4.3 Estrutura já existente no código da main

- documentação e decisões
- sem implementação final de Room

### 1.4.4 Estrutura apenas noutras branches

- entidade de produto parcial
- app database de testes/branch
- sem prova de integração em main

### 1.4.5 Proposta nova

A estrutura física abaixo documentada é uma proposta técnica a validar, não um estado já aprovado.
