# 09. Plano de testes

## 9.1 Objectivo

Este plano tem como objetivo validar a integridade, a precisão, as transações e as migrações do modelo físico proposto, sem afirmar que os testes foram executados.

## 9.2 Testes por categoria

### 9.2.1 Integridade referencial

- criar produto sem unidade-base → falha
- remover categoria com produtos associados → rejeitado
- criar movimento com produto inexistente → falha
- criar lote sem produto → rejeitado

### 9.2.2 Quantidades e precisão

- produto contável com 3,5 → rejeitado
- produto mensurável com 1,250, precisão 3 → aceite
- produto mensurável com 1,2500, precisão 3 → rejeitado
- conversão de 1,250 em 3 casas decimais com factor fraccionário → rejeitado se exceder precisão

### 9.2.3 Conversões

- alterar factor em apresentação ativa cria nova versão
- movimento histórico mantém factor original
- conversão entre dimensões incompatíveis bloqueia operação

### 9.2.4 Movimentos duplicados

- duas submissões com o mesmo `external_id` produzem um único movimento
- mesma `referencia_externa` não duplica stock

### 9.2.5 Transferências

- transferência com origem sem saldo suficiente falha
- saída e entrada ficam ligadas ao mesmo `transferencia_id`
- estado em_transito não cria um saldo paralelo
- falha na recepção mantém operação consistente

### 9.2.6 Reversões

- reversão total cria movimento compensatório válido
- reversão parcial por defeito rejeitada
- relação original → reversão guardada em `revertes_movimento`
- dependências relevantes ficam em `movimento_dependencias`

### 9.2.7 Estoque negativo

- saída normal sem saldo suficiente falha em regra estrita
- saída ou perda com política diferenciada pode registar saldo negativo e alerta
- motivo e trilho de auditoria devem permanecer

### 9.2.8 Lotes e validade

- lote vencido bloqueia saída normal por defeito
- lote obrigatório numa operação sem lote -> rejeitado
- movimentos com lotes diferentes não são misturados sem regra explicita

### 9.2.9 Inventário com corte temporal

- contagem sem ajuste não altera saldo
- corte inicial não é sobrescrito após fecho
- reabertura mantém o corte original

### 9.2.10 Operações offline

- evento criado offline recebe UUID estável
- fila `offline_eventos` persiste em estado pendente
- ordem interna do evento é preservada e marcada como suspeita quando necessário

### 9.2.11 Concorrência

- duas entradas simultâneas do mesmo produto devem ser serializadas
- transação crítica não deixa saldo inconsistente

### 9.2.12 Migrações

- schema antigo migrado para o novo esquema preserva histórico
- itens críticos seguem `NOT NULL`, `UNIQUE` e `CHECK` previstos

### 9.2.13 Recuperação após falha

- transação incompleta não persiste parcialmente
- backup inválido não substitui base atual
- falha durante transferência não deixa origem/destino inconsistentes

### 9.2.14 Reconciliação dos saldos

- saldo derivado é confrontado com histórico de movimentos
- divergência é reportada sem invalidar o histórico
- cache de saldo é sempre reconcilável

## 9.3 Comportamento esperado

Em todos os testes, o comportamento esperado inclui:

- rejeição explícita da operação inválida
- registo em auditoria
- preservação do histórico
- ausência de edição silenciosa
- transação atómica ou rollback total

## 9.4 Observações finais

Este plano de testes é uma proposta para garantia e homologação futuras. Não deve ser interpretado como evidência de testes executados na main do repositório.
