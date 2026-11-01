# 06. Transações, fluxos de dados e cálculo de saldo

## 6.1 Visão geral

O sistema deve tratar cada operação crítica como uma transação atómica e registrar o evento antes de recalcular qualquer projeção.

## 6.2 Cálculo do saldo

A recomendação é:

- `saldo_real = somatório dos movimentos confirmados normalizados`
- `quantidade_esperada = estoque_inicial + entradas + recebimentos - saídas - perdas - transferências - ajustes` conforme a política
- `diferenca = quantidade_contada - quantidade_esperada`

A regra de negócio do projeto prevê que o ajuste seja separado da contagem; portanto, o cálculo do saldo atual deve ser derivado dos movimentos confirmados e dos ajustes autorizados, não da contagem em si.

## 6.3 Operação crítica: criação do estoque inicial

Transação:

1. validar sessão de abertura
2. criar `estoque_inicial_sessao`
3. validar produto, local, lote, quantidade e usuário
4. inserir linhas em `estoque_inicial_item`
5. criar um movimento de entrada inicial confirmando o stock
6. registrar auditoria
7. confirmar transação

Garantias:

- atomicidade
- consistência
- idempotência por `external_id`
- auditoria do responável

## 6.4 Operação crítica: confirmação de entrada

- validar produto, quantidade, unidade e lote
- resolver conversão por apresentação ativa
- normalizar para unidade-base
- inserir `movimentos_estoque`
- inserir `linhas_movimento`
- aquando aplicável, atualizar estado de lote
- registrar auditoria

## 6.5 Operação crítica: confirmação de saída

- validar saldo suficiente na origem quando a regra exigir
- bloquear quando existir lote vencido sem exceção autorizada
- registrar linha de saída com snapshot
- aplicar a transação atómica
- se falhar, não gravar qualquer parte da operação

## 6.6 Operação crítica: perda/desperdício

- não deve ser confundida com saída normal
- registrar motivo e categoria
- se houver saldo negativo permitido, deve ficar rastreado e alertado
- deve manter referência à operação que causou o evento

## 6.7 Operação crítica: despacho de transferência

- criar `transferencias_estoque`
- registrar etapa de expedição
- debitar origem
- manter saldo em trânsito
- não concluir antes da confirmação de origem e destino

## 6.8 Operação crítica: recepção de transferência

- validar `transferencia_id`
- confirmar etapa de trânsito e recepção
- aplicar crédito ao destino
- manter origem e destino ligados à mesma operação

## 6.9 Operação crítica: reversão

- criar `revertes_movimento`
- garantir que o evento original não seja apagado
- compensar por quantidade e tipo correto
- bloquear reversão parcial por padrão
- registrar auditoria e motivo

## 6.10 Operação crítica: fecho de inventário

- congelar `inventario_sessao`
- registrar `corte_inicial` e `corte_final`
- impedir alterações em contagens já confirmadas
- gerar divergências, sem ajustar saldo automaticamente

## 6.11 Operação crítica: aplicação de ajuste

- somente após revisão autorizada
- registrar `ajustes_estoque`
- aplicar delta ao saldo corrente
- preservar corte inicial e histórico original

## 6.12 Operação crítica: alteração de permissões

- usar transação especial com `usuarios_permissoes`
- manter log completo
- impedir alteração silenciosa de permissões críticas
- exigir auditoria e, se aplicável, segunda aprovação

## 6.13 Riscos e mitigação

### Atomicidade

- usar `BEGIN IMMEDIATE` em SQLite quando necessário
- confirmar apenas no final

### Consistência

- validar saldo e apresentação antes da gravação
- aplicar constraints em nível SQL e validações em DAO/repository

### Integridade referencial

- todas as chaves estrangeiras com `ON DELETE RESTRICT` ou equivalente
- registos históricos nunca apagados sem registo explícito

### Idempotência

- `external_id` e `reference_key` devem impedir duplicação
- a mesma chamada repetida não deve criar dois eventos equivalentes

### Recuperação após falha

- usar transações por operação
- manter `offline_eventos` para eventos pendentes
- em caso de falha após parte da transação, a base deve permanecer consistente

## 6.14 Regra de reconciliacao de resumo

A tabela de saldo ou projecção deve ser tratada como cache derivado e reconcilável. A revisão da consistência deve comparar:

- total de movimento confirmado
- saldo acumulado em cache
- diferenciais por produto, lote, localização e estado

Se houver divergência, a fonte de verdade continua a ser o histórico de movimentos.
