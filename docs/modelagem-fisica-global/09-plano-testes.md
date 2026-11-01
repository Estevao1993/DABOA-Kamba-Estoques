# 09. Plano de testes

## 9.1 Objectivo

O plano de testes destina-se a validar integridade, precisão, transações e migrações do modelo físico proposto, sem afirmar que foi executado.

## 9.2 Testes por categoria

### 9.2.1 Integridade referencial

- criar produto sem categoria válida → falha
- remover categoria com produtos associados → rejeitado
- criar movimento com `produto_id` inexistente → falha
- criar lote sem produto associado → rejeitado

### 9.2.2 Quantidades e precisão

- produto contável com 3,5 → rejeitado
- produto mensurável com 1,250, precisão 3 → aceite
- produto mensurável com 1,2500, precisão 3 → rejeitado
- produto com unidade-base kg e fator 0,5 → aceite somente se válido e exacto

### 9.2.3 Conversões

- mudar factor em versão ativa cria nova versão
- movimento antigo conserva factor antigo
- conversão entre dimensões incompatíveis bloqueia operação e não cria movimento

### 9.2.4 Movimentos duplicados

- receber a mesma `external_id` duas vezes deve produzir um único registro
- operação repetida com mesma referência não duplica stock

### 9.2.5 Transferências

- despacho sem saldo suficiente deve falhar
- recepção de transferência só deve alterar destino após confirmação de origem
- falha na recepção deve manter operação consistente

### 9.2.6 Reversões

- reversão de movimento de entrada gera compensação negativa
- reversão parcial por defeito rejeitada
- reversão de movimento com dependência em conferência deve ficar em revisão

### 9.2.7 Estoque negativo

- movimento de saída com saldo insuficiente em regra normal deve falhar
- saída/ perda/ extravio validado pode criar saldo negativo com marca de alerta
- saldo negativo deve manter rastreabilidade de origem e motivo

### 9.2.8 Lotes e validade

- lote vencido não permite saída normal
- lote obrigatório com produto `exige_lote = 1` bloqueia operação sem lote
- mesma transação com lotes diferentes não mistura informações sem suporte explícito

### 9.2.9 Inventário com corte temporal

- contagem submissa não altera saldo sem ajuste autorizado
- corte em `inventario_sessao` é imutável na sessão fechada
- fluxo de reabertura preserva corte original

### 9.2.10 Operações offline

- evento criado offline com UUID estável deve ser persistido em fila
- evento com relógio inconsistente deve ser marcado como suspeito
- após reconciliação, ordem interna deve ser preservada

### 9.2.11 Concorrência

- duas entradas simultâneas do mesmo produto sem controlo devem ser serializadas
- lock de transação evitar inconsistência em saldo crítico

### 9.2.12 Migrações

- schema antigo migrado para novo esquema conserva históricos
- campos críticos preservados após migração
- índices criados sem perda de dados

### 9.2.13 Recuperação após falha

- transação incompleta não persiste parcialmente
- backup inválido não substitui base atual
- falha durante transferência não deixa origem/destino inconsistente

### 9.2.14 Reconciliação dos saldos

- comparar saldo derivado com histórico de movimentos
- divergência reportada sem assumir que o cache está correcto
- processo de reconciliação deve usar histórico como fonte de verdade

## 9.3 Comportamento esperado

Em todos os testes, o comportamento esperado é:

- rejeição explícita da operação inválida
- registro da auditoria
- ausência de alteração silenciosa em histórico
- manutenção da integridade referencial
- transação atomica ou rollback completo

## 9.4 Observações finais

Este plano de testes é uma proposta de garantia para futura implementação e homologação. Não afirma que os testes foram executados na main do repositório.
