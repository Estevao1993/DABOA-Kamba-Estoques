# Roadmap — DABOA Kamba Estoques v1.0

**Estado:** plano de desenvolvimento; marcas de planeamento não significam código concluído.

- **Fase 0 — Planeamento:** visão, âmbito, documentação, decisões e repositório.
- **Fase 1 — Fundação (planeada):** Login, utilizadores, Dashboard básico, persistência local (SQLite é proposta ainda não aprovada), configurações e preparação do contrato de backup/restauro; mecanismo de auditoria desde o início. **A implementação efetiva de backup/restauro fica condicionada à aprovação da tecnologia/formato persistido, versionamento, destino, proteção, permissões e procedimento de recuperação; não deve ser tratada como requisito pronto para execução nesta fase.**
- **Fase 2 — Cadastro mestre:** categorias, setores e produtos.
- **Fase 3 — Movimentação básica:** estoque inicial, entradas e saídas.
- **Fase 4 — Controlo avançado:** transferências atômicas, perdas, extravios e desperdícios.
- **Fase 5 — Validade:** lotes, fabricação, validade e alertas.
- **Fase 6 — Inventário:** contagem física, diferenças e ajustes autorizados.
- **Fase 7 — Conferência diária:** cálculo por período/setor, observações, responsável, fecho e histórico.
- **Fase 8 — Consulta e pesquisa:** geral, setor, categoria, código e código de barras.
- **Fase 9 — Scanner:** consulta, entrada, saída e inventário.
- **Fase 10 — Relatórios:** estoque, movimentos, inventário, conferência, vencidos e próximos do vencimento; PDF.
- **Fase 11 — Gráficos:** entradas, saídas, transferências, perdas, desperdícios, mais movimentados e estoque por categoria.
- **Fase 12 — Auditoria:** interface de consulta e filtros sobre registos produzidos desde a fundação.
- **Fase 13 — Acabamento e homologação:** identidade visual aprovada pelo proprietário (logo, ícones, paleta e mensagens institucionais), desempenho, testes integrados e APK. Nenhuma cor, logo ou mensagem institucional fica aprovada apenas por constar neste roadmap.

## Gates de cada fase
1. Requisitos e fluxos revistos pelo proprietário.
2. Estratégia técnica e ficheiros afetados explicitados antes do código.
3. Implementação incremental em branch, com commits pequenos.
4. Revisão, testes e evidência de persistência/offline quando aplicável.
5. Aprovação antes de integrar ou declarar concluído.

## Estado atual
Documentação em consolidação. A existência das fases abaixo descreve uma sequência planeada, não o progresso comprovado de implementação. O estado real de cada fase deve ser atualizado apenas com evidências verificáveis.

## Gate antes da implementação
Consolidar e obter revisão/aprovação da arquitetura, requisitos, fluxos funcionais e modelo de dados; preparar a estrutura técnica e os mockups conforme a sequência aprovada. Só depois de cumprir os gates e receber autorização própria poderá ser criado o banco físico ou iniciado código de aplicação.


## Reconciliação de estado — arquitetura-base aprovada (2026-10-26)

A arquitetura-base foi aprovada pelo proprietário em 2026-10-25; a formulação histórica da Fase 1 que descreve SQLite como “proposta ainda não aprovada” antecede essa decisão e não representa o estado atual. Android nativo, Kotlin, Jetpack Compose e persistência local offline com SQLite/Room constituem a base adotada.

O estado de planeamento das fases não se altera por esta correção: aprovação arquitetural não comprova que funcionalidades estejam implementadas ou homologadas. O modelo físico Room/SQLite deve ser modelado e revisto separadamente; as capacidades dependentes de decisões ainda pendentes continuam bloqueadas até os respetivos contratos serem fechados. A implementação segue os gates de revisão, autorização, testes e evidência já definidos neste roadmap.
