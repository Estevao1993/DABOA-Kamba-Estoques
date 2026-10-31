# Propostas de política — estoque negativo, cancelamentos e correções

**Estado documental atualizado (2026-10-31):** política diferenciada de saldo negativo selecionada documentalmente; regras-base de cancelamento/reversão alinhadas à decisão C do fecho A–D. Parâmetros operacionais remanescentes continuam pendentes. Sem autorização de implementação, testes ou homologação.  
**Finalidade:** explicitar decisões que afetam a integridade do estoque e o futuro modelo de dados.  
**Limite:** este documento não autoriza implementação, criação de esquema físico, alteração de regras já aprovadas ou homologação.

## 1. Regras de leitura

- As regras decididas documentalmente nas secções 2 e 3 prevalecem sobre alternativas e propostas históricas deste documento.
- A decisão da política de saldo negativo decorreu de delegação explícita do proprietário; as regras-base de cancelamento/reversão foram posteriormente fechadas na decisão C de A–D.
- O registo define direção funcional/documental; não autoriza código, esquema físico, APK, testes ou homologação.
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
- As regras-base de perfis, autorização explícita, cancelamento antes da confirmação e correção posterior por evento compensatório auditável estão decididas documentalmente em A–D. Configuração por conta/âmbito, limites de segunda aprovação e resolução de dependências continuam pendentes.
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

### 3.1 Princípio de rastreabilidade decidido documentalmente

A decisão C do fecho operacional A–D estabeleceu a regra-base: um rascunho pode ser cancelado antes da confirmação, sem evento contabilístico; depois de confirmado, o movimento é imutável no fluxo normal e um erro é corrigido por evento compensatório auditável ligado ao original, com motivo, autor e instante. Não se apaga nem se altera silenciosamente o movimento confirmado. A modelagem e a implementação permanecem sujeitas aos respetivos gates.

### 3.2 Regra-base de correção e salvaguardas

- Corrigir movimento confirmado por evento compensatório integral, ligado ao original e com motivo, autor e instante; se necessário, registar o movimento correto como novo evento.
- Impedir dupla compensação acidental do mesmo movimento.
- Transferência e reversão de transferência são atómicas: origem e destino são tratados juntos, nunca apenas uma perna.
- Reversão parcial permanece desativada por omissão na V1.0.
- Se existirem movimentos posteriores dependentes, impacto em lote ou conferência encerrada, não executar reversão automática simples; encaminhar para revisão controlada.
- Se a reversão puder produzir saldo negativo, bloquear a execução automática e exigir análise/autorização específica. Esta regra não impede o registo de uma saída, perda, extravio ou desperdício que realmente ocorreu, nos termos da política de saldo negativo.
- A autorização é explícita e validada no ponto de confirmação; o título de Administrador não concede automaticamente essa permissão.

### 3.3 Parâmetros ainda por definir

- Configuração por conta/âmbito das permissões para solicitar, rever e confirmar operações corretivas.
- Critérios objetivos de segunda aprovação e limites de risco; quando exigida, a aprovação deve ser de pessoa diferente do solicitante.
- Autoridade e procedimento para concluir a revisão de movimentos posteriores dependentes, lotes ou conferências encerradas.
- Eventuais exceções de reversão parcial; permanece desativada por omissão.
- Efeitos detalhados em relatórios e demais projeções, a fechar na modelagem e nas políticas específicas.
- Critérios finais de aceitação e plano de teste, ainda não aprovados/executados.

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

1. **Decidido documentalmente:** política diferenciada de saldo negativo conforme a secção 2.
2. **Decidido documentalmente (decisão C):** cancelamento apenas antes da confirmação; correção de movimento confirmado por evento compensatório auditável, sem apagar o original; transferências/reversões atómicas; revisão controlada para movimentos dependentes.
3. **Decidido como padrão seguro (decisão B):** perfis-base Operador, Supervisor/Responsável e Administrador; permissões críticas explícitas; Administrador sem poderes críticos automáticos.
4. **Ainda por especificar:** configuração por conta/âmbito, limites e critérios de segunda aprovação, autoridade para resolver dependências e eventuais exceções de reversão parcial.
5. **Ainda por aprovar/testar:** critérios finais NEG/REV, plano de testes e evidências de execução/homologação.

## 5. Estado e próximo passo

- **DECIDIDO DOCUMENTALMENTE:** política diferenciada de saldo negativo (secção 2) e regras-base de cancelamento/reversão da decisão C (secção 3).
- **DECIDIDO COMO PADRÃO SEGURO:** perfis-base Operador, Supervisor/Responsável e Administrador, menor privilégio e autorização explícita para operações críticas, conforme decisão B.
- **PENDENTE:** configuração de permissões por conta/âmbito, limites e critérios objetivos de segunda aprovação, resolução de movimentos dependentes e eventuais exceções de reversão parcial.
- **NÃO IMPLEMENTADO:** código, base de dados física, esquema definitivo ou telas decorrentes desta política.
- **NÃO TESTADO/HOMOLOGADO:** critérios NEG-* e REV-* não foram executados nem homologados.
- **Próxima ação:** manter os parâmetros pendentes identificados e submetê-los aos gates próprios antes da modelagem/implementação das capacidades dependentes.
