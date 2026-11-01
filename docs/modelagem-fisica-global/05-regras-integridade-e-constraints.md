# 05. Regras de integridade e constraints

## 5.1 Princípio geral

A base deve garantir que qualquer operação de negócio seja consistente, auditável e reversível. O sistema deve rejeitar operações que violam regras de domínio e preservar o histórico do que já foi confirmado.

## 5.2 Regras de integridade por domínio

### Quantidades e precisão

- nenhuma quantidade em stock deve ser armazenada em `FLOAT`, `DOUBLE` ou `REAL`
- a partir da V1.0, o valor decimal exato deve ser representado em `INTEGER` escalado
- a escala recomendada é `1000` para 3 casas decimais
- caso a conversão gere mais casas do que a precisão permitida, a operação falha sem arredondamento
- o saldo nunca deve ser calculado fora do contexto do histórico de movimentos

### Conversões

- `conversoes_produto` guarda um factor directo e positivo
- a versão e o factor usados no movimento confirmado são imutáveis
- conversões entre dimensões incompatíveis devem ser rejeitadas sem regra específica validada
- campos do snapshot (`fator_snapshot`, `conversao_id`) devem ser preservados como snapshot histórico

### Movimentos

- `movimentos_estoque` é a fonte principal do livro de stock
- `movimento_linhas` detalha a parcela do movimento, mas não substitui a entidade mãe
- `quantidade_escala` e `fator_snapshot` não devem mudar após confirmação
- idempotência deve ser protegida por `external_id` e `referencia_externa`

### Transferências

- a operação de transferência deve ser atómica entre origem e destino
- `transferencias_estoque` define o agrupamento lógico da operação
- o “trânsito” é um estado da transferência e não um saldo paralelo
- origem e destino devem manter ligação explícita ao mesmo `transferencia_id`

### Inventário

- contagem, divergência e ajuste são eventos distintos
- a contagem não deve reescrever o saldo histórico
- o ajuste deve preservar o corte da sessão e revalidar movimentos posteriores

### Lotes e validade

- lote deve ser opcional por produto, mas obrigatório quando a regra assim exigir
- lote vencido deve bloquear saída normal por defeito
- saída de lotes diferentes não deve ser agregada sem clareza explícita de regra de negócio

### Usuários e permissões

- `admin` não concede poderes críticos por omissão
- validação da permissão deve ser feita no ponto de confirmação
- auditoria deve guardar actor, ação e contexto

## 5.3 Constraints recomendadas

### Quantidades

- `CHECK(quantidade_escala >= 0)` para valores de stock em movimento normal, salvo casos explícitos de diferença positiva/negativa
- `CHECK(precisao_decimal BETWEEN 0 AND 3)`
- `CHECK(fator_base > 0)`
- `CHECK(fator_escala > 0)`

### Estados

- `CHECK(estado IN ('rascunho','confirmado','cancelado','pendente_revisao','revertido'))` em `movimentos_estoque`
- `CHECK(estado IN ('agendada','expedida','em_transito','recebida','cancelada','rejeitada'))` em `transferencias_estoque`
- `CHECK(estado IN ('aberta','em_contagem','fechada','reaberta','cancelada'))` em `inventario_sessao`

### Relacionamentos

- `CHECK(movimento_saida_id <> movimento_entrada_id)` em `transferencias_estoque`
- `CHECK(movimento_original_id <> movimento_reversao_id)` em `revertes_movimento`
- `CHECK((estado = 'confirmado' AND usuario_id IS NOT NULL) OR estado <> 'confirmado')` em movimentos e sessões críticas

## 5.4 Índices críticos

- `(produto_id, data_operacao)` em `movimentos_estoque`
- `(transferencia_id)` em `movimentos_estoque`
- `(lote_id)` em `movimentos_estoque`
- `(estado)` em `transferencias_estoque`
- `(sessao_id, produto_id)` em `inventario_contagem`
- `(entidade, entidade_id, data_evento)` em `auditoria_eventos`
- `(status)` em `offline_eventos`

## 5.5 Regras de unicidade e idempotência

- `external_id` deve ser único em entidades integradas ou offline
- `referencia_externa` deve ser única para a mesma operação de negócio quando aplicada
- operações repetidas devem ser tratadas pela lógica de idempotência e nunca gerar stock duplicado

## 5.6 Regra de preservação histórica

Nenhuma linha de histórico comprovado deve ser alterada em operação normal. A correção passa pela criação de um novo evento associado ao original ou pela compensação explícita.

## 5.7 Risco principal de integridade

O principal risco é ausência de ligação clara entre cabeçalho e detalhe, ou entre movimento e reversão. Isso cria cópias de realidade em tabelas diferentes. A proposta mitiga isso garantindo:

- um livro central em `movimentos_estoque`
- detalhe em `movimento_linhas`
- contexto adicional em `transferencias_estoque`, `revertes_movimento`, `ajustes_estoque`, `movimento_dependencias`
- histórico imutável e ações compensatórias com vínculo explícito
