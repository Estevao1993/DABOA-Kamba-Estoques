# Matriz de perfis e permissões — DABOA Kamba Estoques V1.0

**Estado documental atualizado (2026-10-31):** os perfis iniciais Operador, Supervisor/Responsável e Administrador, o princípio do menor privilégio e a exigência de autorização explícita para operações críticas foram aceites documentalmente. A matriz de atribuições abaixo é uma referência mínima, não uma configuração técnica final. Não cria contas, não ativa permissões no código e não demonstra implementação, teste ou homologação.

## 1. Objetivo

Evitar que qualquer utilizador possa, por omissão, alterar dados críticos. Ao mesmo tempo, permitir que a operação diária seja simples e que os casos sem autorização sejam encaminhados sem repetição de trabalho.

## 2. Perfis iniciais aceites e atribuições sujeitas a especificação

Os três perfis iniciais — Operador, Supervisor/Responsável e Administrador — foram aceites documentalmente. As atribuições indicadas na tabela devem ser lidas em conjunto com as decisões operacionais A–D; os detalhes por conta, os limites e os fluxos ainda pendentes não ficam aprovados por esta matriz.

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

1. Fechar a atribuição concreta de cada ação aos três perfis aceites, incluindo entradas, saídas e transferências e eventuais limites.
2. Definir condições e limites verificáveis para eventual autoaprovação limitada; até lá, permanece desativada por omissão.
3. Definir os casos de segunda aprovação obrigatória e os respetivos critérios de risco.
4. Definir quem pode reverter movimentos, encerrar/reabrir conferências ou investigações e restaurar backups.
5. Definir se os relatórios contêm informação restrita e as permissões de exportação.
6. Definir o procedimento de perda de acesso e recuperação da conta administrativa.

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

**Recomendação adicionada para decisão do proprietário — ainda não aprovada nem ativada:** o próprio conferente poderá autorizar um ajuste simples somente se tiver uma permissão específica de autoaprovação e se a operação cumprir limites e condições definidos previamente. A contagem, por si só, nunca concede essa permissão.

- Até os limites e condições serem explicitamente definidos e aprovados, a matriz não presume autoaprovação.
- Para divergências fora dos limites, suspeitas, recorrentes ou que exijam controlo reforçado, deve ser exigida revisão por outra pessoa autorizada conforme a política aprovada.
- O sistema deve registar separadamente quem contou e quem aprovou; se for a mesma pessoa, deve registar ambos os papéis/eventos sem ocultar a acumulação de funções.
- A falta de permissão deve permitir submeter/encaminhar a divergência sem repetir a contagem.
- Ser administrador não concede automaticamente autoaprovação.
- A verificação da permissão e dos limites deve ocorrer novamente no momento da confirmação, juntamente com a revalidação do saldo corrente.

**Decisões do proprietário ainda necessárias:** confirmar se admite autoaprovação limitada, definir as condições e limites, e identificar os casos que exigem segunda aprovação. Não se propõe um limite numérico sem dados operacionais. Esta regra não altera o princípio de que contagem e ajuste são eventos separados.


## 8. Aditamento — princípio de autorização após aceitação do proprietário (13 de outubro de 2026)

O proprietário aceitou a recomendação de menor privilégio e de não conceder automaticamente poderes críticos ao administrador. A direção aceite exige permissões explícitas para ajustes, reversões e restauros; gerir utilizadores não equivale automaticamente a executar essas operações.

**Regra de segurança provisória:** autoaprovação do ajuste pelo próprio conferente não está autorizada por omissão. Até decisão operacional explícita e definição de condições verificáveis, deve existir separação entre contagem e aprovação. Não se inventam limites numéricos.

**Ainda pendente:** perfis finais e matriz por ação; quem submete/revê/encerra/reabre conferências; responsáveis por fechar investigação de movimentos dependentes; casos de segunda aprovação e recuperação de acesso. Esta aceitação não cria contas nem ativa permissões.

**Estado atualizado:** princípio de menor privilégio aceite documentalmente; matriz operacional completa ainda por aprovar.


## Reconciliação de estado — matriz mínima decidida documentalmente (2026-10-26)

A matriz mínima da V1.0 deixa de estar globalmente “por aprovar” quanto às regras-base: aplicam-se os perfis Operador, Supervisor/Responsável e Administrador, a matriz e as atribuições padrão do [fecho documental das decisões operacionais A–D](decisoes-operacionais-fecho-a-d.md). O princípio de menor privilégio é vinculativo; o Administrador não herda automaticamente permissões críticas.

A autoaprovação de ajustes permanece **desativada por omissão** até limites e condições verificáveis serem definidos. Os limites numéricos, critérios objetivos de suspeita/recorrência e configuração concreta de permissões por conta/perfil permanecem parâmetros operacionais a especificar antes de ativar a automação correspondente. Isto não cria nem ativa permissões no código; os critérios PERM-* não foram executados ou homologados.
