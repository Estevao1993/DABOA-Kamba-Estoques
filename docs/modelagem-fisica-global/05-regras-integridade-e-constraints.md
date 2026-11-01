# 05. Regras de integridade e constraints

## 5.1 Princípio geral

A base deve garantir que qualquer operação de negócio seja consistente, auditável e reversível. O sistema deve rejeitar operações que violam regras de domínio e preservar o histórico do que já foi confirmado.

## 5.2 Regras de integridade por domínio

### Quantidades e precisão

- Nenhuma quantidade em estoque deve ser armazenada em `Float` ou `Double`
- A conversão deve operar em escala decimal exacta
- O produto define a precisão máxima aceitável
- Qualquer valor fora do intervalo válido deve falhar a transação
- O saldo nunca deve ser calculado fora do contexto do movimento histórico

### Conversões

- `conversoes_produto` guarda factor exacto e versionado
- `fator_base` deve ser positivo
- a versão de conversão usada em movimento confirmado é imutável
- conversão de dimensão diferente deve ser rejeitada sem regra específica validada

### Movimentos

- `movimentos_estoque.estado` não pode ser alterado para `confirmado` em operação de revisão sem registo de reversão adicional
- `quantidade_escala` em movimento confirmado nunca pode ser alterado
- não deve existir duplicação pela mesma referência externa sem idempotência

### Transferências

- a operação deve ser atómica entre origem e destino
- a etapa `transito` deve manter a identidade da transferência
- a origem e o destino devem referenciar o mesmo `transferencia_id`

### Inventário

- contagem e ajuste são separadas
- a contagem nunca deve reescrever movimentos anteriores
- o ajuste deve preservar o corte da sessão e revalidar movimentos seguintes

### Lotes e validade

- lote deve ser opcional por produto, mas quando exigido deve ser obrigatório em movimento e contagem
- lote vencido deve bloquear saída normal por defeito
- a saída por lote não deve misturar lote diferente num agregado sem intenção explícita

### Usuários e permissões

- ser administrador não concede permissões críticas por omissão
- a validação de autorização deve acontecer no ponto de confirmação
- o log de auditoria deve registar quem autorizou a ação e em que momento

## 5.3 CHECK constraints recomendados

### Genericos

- `CHECK(estado IN (...))`
- `CHECK(created_at IS NOT NULL)`
- `CHECK(data_operacao IS NOT NULL)`
- `CHECK(length(external_id) > 0)` quando aplicável

### Quantidades

- `CHECK(quantidade_escala >= 0)` para valores de inventário em movimento de entrada/saída, salvo quando a natureza do movimento requer diferença positiva/negativa
- `CHECK(precisao_decimal BETWEEN 0 AND 3)`
- `CHECK(fator_base > 0)`

### Inventário

- `CHECK(diferenca_escala = quantidade_contada_escala - quantidade_esperada_escala)` quando implementado

### Fluxos de autorização

- `CHECK((estado = 'confirmado' AND usuario_id IS NOT NULL) OR estado <> 'confirmado')`

## 5.4 Índices críticos

- `idx_produtos_estabelecimento_codigo`
- `idx_movimentos_produto_data`
- `idx_movimentos_lote_data`
- `idx_transferencias_estado`
- `idx_inventario_sessao_estado`
- `idx_auditoria_eventos_entidade_data`
- `idx_online_eventos_status`

## 5.5 Regras de unicidade e idempotência

- `external_id` único em entidades de integração
- referência externa única para operações de mesmo pedido
- na criação de movimento, a idempotência deve ser protegida por `reference_key`

## 5.6 Regra de preservação histórica

Nenhuma linha de histórico comprovado deve ser alterada em operação normal. Apesar de existir “estado” atualizado, a entidade histórica deve manter o valor original e criar novos registros de correção ou reversão.

## 5.7 Risco de integridade principal

O maior risco é permitir que um ajuste ou uma reversão crie inconsistência financeira/operacional sem preservar ligação ao evento base. A estrutura da proposta mitiga isso com:

- `movimento_origem_id`
- `conversao_id` snapshot
- `data_operacao` estável
- `usuario_id` responsável
- `external_id` para idempotência
