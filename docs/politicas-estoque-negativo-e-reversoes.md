# Propostas de política — estoque negativo, cancelamentos e correções

**Estado:** política técnica selecionada e registada após delegação explícita do proprietário para escolher a alternativa mais coerente com o produto; sujeita a revisão futura, sem autorização de implementação.  
**Finalidade:** explicitar decisões que afetam a integridade do estoque e o futuro modelo de dados.  
**Limite:** este documento não autoriza implementação, criação de esquema físico, alteração de regras já aprovadas ou homologação.

## 1. Regras de leitura

- As alternativas abaixo são opções de decisão, não requisitos aprovados.
- A política da secção 2.5 foi selecionada no âmbito da delegação explícita do proprietário; não foi escolhida por silêncio nem por conveniência técnica.
- A decisão define a regra funcional candidata para consolidação documental; não autoriza código, esquema físico, APK ou testes de homologação.
- O estoque esperado continua derivado das movimentações válidas; não pode existir ajuste silencioso para “corrigir” um saldo.

## 2. Política de estoque negativo

### 2.1 Decisão técnica selecionada

**Política diferenciada por operação: permitir saldo negativo em saídas operacionais que efetivamente ocorreram, com alerta e rastreabilidade; exigir saldo suficiente na origem para transferências normais.**

Esta escolha foi feita após o proprietário delegar explicitamente ao assistente a análise e seleção da política mais coerente com o DABOA Kamba Estoques. É uma decisão de política funcional/documental, não uma autorização de implementação. O proprietário mantém a possibilidade de rever a política posteriormente.

### 2.2 Comportamento por tipo de operação

| Operação | Regra selecionada | Salvaguarda |
|---|---|---|
| Saída/venda efetivamente ocorrida | Pode ser registada mesmo que produza saldo negativo. | Mostrar alerta claro, saldo anterior e resultante, operação, produto/local e responsável; preservar o movimento e o histórico. |
| Perda, extravio ou desperdício efetivamente identificado | A ocorrência pode ser registada mesmo quando excede o saldo registado, produzindo saldo negativo quando aplicável. | Sinalizar insuficiência como divergência a investigar; não assumir que o saldo anterior representa a quantidade física real nem marcar a divergência como resolvida automaticamente. |
| Transferência normal entre setores/locais | Exigir saldo suficiente na origem no momento de confirmação. | Se insuficiente, rejeitar a transferência normal sem débito nem crédito parcial. Qualquer futuro mecanismo de exceção exige decisão própria e autorização específica. |
| Inventário/conferência | A contagem e a diferença não alteram automaticamente o saldo contabilístico. | Qualquer regularização deve ser uma operação separada, autorizada, justificada e auditada segundo política própria. |
| Entrada posterior após saldo negativo | Registar a entrada normalmente e recalcular o saldo a partir dos movimentos válidos. | A entrada não apaga a origem, o alerta nem o histórico da divergência anterior. |

### 2.3 Exemplo de saída/venda

Saldo registado: 10 unidades. Saída efetivamente ocorrida: 12 unidades. Saldo resultante: −2.

O sistema pode registar a operação e deve apresentar o saldo negativo como divergência entre o histórico registado e o saldo resultante. O número negativo não prova que existiam fisicamente unidades negativas; sinaliza que, segundo os movimentos registados, a operação ultrapassou o saldo anterior.

### 2.4 Exemplo de transferência

Setor A tem 3 unidades registadas e é solicitada uma transferência normal de 5 para o setor B. A transferência deve ser bloqueada por insuficiência na origem. Não se deve creditar o setor B nem debitar parcialmente o setor A. A divergência deve ser investigada e tratada pelo fluxo adequado antes da transferência normal.

A saída da origem e a entrada no destino continuam a ser **atómicas**: ou ambas são confirmadas, ou nenhuma é aplicada. A verificação de saldo suficiente deve ser segura perante operações concorrentes.

### 2.5 Consequências e limites da decisão

- Alertas de saldo negativo devem ser identificáveis e rastreáveis; não são apenas decoração visual.
- O histórico da operação que originou a divergência deve ser preservado.
- Uma entrada posterior que torne o saldo positivo não encerra automaticamente a investigação.
- Não se deve inventar uma entrada, alterar a quantidade histórica ou apagar um movimento para eliminar o saldo negativo.
- O tratamento de permissões, cancelamentos, reversões e ajustes continua sujeito às decisões próprias ainda pendentes.
- A política não substitui as regras específicas que possam ser necessárias para produtos com lote/validade, nem decide unidades e precisão.
- A regra aplica-se ao saldo calculado por produto e setor/local e, se a rastreabilidade por lote vier a ser aprovada, deverá ser harmonizada com essa granularidade antes da modelagem definitiva.

### 2.6 Critérios de aceitação propostos para futura aprovação e teste

- **NEG-01:** saída/venda, perda, extravio ou desperdício efetivamente ocorrido pode produzir saldo negativo conforme a política acima; o sistema mostra alerta e mantém a rastreabilidade da operação.
- **NEG-02:** transferência normal com saldo insuficiente na origem é rejeitada sem débito na origem nem crédito no destino.
- **NEG-03:** operações concorrentes não podem perder movimentos nem aplicar parcialmente uma transferência; a validação da origem ocorre de forma consistente no momento da confirmação.
- **NEG-04:** o alerta identifica pelo menos produto, setor/local, saldo anterior, quantidade, saldo resultante, tipo de operação e responsável, conforme os dados disponíveis e os contratos a definir.
- **NEG-05:** entrada posterior, contagem física ou consulta de relatório não apaga nem encerra automaticamente a divergência; nenhuma operação rejeitada ou aceite altera o histórico silenciosamente.

Estes critérios foram alinhados à política selecionada, mas ainda não foram formalmente aprovados como plano de teste, executados ou homologados.


### 2.7 Tratamento operacional do alerta — preferência em revisão

**Parecer técnico:** a alternativa de menor atrito e melhor equilíbrio para a V1.0 é permitir que as operações não relacionadas continuem e destacar no painel o produto com saldo negativo até que a divergência seja analisada. O alerta deve ser visível e rastreável, não um bloqueio geral do trabalho.

Comportamento proposto:
- Quando uma operação real produzir saldo negativo, criar/atualizar uma pendência visível no painel associada ao produto e ao setor/local afetado.
- Mostrar, sempre que os dados estiverem disponíveis, saldo anterior, quantidade movimentada, saldo resultante, tipo de operação, responsável e instante.
- Não bloquear outras operações só porque existe uma pendência de saldo negativo; continuam a aplicar-se os controlos próprios de cada operação, incluindo saldo suficiente para transferências normais.
- A pendência não desaparece só porque uma entrada posterior torna o saldo positivo. Deve permanecer rastreável até ser explicitamente analisada/encaminhada conforme o fluxo que vier a ser aprovado.
- Para evitar burocracia, esta proposta não exige autorização superior para cada saída real nem um relatório longo em cada ocorrência. A necessidade de observação, quem pode marcar a análise como concluída e os casos de escalonamento permanecem por definir na política de permissões.

**Estado desta sub-regra:** recomendação técnica apoiada pelo proprietário para continuidade do trabalho; ainda não registada como aprovação funcional definitiva. Deve ser consolidada com permissões, critérios de aceitação e ciclo de vida dos alertas antes da aprovação da arquitetura. Nenhum código ou teste foi autorizado por esta alteração.


### 2.8 Reconciliação com divergências e regularizações de inventário

- Uma saída, venda, perda, extravio ou desperdício efetivamente ocorrido continua a ser registado segundo a regra aplicável, mesmo quando produz saldo negativo; o alerta e a investigação não autorizam a criação de movimentos artificiais.
- A contagem física apenas apresenta a divergência. Qualquer ajuste é um evento separado, autorizado, justificado e auditável.
- Antes de confirmar uma regularização, revalidar o saldo corrente, o corte da conferência e todos os movimentos posteriores relevantes. Aplicar o delta validado ao saldo corrente; nunca substituir o saldo corrente por uma contagem antiga.
- Se a regularização puder produzir saldo negativo inesperado, ou se movimentos posteriores tornarem o resultado incerto, impedir a confirmação automática e encaminhar para revisão autorizada.
- Não resolver a divergência automaticamente por uma entrada posterior, por saldo entretanto positivo ou pela criação de perda/desperdício não comprovado. Preservar a referência entre conferência, divergência, ajuste e movimentos relacionados.
- Esta salvaguarda não bloqueia o registo do acontecimento real que ocorreu; impede apenas uma regularização incerta ou artificial. Permissões concretas, escalonamento e critérios de teste continuam pendentes de aprovação.


## 3. Cancelamento, reversão e correção de movimentações

### 3.1 Princípio de rastreabilidade proposto

Uma movimentação confirmada não deve desaparecer silenciosamente do histórico. Cancelar uma operação ainda não confirmada é diferente de reverter uma movimentação já persistida. A forma exata de implementar esta distinção depende da decisão do proprietário e da modelagem posterior.

### 3.2 Alternativas para movimentos já confirmados

| Opção | Comportamento proposto | Consequência / risco |
|---|---|---|
| **A — Reversão compensatória** | Preservar o movimento original e criar um movimento inverso ligado a ele, com motivo, autor e data/hora. | Mantém trilha explícita; exige regras para reversão parcial, transferências e efeitos já consumidos por outras operações. |
| **B — Anulação lógica auditada** | Preservar o registo, marcar estado de anulado e recalcular o saldo apenas conforme regra formal de exclusão lógica. | Pode ser mais simples para consulta, mas precisa definir como manter o livro de movimentos consistente e como tratar relações dependentes. |
| **C — Reversão ou correção conforme o tipo de operação** | Definir um procedimento distinto por tipo de movimento, sempre sem apagar o histórico original. | Mais preciso, porém amplia a complexidade das regras, testes e permissões. |

**Recomendação técnica para discussão, não decisão:** evitar eliminação física de movimentos confirmados. Reversão compensatória explícita é uma alternativa auditável, mas ainda exige definir os efeitos de movimentos dependentes e transferências.

### 3.3 Casos que devem ser decididos

- Operação em rascunho/pendente versus operação confirmada e persistida.
- Quem pode cancelar antes da confirmação e quem pode autorizar reversão depois dela.
- Motivo obrigatório, referência ao movimento original, responsável e data/hora.
- Reversão integral versus parcial; se parcial for permitida, como validar quantidade e saldo.
- Transferência: reversão coerente das duas pernas, sem deixar origem/destino inconsistentes.
- Movimentos posteriores que já dependam do saldo alterado.
- Correção de dados descritivos versus correção de quantidade/efeito no estoque.
- Efeito da reversão em inventários, conferências, relatórios e auditoria.
- Operações não reversíveis e procedimento de exceção.
- Proteção contra dupla reversão, repetição de pedido e concorrência.

### 3.4 Critérios de aceitação propostos

- **REV-01:** cancelar uma operação não confirmada não cria movimento contabilístico.
- **REV-02:** uma movimentação confirmada não pode ser removida silenciosamente.
- **REV-03:** uma reversão autorizada mantém referência rastreável ao original e regista autor, motivo e data/hora.
- **REV-04:** a mesma operação original não pode ser revertida duas vezes por repetição acidental.
- **REV-05:** reversão de transferência não deixa apenas uma das duas pernas aplicada.
- **REV-06:** o saldo resultante é derivável do histórico válido, sem edição manual de saldo.
- **REV-07:** efeitos sobre movimentos posteriores, inventários e relatórios seguem a política formal aprovada.

Estes critérios ainda não foram executados nem aprovados.

## 4. Decisões e pendências remanescentes

1. **Registado:** política diferenciada de saldo negativo conforme a secção 2. A transferência normal exige saldo suficiente na origem; saídas operacionais efetivamente ocorridas podem produzir saldo negativo com alerta e rastreabilidade.
2. **Pendente:** perfis e permissões concretos, incluindo quem pode registar cada tipo de operação e autorizar ajustes.
3. **Pendente:** política de cancelamento antes da confirmação.
4. **Pendente:** política de reversão após persistência, integral/parcial e tratamento de movimentos posteriores.
5. **Pendente:** efeitos formais das reversões em transferências, inventários, conferências, relatórios e auditoria.
6. **Pendente:** transformar NEG/REV em critérios finais, aprovar plano de teste e recolher evidência quando a execução for autorizada.

## 5. Estado e próximo passo

- **DECIDIDO DOCUMENTALMENTE:** política diferenciada de saldo negativo, escolhida sob delegação explícita do proprietário; detalhes na secção 2.
- **PENDENTE:** cancelamentos/reversões, permissões, ajustes e critérios finais de aceitação.
- **NÃO IMPLEMENTADO:** código, base de dados física, esquema definitivo ou telas.
- **NÃO TESTADO/HOMOLOGADO:** todos os critérios NEG-* e REV-*.
- **Próxima ação:** alinhar requisitos, registo de decisões, fluxos e auditoria com a política selecionada; depois continuar a revisão das restantes decisões P0.


## Reconciliação normativa — 2026-11-01

A política diferenciada de saldo negativo está registada como decisão documental, não como mera alternativa: saídas/vendas e perdas, extravios ou desperdícios efectivamente ocorridos podem gerar saldo negativo com alerta e rastreabilidade; transferências normais exigem saldo suficiente na origem; inventário/conferência não ajustam automaticamente o saldo; entrada posterior não apaga a origem nem fecha automaticamente a divergência.

O fluxo de cancelamento/reversão também tem direcção consolidada: cancelar antes da confirmação; após persistência, compensação auditável; transferências/reversões atómicas; repetição idempotente; reversão parcial bloqueada por omissão; dependências encaminhadas para revisão, sem cascata automática. Ver `politica-ajustes-cancelamentos-reversoes.md` e `decisoes-operacionais-fecho-a-d.md`.

**Atenção ao alcance:** o tratamento operacional detalhado do alerta de saldo negativo (quem analisa, quando se considera resolvido e escalonamento) continua em revisão; não está fechado por esta decisão. Também permanecem pendentes a matriz detalhada de permissões, autoridade para resolver movimentos dependentes e os testes NEG/REV. Não declarar os critérios como executados ou homologados.
