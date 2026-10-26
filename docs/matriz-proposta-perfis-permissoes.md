# Matriz proposta — perfis e permissões da V1.0

**Estado por assunto:** o princípio de menor privilégio e a exigência de permissões explícitas para operações críticas foram aceites como direção geral; esta matriz concreta continua proposta e por aprovar. Autoaprovação do conferente não está autorizada por omissão. Não cria contas, permissões técnicas nem implementação.

## 1. Objetivo

Evitar que qualquer utilizador possa, por omissão, alterar dados críticos. Ao mesmo tempo, permitir que a operação diária seja simples e que os casos sem autorização sejam encaminhados sem repetição de trabalho.

## 2. Perfis iniciais aceites e matriz ainda proposta

O proprietário aceitou documentalmente três perfis iniciais para a V1.0: **Operador, Supervisor/Responsável e Administrador**. A matriz concreta de ações abaixo continua proposta e por aprovar; a aceitação dos nomes não concede permissões automaticamente.

| Ação | Operador | Supervisor/Responsável | Administrador |
|---|---|---|---|
| Consultar produtos e saldo | Sim | Sim | Sim |
| Registar entrada/saída real | Sim, conforme atribuição | Sim | Não automaticamente; depende de atribuição explícita |
| Registar transferência normal | Sim, com validação de saldo | Sim | Não automaticamente; depende de atribuição explícita |
| Iniciar e realizar contagem | Sim | Sim | Não automaticamente; depende de atribuição explícita |
| Submeter conferência | Sim | Sim | Não automaticamente; depende de atribuição explícita |
| Rever divergência | Encaminhar; sem autorização implícita para ajustar | Sim | Só se também receber essa permissão |
| Confirmar ajuste de estoque | Não por omissão | Sim, se autorizado | Só com permissão explícita |
| Reverter movimento confirmado | Não por omissão | Permissão específica, motivo e auditoria | Permissão específica, motivo e auditoria |
| Corrigir produto | Campos não sensíveis conforme política aprovada | Campos sensíveis mediante fluxo controlado | Gestão de cadastro conforme permissão explícita |
| Encerrar/reabrir conferência | Não por omissão | Sim, conforme regra aprovada | Só com permissão explícita |
| Exportar relatórios | Conforme atribuição | Sim | Sim, conforme atribuição |
| Restaurar backup | Não | Não por omissão | Permissão específica e confirmação reforçada |
| Gerir utilizadores/perfis | Não | Apenas se autorizado | Sim, conforme política de administração |
| Apagar histórico confirmado | Nunca por ação normal | Nunca por ação normal | Nunca por ação normal |

## 3. Recomendações de segurança

- Aplicar o princípio do menor privilégio: um perfil só recebe as permissões necessárias ao trabalho.
- Ser administrador não deve conceder automaticamente poder para ajustar stock, reverter movimentos ou restaurar backup; estas permissões devem ser explícitas.
- Cada operação protegida deve validar a permissão no ponto de confirmação, não apenas esconder o botão na interface.
- Registar autor, instante, ação, resultado e motivo quando aplicável.
- Não permitir que uma conta se atribua permissões superiores sem controlo autorizado.
- Em operação offline, as permissões locais precisam de uma política de administração, autenticação e recuperação de acesso; esses detalhes permanecem pendentes.
- Evitar dupla aprovação para toda operação simples. Avaliar segunda aprovação apenas para limites ou operações de risco que o proprietário defina.
- A falta de permissão deve permitir guardar/encaminhar a divergência sem autorizar o ajuste.

## 4. Decisões do proprietário necessárias

1. Confirmar a atribuição concreta de cada ação aos três perfis aceites, incluindo registo de entradas, saídas e transferências.
2. Definir condições e limites verificáveis para a autoaprovação limitada do ajuste pelo próprio conferente; até lá, não está ativa por omissão.
3. Definir quais ajustes e reversões exigem segunda aprovação baseada no risco, e exigir pessoa diferente do solicitante quando a segunda aprovação for obrigatória.
4. Definir quem pode reverter movimentos, encerrar/reabrir conferências ou investigações e restaurar backup.
5. Definir se exportar relatórios contém informação restrita e quais permissões se aplicam.
6. Definir o procedimento para perda de acesso e recuperação da conta administrativa.

## 5. Critérios candidatos

- **PERM-01:** utilizador sem permissão não confirma uma operação protegida.
- **PERM-02:** validação de permissão ocorre novamente no momento da confirmação.
- **PERM-03:** operação rejeitada por falta de permissão não altera o estoque.
- **PERM-04:** operações protegidas guardam autor, instante, resultado e motivo quando aplicável.
- **PERM-05:** administração de utilizadores não implica automaticamente autorização para ajustar, reverter ou restaurar.
- **PERM-06:** utilizador sem autorização pode encaminhar uma divergência para revisão sem repetir a contagem.

Os critérios não foram executados nem homologados.

## 6. Limites e referências

Esta matriz não define ainda o mecanismo de autenticação, armazenamento de credenciais, tabelas, esquema físico ou código. Deve ser aprovada e alinhada com:
- [Política de ajustes, cancelamentos e reversões](politica-ajustes-cancelamentos-reversoes.md).
- [Política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md).
- [Política de resolução de divergências de inventário](politica-resolucao-divergencias-inventario.md).

## 7. Autoaprovação limitada do ajuste pelo próprio conferente

**Direção aceite condicionalmente pelo proprietário — ainda não ativada:** o próprio conferente poderá autorizar um ajuste simples somente se tiver uma permissão específica de autoaprovação e se a operação cumprir limites e condições definidos previamente. A contagem, por si só, nunca concede essa permissão.

- Até os limites e condições serem explicitamente definidos e aprovados, a matriz não presume autoaprovação.
- Para divergências fora dos limites, suspeitas, recorrentes ou que exijam controlo reforçado, deve ser exigida revisão por outra pessoa autorizada conforme a política aprovada.
- O sistema deve registar separadamente quem contou e quem aprovou; se for a mesma pessoa, deve registar ambos os papéis/eventos sem ocultar a acumulação de funções.
- A falta de permissão deve permitir submeter/encaminhar a divergência sem repetir a contagem.
- Ser administrador não concede automaticamente autoaprovação.
- A verificação da permissão e dos limites deve ocorrer novamente no momento da confirmação, juntamente com a revalidação do saldo corrente.

**Decisões ainda necessárias:** definir as condições e limites verificáveis e os casos que exigem segunda aprovação. A possibilidade de autoaprovação limitada já foi aceite como modalidade condicionada, não como permissão ativa. Não se propõe um limite numérico sem dados operacionais. Esta regra não altera o princípio de que contagem e ajuste são eventos separados.


## 8. Aditamento — princípio de autorização após aceitação do proprietário (13 de outubro de 2026)

O proprietário aceitou a recomendação de menor privilégio e de não conceder automaticamente poderes críticos ao administrador. A direção aceite exige permissões explícitas para ajustes, reversões e restauros; gerir utilizadores não equivale automaticamente a executar essas operações.

**Regra de segurança provisória nessa data:** autoaprovação do ajuste pelo próprio conferente não estava autorizada por omissão e aguardava decisão operacional. Esta situação foi atualizada pelos aditamentos de 14 de outubro de 2026, abaixo; este parágrafo é registo histórico.

**Ainda pendente:** matriz por ação; quem submete/revê/encerra/reabre conferências; responsáveis por fechar investigação de movimentos dependentes; casos de segunda aprovação e recuperação de acesso. Esta aceitação não cria contas nem ativa permissões.

**Estado atualizado em aditamentos posteriores:** princípio de menor privilégio aceite documentalmente; matriz operacional completa ainda por aprovar.

## 9. Aditamento — direção funcional aceite pelo proprietário (14 de outubro de 2026)

O proprietário aprovou a direção de **três perfis iniciais** para a V1.0: Operador, Supervisor/Responsável e Administrador, com atribuição explícita das permissões críticas. A administração de utilizadores não confere automaticamente autorização para ajustar estoque, reverter movimentos ou restaurar backups. Operações diárias continuam sujeitas à atribuição e às validações próprias.

Foi também aceite **admitir autoaprovação limitada do ajuste pelo próprio conferente**, mas não como direito automático de qualquer perfil: exige permissão específica e condições/limites previamente definidos e aprovados. A contagem e o ajuste continuam eventos separados, com registo distinguível de quem contou e de quem autorizou, mesmo quando for a mesma pessoa. Casos suspeitos, recorrentes ou fora das condições autorizadas são encaminhados para outra pessoa autorizada conforme a política final. Não se fixa aqui um limite numérico ou monetário universal.

**Ainda pendente:** detalhar a matriz por ação e atribuição, condições e limites da autoaprovação, casos de segunda aprovação obrigatória, permissões de encerramento/reabertura e recuperação de acesso. A aceitação desta direção não ativa permissões, não aprova a arquitetura e não autoriza modelagem, código, testes ou homologação.

## 10. Aditamento — segunda aprovação proporcional ao risco (14 de outubro de 2026)

O proprietário aprovou documentalmente a **segunda aprovação baseada no risco**, e não obrigatória para toda divergência ou operação simples. A possibilidade de autoaprovação limitada, já aceite como modalidade condicional, continua dependente de condições/limites aprovados e não fica ativa por omissão. Mantém-se a possibilidade de autoaprovação limitada somente dentro das condições e permissões específicas que venham a ser aprovadas.

Direção funcional aceite:
- Divergência acima de limite previamente autorizado, suspeita ou recorrente: exigir segunda aprovação por outra pessoa autorizada.
- Reversão com movimentos posteriores dependentes afetados ou ajuste com impacto sobre conferência encerrada: encaminhar para revisão reforçada, com intervenção de outra pessoa autorizada conforme a política final.
- Operação fora das permissões atribuídas: não executar; encaminhar para responsável autorizado.
- Pedido que exija segunda aprovação pode permanecer **pendente de autorização**, com solicitante, motivo, instante, estado e decisão rastreáveis; não altera o saldo antes da autorização e confirmação válidas. Operações não relacionadas podem continuar, sujeitas aos seus controlos próprios.
- Quando a segunda aprovação for obrigatória, a mesma pessoa não pode atuar simultaneamente como solicitante e segundo aprovador, ainda que acumule perfis.
- Apagar silenciosamente histórico confirmado continua proibido como operação normal.

**Limites ainda pendentes:** critérios objetivos para suspeita/recorrência, limites por contexto de produto/unidade/valor e autoridade para os configurar, identificação dos casos concretos de revisão reforçada, tratamento da indisponibilidade prolongada de segundo aprovador e matriz final por ação. Não se presume um limite numérico universal, nem se aprova esquema físico, arquitetura, implementação, testes ou homologação.


## 11. Encerramento com pendências e reabertura — direção consolidada (14 de outubro de 2026)

A conferência só pode ser encerrada com divergências abertas como **“Encerrada com pendências”** por utilizador que tenha permissão explícita para essa ação. A designação Operador, Supervisor/Responsável ou Administrador, por si só, não concede automaticamente essa permissão; a matriz final deve atribuí-la por ação.

O encerramento exige motivo, responsável, instante e referência à conferência/corte; cada divergência permanece aberta ou no seu estado de investigação, com o respetivo histórico. Se faltar verificação ou autorização obrigatória, a conferência permanece **Em revisão**. Reabrir exige permissão explícita e motivo, preservando o encerramento e o corte anteriores. A investigação de uma divergência não exige reabrir a conferência inteira quando a conferência histórica não precisa de correção.

Mantém-se o padrão seguro já aceite: menor privilégio, sem autoaprovação por omissão e segunda aprovação proporcional ao risco, por pessoa diferente do solicitante quando obrigatória. A matriz operacional completa, os critérios objetivos de risco e as atribuições finais por ação continuam por aprovar. Esta secção não ativa permissões técnicas nem autoriza implementação.


## Reconciliação de estado — matriz mínima decidida documentalmente (2026-10-26)

A matriz mínima da V1.0 deixa de estar globalmente “por aprovar” quanto às regras-base: aplicam-se os perfis Operador, Supervisor/Responsável e Administrador, a matriz e as atribuições padrão do [fecho documental das decisões operacionais A–D](decisoes-operacionais-fecho-a-d.md). O princípio de menor privilégio é vinculativo; o Administrador não herda automaticamente permissões críticas.

A autoaprovação de ajustes permanece **desativada por omissão** até limites e condições verificáveis serem definidos. Os limites numéricos, critérios objetivos de suspeita/recorrência e configuração concreta de permissões por conta/perfil permanecem parâmetros operacionais a especificar antes de ativar a automação correspondente. Isto não cria nem ativa permissões no código; os critérios PERM-* não foram executados ou homologados.
