# 08. Matriz de rastreabilidade

## 8.1 Estrutura da matriz

A matriz tem como objetivo ligar requisito, decisão, entidade, constraint e teste.

| Requisito | Decisão | Entidade | Campo / Constraint | Transação | Teste |
|---|---|---|---|---|---|
| unidade-base por produto | produto com uma unidade-base explícita | produtos | unidade_base_id | criação do produto | validar ausência de unidade-base |
| precisão máxima 3 casas decimais | escala inteira com precisão máxima 3 | produtos | precisao_decimal | validação de entrada | rejeitar 3,4567 |
| conversão explícita por apresentação | factor racional positivo, reduzido e versionado (unidades-base por unidade de apresentação) | conversoes_produto | fator_numerador + fator_denominador + versao | criação/uso de apresentação | divisão exacta na escala 1000; rejeitar resto, fracção não reduzida ou overflow |
| movimento confirmado imutável | histórico permanece e não é alterado; factor aplicado fica congelado no detalhe | movimento_linhas | quantidade_escala, fator_snapshot_numerador, fator_snapshot_denominador, conversao_id | confirmação/reversão | snapshot completo e imutável; edição após confirmação falha |
| transferência atómica | saída + entrada ligadas ao mesmo `transferencia_id` | transferencias_estoque + movimentos_estoque | movimento_saida_id + movimento_entrada_id | despacho/recepção | falha parcial não grava metade |
| trânsito sem stock paralelo | estado da transferência e não tabela paralela | transferencias_estoque | estado | expedição/transito/recepção | estado em_transito sem saldo paralelo |
| reversão compensatória | compensação ligada ao original | reverses_movimento | movimento_original_id | reversão | histórico original preservado |
| idempotência | external_id único e referência externa única | movimentos_estoque + offline_eventos | external_id | repetição de pedido | segunda submissão não duplica |
| contagem separada do ajuste | contagem não altera saldo | inventario_contagem + ajustes_estoque | diferenca_escala | fecho de inventário | ajuste autoriza delta |
| auditoria | log do evento | auditoria_eventos | payload_json | qualquer ação crítica | evento registado |

## 8.2 Casos por domínio

### 8.2.1 Unidades e conversões

- requisito: mesmo produto com diferentes apresentações
- entidade: `apresentacoes_produto`, `conversoes_produto`
- regra: factor exacto e versionado como `fator_numerador / fator_denominador`; conversão da quantidade escalada deve dividir sem resto e preservar o snapshot numérico no movimento

### 8.2.2 Estoque inicial

- requisito: abertura de stock sem duplicação
- entidade: `estoque_inicial_sessao`, `estoque_inicial_item`, `movimentos_estoque`
- regra: transação atómica e idempotência

### 8.2.3 Transferência

- requisito: origem/destino atómicos
- entidade: `transferencias_estoque`, `transferencia_etapas`, `movimentos_estoque`
- regra: mesma operação com duas pernas e um estado de trânsito

### 8.2.4 Inventário

- requisito: corte explícito e revisão
- entidade: `inventario_sessao`, `inventario_contagem`, `inventario_divergencia`
- regra: ajuste separado e ligado ao evento de contagem

## 8.3 Critério mínimo de rastreabilidade

Toda decisão funcional ou técnica deve responder a:

- requisito funcional
- entidade de persistência
- campo/constraint relevante
- transação em que se aplica
- teste correspondente

Se faltar um destes elementos, a decisão deve continuar a ser tratada como recomendação a validar.
