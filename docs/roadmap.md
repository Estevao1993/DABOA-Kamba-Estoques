# Roadmap — DABOA Kamba Estoques v1.0

**Estado:** plano de desenvolvimento. As marcas de planeamento não significam que todo o código esteja concluído.

## Sequência de trabalho e gates

A sequência de trabalho acordada é obrigatória e não deve ser encurtada:

1. Consolidar o repositório e a documentação existente; corrigir contradições e registar decisões já aceites.
2. Fechar a revisão documental da arquitetura técnica, separando escolhas decididas, recomendações aceites e detalhes ainda pendentes.
3. Preparar fluxos funcionais e maquetes para revisão; integrar a identidade visual existente quando aplicável.
4. Obter aprovação explícita da arquitetura e dos fluxos relevantes.
5. Elaborar e rever o modelo de dados documental para os módulos operacionais.
6. Definir a estrutura de pastas, módulos e contratos técnicos.
7. Implementar os módulos operacionais gradualmente, em branches próprias, após os gates e autorização necessários.
8. Realizar testes adequados, validar comportamento offline/persistência e preparar homologação apenas quando existirem evidências reais.

A aprovação de um documento não significa que o código, a base de dados, os testes, o APK ou a homologação estejam autorizados ou concluídos.

## Fases funcionais planeadas

- **Fase 0 — Planeamento:** visão, âmbito, documentação, decisões e repositório.
- **Fase 1 — Fundação:** login, utilizadores, dashboard básico, persistência local, configurações e preparação do contrato de backup/restauro. A implementação efetiva de backup/restauro depende da aprovação da tecnologia/formato, versionamento, destino, proteção, permissões e procedimento de recuperação.
- **Fase 2 — Cadastro mestre:** categorias, setores e produtos.
- **Fase 3 — Movimentação básica:** estoque inicial, entradas e saídas.
- **Fase 4 — Controlo avançado:** transferências atómicas, perdas, extravios e desperdícios.
- **Fase 5 — Validade:** lotes, fabricação, validade e alertas.
- **Fase 6 — Inventário:** contagem física, diferenças e ajustes autorizados.
- **Fase 7 — Conferência diária:** cálculo por período/setor, observações, responsável, fecho e histórico.
- **Fase 8 — Consulta e pesquisa:** geral, setor, categoria, código e código de barras.
- **Fase 9 — Scanner:** consulta, entrada, saída e inventário.
- **Fase 10 — Relatórios:** estoque, movimentos, inventário, conferência, vencidos e próximos do vencimento; PDF.
- **Fase 11 — Gráficos:** entradas, saídas, transferências, perdas, desperdícios, mais movimentados e estoque por categoria.
- **Fase 12 — Auditoria:** interface de consulta e filtros sobre registos produzidos desde a fundação.
- **Fase 13 — Acabamento e homologação:** aplicar a identidade visual fornecida e aprovada pelo proprietário; desempenho, testes integrados e APK. Nenhuma versão gráfica fica aprovada apenas por constar neste roadmap.

## Estado reconciliado — 2026-10-25

- A arquitetura-base foi explicitamente aprovada pelo proprietário em 2026-10-25; decisões operacionais específicas permanecem pendentes.
- Na branch-base `feat/fase-02-categorias`, categorias e setores estão implementados; o commit `9fa92888ec5b49f4e14d46e57f8f3132447ab95c` tem evidência de CI verde na execução #73 (`40231353300`).
- A Fase 2 não estava completa na branch-base porque o cadastro de produtos ainda não existia.
- Branch de trabalho aberta para completar produtos e reconciliar documentação: `feat/fase-02-produtos-arquitetura`. O resultado ainda requer CI e revisão antes de integração.
- Não avançar para Fase 3 até o cadastro de produtos estar integrado e a Fase 2 fechada com evidências.
  
## Estado histórico anterior — 2026-10-24

- A fundação Android e a autenticação local da **APK 0.1** estão presentes na branch `feat/apk-01-auth-implementation`.
- O histórico de trabalho regista uma release de debug experimental; isso não representa a V1.0 completa nem homologação de produção.
- A interface autenticada consultada ainda informa que os módulos de stock não fazem parte desta etapa.
- **Próximo módulo operacional recomendado:** Fase 2 — categorias, setores e produtos. Antes de implementar, é necessário fechar a revisão documental específica e confirmar os contratos/modelo de dados desses cadastros, sem criar tabelas ou funcionalidades à margem dos gates.
- A arquitetura global da V1.0 continua separada do âmbito limitado da APK 0.1 e não deve ser marcada como aprovada por inferência.

## Gates de cada módulo funcional

1. Requisitos e fluxos revistos pelo proprietário.
2. Estratégia técnica e ficheiros afetados explicitados antes do código.
3. Implementação incremental em branch, com commits pequenos.
4. Revisão, testes e evidência de persistência/offline quando aplicável.
5. Aprovação antes de integrar ou declarar concluído.

## Limites

Não criar base física, módulos operacionais, testes executados ou APK nova sem os respetivos gates e autorização. Não declarar homologação sem evidência verificável.


## Reconciliação do estado real no GitHub — 2026-10-24

A branch `feat/fase-02-categorias` está identificada pelo commit `7c8aa6856671e6826852835bc601e69a6138e793`. O código demonstra fundação Android com autenticação local e persistência Room/SQLite, e gestão de categorias com migração Room v1→v2.

- **APK 0.1:** fundação experimental implementada; não é V1.0 nem homologação de produção.
- **Fase 2 — categorias:** código presente para consulta/pesquisa, criação, renomeação e desativação lógica. Não declarar Fase 2 completa: setores e produtos não estão demonstrados como implementados nesta branch.
- **Persistência:** Room/SQLite implementado no âmbito existente; modelo completo V1.0 pendente.
- **CI/testes:** não há evidência de resultado de workflow associado ao commit atual nesta verificação que permita declarar CI aprovado. Testes versionados não provam execução.
- **Arquitetura global:** continua **EM ELABORAÇÃO / NÃO APROVADA**.

Esta secção descreve o estado reconciliado conhecido em 2026-10-24. As afirmações de ausência de código Android/persistência nos documentos da branch documental `feat/apk-01-fundacao-autenticacao-plano` são observações históricas limitadas àquela branch e momento, não ao repositório inteiro nem à branch `feat/fase-02-categorias`. A implementação parcial de APK 0.1/Fase 2 não significa que o roadmap inteiro esteja concluído, nem aprova a arquitetura global, os módulos futuros ou a homologação.

