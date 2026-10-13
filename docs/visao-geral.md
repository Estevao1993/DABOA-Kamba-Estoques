# Visão geral — DABOA Kamba Estoques v1.0

**Estado:** especificação inicial para inspeção; não constitui homologação técnica.

## Produto
Aplicativo Android instalável para gestão profissional de estoque, com funcionamento offline nas funções essenciais e persistência local no dispositivo. A tecnologia concreta de armazenamento será confirmada após a consolidação da arquitetura e a aprovação do modelo de dados.

## Público-alvo
Farmácias, restaurantes, bares, esplanadas, hotéis, lojas e armazéns.

## Proposta de valor
Gestão rápida e fiável de produtos, categorias, setores, entradas, saídas, transferências, perdas, extravios, desperdícios, lotes e validades; conferência diária e inventário físico; consultas, relatórios, gráficos e auditoria.

## Experiência pretendida
Identidade DABOA Kamba Estoques; interface empresarial moderna, legível e adequada a smartphone Android. O proprietário informou que o logótipo e o slogan já estão preparados e os fornecerá quando forem necessários para a revisão visual. Os ficheiros/texto exatos ainda não foram incorporados nesta revisão documental. Verde-escuro e dourado discreto foram explorados como direção visual preliminar, mas **não constituem uma paleta aprovada**. Cores, tipografia, ícones, mensagens institucionais e maquetes finais continuam sujeitos a revisão. Fluxos curtos, validações claras e acesso rápido por código de barras são objetivos de experiência, não funcionalidades já comprovadas.

## Princípios não negociáveis
1. Sem dependência de internet, API, servidor, Firebase ou sincronização para a operação normal.
2. Persistência real no dispositivo; backup/restauração locais.
3. Estoque calculado por produto e setor/local, com origem de dados auditável.
4. Transferência com débito e crédito atômicos; não pode criar ou perder quantidade global.
5. Diferença física não altera automaticamente a quantidade contabilizada.
6. Acesso por utilizador e permissões, com rastreabilidade das operações relevantes.
7. Projeto independente do projeto antigo; reutilização somente após avaliação e aprovação.

## Limites da V1
Não implementar nesta versão módulos completos de clientes, fornecedores, compras, vendas, caixa, faturação, contas a pagar/receber, multiempresa, sincronização online, IA, web ou desktop. Motivos de entrada/saída podem referir compra ou venda sem constituir módulos comerciais. A inclusão de preços no cadastro de produtos continua pendente de confirmação; exportação CSV também não está aprovada como requisito.

## Processo de aprovação
Repositório → consolidação documental → arquitetura técnica e decisões necessárias → fluxos funcionais e maquetes para revisão → aprovação explícita da arquitetura/fluxos → modelo de dados documental → estrutura técnica do projeto → implementação gradual autorizada → testes e homologação. Propostas técnicas não equivalem a decisões aprovadas; a sequência não autoriza automaticamente qualquer etapa de implementação.
