# Contrato funcional — alerta de saldo negativo e reconciliação da conferência

> **Documento histórico parcialmente supersedido (10-12-2026):** a matriz aprovada estabelece stock negativo proibido por padrão. As cláusulas abaixo que autorizam operações a gerar saldo negativo não são normativas e não podem ser implementadas. Este documento só pode servir como referência histórica para investigação/reconciliação de anomalias, sujeito a especificação futura.

**Estado:** consolidação documental de direções já aceites; detalhes de permissões e estados finais ainda pendentes. **Não aprova a arquitetura, não define esquema físico e não autoriza implementação, testes ou homologação.**

## 1. Objetivo e âmbito

Este documento reúne os requisitos funcionais mínimos para duas situações relacionadas, mas distintas:

1. saldo negativo resultante de uma operação real permitida pela política diferenciada por operação;
2. diferença encontrada numa contagem física, que pode exigir investigação e eventual regularização autorizada.

O alerta/investigação, a conferência e o ajuste contabilístico são conceitos separados. Nenhum deles deve ser tratado como substituto automático dos outros.

## 2. Contrato funcional mínimo do alerta de saldo negativo

Quando uma saída/venda real ou uma ocorrência efetiva de perda, extravio ou desperdício produzir saldo negativo:

- a operação pode ser registada conforme a política já selecionada, sem apagar nem reescrever movimentos anteriores;
- deve ser criada ou atualizada uma pendência identificável para o produto e setor/local afetado;
- o alerta deve permanecer visível no painel enquanto a divergência não tiver sido explicitamente analisada/encaminhada e encerrada por utilizador autorizado;
- a entrada posterior ou o regresso do saldo a valor positivo não fecha nem apaga a pendência;
- operações não relacionadas continuam sujeitas aos seus controlos próprios; o alerta não é um bloqueio global;
- a transferência normal continua a exigir saldo suficiente na origem e a ser atómica;
- encerrar a investigação não altera, por si só, o saldo contabilístico. Qualquer regularização é um evento separado, com autorização, motivo e auditoria.

### 2.1 Informação que deve ser consultável

A interface e o registo funcional devem permitir identificar, conforme os dados disponíveis e a natureza do evento:

- produto e setor/local afetado;
- movimento que originou a pendência e tipo de operação;
- saldo anterior, quantidade movimentada e saldo resultante;
- responsável e instante registado;
- estado da pendência e histórico das ações de análise/encaminhamento/encerramento;
- motivo ou resultado da análise, incluindo a possibilidade explícita de «motivo não identificado».

Esta é uma lista de requisitos funcionais, não uma lista definitiva de colunas nem nomes de campos físicos. O modelo de dados deverá decidir como representar as referências e os instantes sem duplicar ou contradizer o histórico dos movimentos.

### 2.2 Ciclo da pendência

A pendência precisa de permanecer rastreável até existir uma ação explícita e auditável. Os nomes finais dos estados, a matriz de permissões, os critérios de encerramento, a eventual reabertura e os casos de escalonamento continuam pendentes.

Até essas decisões serem aprovadas:
- não presumir que qualquer utilizador pode encerrar a investigação;
- não presumir que o perfil Administrador recebe automaticamente essa permissão;
- não encerrar automaticamente por entrada posterior, saldo positivo, contagem ou encerramento da conferência;
- não exigir autorização superior para cada operação real que a política permite registar;
- não inventar limites quantitativos/monetários ou regras de escalonamento.

## 3. Conferência diária: invariantes aceites

- Cada conferência preserva um corte temporal explícito e o esperado calculado para esse corte.
- O corte e o esperado histórico não são alterados silenciosamente por movimentos posteriores.
- A contagem física e a diferença são evidência de conferência; não alteram o saldo contabilístico por si só.
- O delta candidato é **quantidade física validada − esperado preservado no corte**.
- Se a diferença for confirmada e o ajuste autorizado, aplicar esse delta ao saldo corrente depois de revalidar os movimentos posteriores válidos; nunca substituir o saldo corrente pela quantidade física contada num corte anterior.
- Encerramento como **Encerrada com pendências** significa que o trabalho da conferência terminou, não que as divergências foram resolvidas.
- A divergência mantém o seu próprio estado e histórico. Encerrar/reabrir a conferência não encerra/reabre automaticamente a investigação.
- Se a ordem temporal necessária, a integridade do histórico ou o delta não puderem ser determinados de forma fiável, bloquear a regularização automática e encaminhar para revisão autorizada.

## 4. Algoritmo lógico proposto para avaliar um ajuste

Este algoritmo formaliza a direção funcional aceite; a implementação técnica e os critérios finais de concorrência ainda exigem aprovação e testes.

1. **Fixar o corte:** guardar o instante de referência e o esperado calculado a partir dos movimentos válidos elegíveis até ao corte.
2. **Registar a contagem:** preservar quantidade física, âmbito, responsável e instante da contagem, sem criar movimento de estoque.
3. **Calcular a diferença inicial:** delta = contagem física validada − esperado do corte.
4. **Validar a proposta:** confirmar que a contagem e o âmbito continuam válidos, que a pessoa tem permissão para submeter/rever/aprovar conforme a matriz e que o ajuste não foi aplicado anteriormente.
5. **Revalidar o histórico:** identificar movimentos válidos posteriores ao corte e verificar que a ordem/relação temporal necessária é fiável e que não existem conflitos ou alterações concorrentes não reconciliadas.
6. **Calcular o saldo corrente de referência:** obter o saldo contabilístico corrente a partir do histórico válido, incluindo os movimentos posteriores ao corte.
7. **Aplicar o delta uma única vez:** se todas as validações forem satisfeitas e a autorização necessária estiver registada, aplicar o delta ao saldo corrente de referência como evento separado ligado à conferência e à divergência.
8. **Verificar atomicidade e idempotência:** a autorização, o registo do ajuste e a atualização do saldo devem resultar num único efeito contabilístico; repetir o pedido não pode duplicar o ajuste.
9. **Preservar a investigação:** a aplicação do ajuste não fecha automaticamente a pendência. O encerramento da investigação é uma ação distinta, justificada e auditável, executada por utilizador autorizado.
10. **Bloquear em caso de incerteza:** se a sequência temporal, a integridade do histórico, a contagem, a permissão ou o cálculo do delta forem ambíguos, não aplicar ajuste automático; manter a conferência/pendência em estado explícito de revisão.

### 4.1 Exemplo verificável

- Corte: esperado = 11.
- Contagem física validada: 13.
- Delta: +2.
- Depois do corte ocorre uma saída real de 1; saldo corrente antes do ajuste = 10.
- Após validação e autorização do delta +2, saldo corrente resultante = 12.

O esperado histórico continua a ser 11, a contagem continua a ser 13 e a saída posterior permanece no histórico. O saldo não deve ser substituído por 13. Se a sequência temporal ou o histórico não forem fiáveis, o ajuste é bloqueado para revisão.

## 5. Condições de bloqueio da regularização automática

A regularização automática deve ser bloqueada e encaminhada para revisão se ocorrer qualquer um dos seguintes casos:

- movimentos posteriores relevantes não podem ser identificados ou ordenados com fiabilidade;
- relógio/fuso horário ou sequência offline apresentam anomalia que afeta o cálculo;
- existem operações concorrentes, versões alteradas ou conflito entre o estado lido e o estado no momento da confirmação;
- a contagem foi alterada sem preservar a evidência anterior;
- não é possível demonstrar que a autorização exigida existe;
- a conferência, a divergência ou o ajuste já foram processados e o pedido repetido pode duplicar o efeito;
- a granularidade necessária (produto/setor/lote, quando aplicável) ainda não está definida ou os dados não correspondem ao mesmo âmbito;
- o histórico não permite calcular de forma consistente o saldo corrente ou o delta.

A revisão pode resultar em correção da contagem, esclarecimento da sequência, nova autorização ou outra decisão explícita. Não deve inventar movimentos nem corrigir silenciosamente o histórico.

## 6. Separação de permissões

As seguintes capacidades são distintas e devem ser atribuídas separadamente na matriz final:

- **Contar/registar:** introduzir e submeter quantidades físicas.
- **Rever/investigar:** analisar a divergência e registar o encaminhamento.
- **Aprovar regularização:** autorizar o ajuste contabilístico.
- **Executar regularização:** aplicar o ajuste aprovado de forma atómica.
- **Encerrar/reabrir investigação:** mudar o estado da pendência com motivo e auditoria.
- **Encerrar/reabrir conferência:** controlar o ciclo de vida da conferência, sem fechar automaticamente as divergências.

A autoaprovação do conferente só pode existir como modalidade condicionada, mediante permissão específica e condições/limites previamente aprovados. Até esses detalhes serem fechados, não se presume autoaprovação ativa. Quando uma segunda aprovação for obrigatória, deve ser feita por pessoa diferente do solicitante.

## 7. Critérios candidatos para futura aprovação e teste

- **ALR-01:** uma operação real permitida que produza saldo negativo cria pendência visível e referenciada ao movimento.
- **ALR-02:** uma entrada posterior que torne o saldo positivo não apaga nem encerra a pendência.
- **ALR-03:** uma operação não relacionada continua apenas se satisfizer os controlos próprios; a pendência não cria bloqueio global.
- **ALR-04:** um utilizador sem permissão tenta encerrar a investigação; a ação é recusada e não altera o estado.
- **CONF-01:** esperado 11 e físico 13 produzem delta +2; a contagem isolada não altera o saldo.
- **CONF-02:** com corte esperado 11, contagem 13 e movimento posterior −1, ajuste autorizado +2 aplicado ao saldo corrente 10 produz saldo 12, preservando os três factos históricos.
- **CONF-03:** sequência temporal ou histórico não fiável bloqueia o ajuste automático e mantém a pendência em revisão.
- **CONF-04:** repetir a mesma confirmação não duplica o ajuste.
- **CONF-05:** encerrar a conferência como «Encerrada com pendências» preserva a divergência aberta e o seu histórico.
- **CONF-06:** encerrar/reabrir a conferência ou registar entrada posterior não fecha automaticamente a investigação.

Estes critérios são candidatos, não testes executados nem homologação. A evidência futura deverá verificar o estado persistido e o histórico, não apenas a mensagem visual.

## 8. Dependências ainda abertas

Antes de fechar a arquitetura e modelar os dados, é necessário consolidar:
- matriz de permissões por ação e perfis reais;
- critérios objetivos de segunda aprovação, autoaprovação condicionada e encaminhamento por risco;
- nomes finais dos estados e regras de fecho/reabertura da investigação;
- granularidade por setor/produto/lote e política de lotes/validade aplicável;
- contrato de ordem de eventos e deteção de relógio/fuso horário em operação offline;
- comportamento perante movimentos dependentes, concorrência e falha durante a confirmação;
- critérios e evidências finais de aceitação.

**Limite final:** este contrato não define tabelas, colunas, SQL, bibliotecas ou telas; não prova que existe implementação e não autoriza modelo de dados, código, compilação, APK, testes ou homologação.
