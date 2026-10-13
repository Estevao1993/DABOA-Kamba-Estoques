# Roadmap — DABOA Kamba Estoques v1.0

**Estado:** plano de desenvolvimento; marcas de planeamento não significam código concluído.

## Sequência de trabalho e gates

A sequência de trabalho acordada é obrigatória e não deve ser encurtada:

1. Consolidar o repositório e a documentação existente; corrigir contradições e registar decisões já aceites.
2. Fechar a revisão documental da arquitetura técnica, separando escolhas decididas, recomendações aceites e detalhes ainda pendentes.
3. Preparar fluxos funcionais e maquetes para revisão; integrar a identidade visual existente quando o proprietário fornecer o logótipo e o slogan.
4. Obter aprovação explícita da arquitetura e dos fluxos relevantes.
5. Elaborar e rever o modelo de dados documental; ainda não criar uma base física.
6. Definir a estrutura de pastas, módulos e contratos técnicos.
7. Só após os gates anteriores e autorização própria, iniciar implementação gradual — começando pela fundação acordada, incluindo autenticação/login e painel.
8. Implementar módulos incrementalmente, com revisão e evidência em cada etapa.
9. Realizar testes adequados, validar comportamento offline/persistência e preparar homologação apenas quando existirem evidências reais.

A aprovação de um documento não significa que o código, a base de dados, os testes, o APK ou a homologação estejam autorizados ou concluídos.

## Fases funcionais planeadas

- **Fase 0 — Planeamento:** visão, âmbito, documentação, decisões e repositório.
- **Fase 1 — Fundação (planeada):** Login, utilizadores, Dashboard básico, persistência local (SQLite/Room continuam sujeitos à decisão arquitetural), configurações e preparação do contrato de backup/restauro; mecanismo de auditoria desde o início. **A implementação efetiva de backup/restauro fica condicionada à aprovação da tecnologia/formato persistido, versionamento, destino, proteção, permissões e procedimento de recuperação; não deve ser tratada como requisito pronto para execução nesta fase.**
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
- **Fase 13 — Acabamento e homologação:** aplicar a identidade visual fornecida e aprovada pelo proprietário, incluindo logótipo, slogan, ícones, paleta e mensagens institucionais; desempenho, testes integrados e APK. Nenhuma cor, mensagem ou versão gráfica fica aprovada apenas por constar neste roadmap.

## Gates de cada fase funcional
1. Requisitos e fluxos revistos pelo proprietário.
2. Estratégia técnica e ficheiros afetados explicitados antes do código.
3. Implementação incremental em branch, com commits pequenos.
4. Revisão, testes e evidência de persistência/offline quando aplicável.
5. Aprovação antes de integrar ou declarar concluído.

## Estado atual

**Etapa atual: consolidação documental e preparação da arquitetura.** A existência das fases abaixo descreve uma sequência planeada, não o progresso comprovado de implementação. O estado real de cada fase deve ser atualizado apenas com evidências verificáveis.

## Limites atuais

Não iniciar modelo de dados documental antes da aprovação explícita do pacote arquitetural e das decisões necessárias. Não criar banco físico, código, testes executados ou APK sem os respetivos gates e autorização. Não declarar homologação sem evidência verificável.
