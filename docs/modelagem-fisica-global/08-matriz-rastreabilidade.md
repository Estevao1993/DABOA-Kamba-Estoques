# 08. Matriz de rastreabilidade

## 8.1 Estrutura da matriz

A matriz tem como objetivo ligar requisitos, decisões, entidades, constraints e testes.

| Requisito | Decisão | Entidade | Campo / Constraint | Transação | Teste |
|---|---|---|---|---|---|
| unidade-base por produto | definir produto com unidade-base explícita | produtos | unidade_base_id | criação de produto | validar criação de produto sem unidade |
| precisão máxima 3 casas decimais | definir precisão por produto | produtos | precisao_decimal | validação de entrada | rejeitar 3,4567 para precisão 3 |
| versões de conversão | manter fator histórico | conversoes_produto | versao + fator_base | entrada/saída | garantir snapshot imutável |
| movimento confirmado imutável | preservar histórico | movimentos_estoque | estado + quantidade_escala | reversão | tentativa de edição falha |
| transferências atómicas | origem e destino em transação | transferencias_estoque | estado + relac. de etapas | despacho/recepção | transferências com falha não gravam metade |
| conferência por corte | separar contagem e ajuste | inventario_sessao | corte_inicial | fecho inventário | contagem não altera saldo |
| saldo negativo por regra diferenciada | permitir alerta e rastreabilidade | movimentos_estoque | tipo_movimento + motivo | saída/perda | saldo negativo com motivo é registrado |
| lotes e validade | rastreio por lote | lotes_produto | codigo_lote + data_validade | entrada/saída | saída de lote vencido bloqueada |
| auditoria | log de eventos | auditoria_eventos | tipo_evento + payload_json | qualquer ação crítica | log criado na ação |
| backup/restauro | metadados de backup | backup_metadados | sha256 + estado | backup/restauro | restauração rejeita cópia inválida |

## 8.2 Casos por domínio

### 8.2.1 Unidades e conversões

- requisito: mesmo produto com diferentes apresentações
- entidade: `apresentacoes_produto` + `conversoes_produto`
- regra: factor exacto e versionado

### 8.2.2 Estoque inicial

- requisito: abertura de operações sem duplicação
- entidade: `estoque_inicial_sessao` + `estoque_inicial_item`
- regra: transação atómica e idempotência por referência única

### 8.2.3 Transferência

- requisito: origem/destino atómicos
- entidade: `transferencias_estoque` + `transferencia_etapas`
- regra: mesma operação com etapa de expedição e recepção

### 8.2.4 Inventário

- requisito: corte explícito e revisão
- entidade: `inventario_sessao` + `inventario_contagem` + `inventario_divergencia`
- regra: os ajustes não substituem histórico

## 8.3 Critério de rastreabilidade mínima

Toda decisão funcional ou técnica desta proposta deve ter um rastreio para:

- requisito funcional
- entidade de persistência
- campo ou constraint relevante
- transação na qual é aplicada
- teste de validação

Se faltar qualquer um destes itens, a decisão deve ser tratada como proposta não estabilizada.
