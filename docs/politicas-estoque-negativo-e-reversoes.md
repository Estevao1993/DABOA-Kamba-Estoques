# Propostas de política — estoque negativo, cancelamentos e correções

**Estado:** proposta para revisão do proprietário; não aprovada.  
**Finalidade:** explicitar decisões que afetam a integridade do estoque e o futuro modelo de dados.  
**Limite:** este documento não autoriza implementação, criação de esquema físico, alteração de regras já aprovadas ou homologação.

## 1. Regras de leitura

- As alternativas abaixo são opções de decisão, não requisitos aprovados.
- Nenhuma alternativa é escolhida por omissão, conveniência técnica, silêncio ou commit.
- Antes da modelagem documental definitiva, o proprietário deve decidir as políticas e os casos de exceção.
- O estoque esperado deve continuar derivado das movimentações válidas; não deve existir ajuste silencioso para “corrigir” um saldo.

## 2. Política de estoque negativo

### 2.1 Pergunta a decidir

O que o sistema deve fazer quando uma saída, perda, extravio ou transferência de origem faria o saldo disponível do produto/local ficar abaixo de zero?

### 2.2 Alternativas

| Opção | Comportamento proposto | Consequência / risco |
|---|---|---|
| **A — Bloquear sempre** | Rejeitar a operação se o saldo disponível for insuficiente. Não registar movimento parcial. | Maior proteção do saldo; pode impedir registos legítimos quando o estoque físico está atrasado ou incorreto. |
| **B — Permitir apenas com autorização explícita** | Bloquear por padrão; um perfil autorizado pode aprovar a exceção com motivo obrigatório e trilha de auditoria. | Flexibilidade controlada; exige definir quem autoriza, em que operações e como o saldo negativo aparece nos relatórios. |
| **C — Permitir e sinalizar** | Aceitar a operação e apresentar saldo negativo/alerta, mantendo responsável e motivo conforme política a definir. | Registo operacional mais flexível; maior risco de saldo negativo persistente e de uso indevido. |

**Recomendação técnica para discussão, não decisão:** A é a opção mais simples e conservadora para V1.0. A escolha depende da operação real do negócio e requer aprovação explícita.

### 2.3 Casos que a decisão deve cobrir

- Saída/venda, perda, extravio e desperdício.
- Transferência: o débito na origem não pode deixar um estado parcial; a entrada no destino e a saída da origem devem ser atómicas.
- Concorrência: duas operações simultâneas não podem ambas consumir o mesmo saldo disponível.
- Saldo por produto, setor/local e, se aprovado, lote.
- Produto com saldo zero, saldo insuficiente, unidade fracionável e ajuste autorizado.
- Mensagem de erro compreensível sem perder os dados ainda não confirmados.

### 2.4 Critérios de aceitação propostos

- **NEG-01:** dada uma operação que exceda o saldo, o resultado corresponde exatamente à política aprovada.
- **NEG-02:** uma transferência rejeitada não deixa débito na origem nem crédito no destino.
- **NEG-03:** duas operações concorrentes são serializadas/validadas de forma que não violem a política aprovada.
- **NEG-04:** qualquer exceção autorizada, se a opção escolhida a permitir, regista autor, motivo, instante e referência à operação.
- **NEG-05:** nenhuma rejeição ou exceção cria movimentos parciais ou altera o histórico silenciosamente.

Estes critérios ainda não foram executados nem aprovados.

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

## 4. Decisões a registar

Antes de fechar a arquitetura e iniciar a modelagem documental definitiva, registar explicitamente:

1. Política de estoque negativo: A, B, C ou regra delimitada por operação.
2. Âmbito da autorização e perfis que podem aprovar exceções.
3. Política de cancelamento antes da confirmação.
4. Política de reversão após persistência: A, B ou C, com exceções descritas.
5. Reversão integral/parcial e tratamento de movimentos posteriores.
6. Efeitos sobre transferências, inventários, conferências, relatórios e auditoria.
7. Critérios de aceitação finais e evidências necessárias para os testar.

## 5. Estado e próximo passo

- **Documentado:** alternativas, riscos, casos-limite e critérios propostos.
- **Não decidido:** todas as opções e permissões descritas neste documento.
- **Não implementado por este documento:** código, banco de dados físico, esquema definitivo ou telas.
- **Não testado/homologado:** todos os critérios NEG-* e REV-*.
- **Próxima ação:** revisão explícita do proprietário e atualização coordenada de requisitos, arquitetura, decisões pendentes e fluxos antes de fechar a modelagem documental.
