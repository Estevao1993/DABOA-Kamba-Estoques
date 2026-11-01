# 10. Pendências e decisões dependentes de aprovação

## 10.1 Resumo das pendências que afectam a estrutura física

1. Matriz detalhada de permissões e autorizações por operação
2. Produtos que exigem lote obrigatório e uma política de validade/FEFO
3. Reversão de movimentos com dependências posteriores
4. Relógio offline e ordenação temporal confiável
5. Correção de produtos e desativação sem perder histórico
6. Backup/restauro detalhado e verificação de integridade
7. Regras finais de segunda aprovação e autoaprovação
8. Exceções reais à precisão máxima de 3 casas decimais
9. Definição final do modelo Room/SQLite e nomes de `Entity`/DAO
10. Testes e critérios de homologação

## 10.2 Recomendações técnicas sem declarar aprovação

### Permissões

- separar permissões de leitura, escrita, ajuste, reversão e restauração
- exigir autorização explícita para ações críticas
- `admin` só deve conceder direitos quando a política explícita for definida

### Lotes e validade

- fazer o lote obrigatório por produto, quando o negócio assim exigir
- bloquear saída normal de lote vencido por defeito
- manter registo de exceção autorizada e auditada

### Reversões

- manter `movimento_original_id` e `tipo_reversao`
- bloquear reversão parcial por padrão
- encaminhar casos dependentes para revisão e não automatizar cascata

### Offline

- guardar `created_at` local do evento e `source_clock` quando aplicável
- manter ordem interna e sinalizar eventos com relógio suspeito

### Backup/restauro

- usar `sha256` e verificação            
- permitir restauração somente após confirmação reforçada
- conservar cópia de segurança da base atual antes de restaurar

## 10.3 Decisões que permanecem propostas a validar

- autoaprovação limitada do conferente
- segunda aprovação em divergências críticas
- qual tipo de lote obrigatório por categoria de produto
- forma exacta de registo de backup/restauro em dispositivo
- definição de valores de rácio de alerta e thresholds sem inventar regras de negócio

## 10.4 Conclusão da fase documental

A proposta física apresentada está pronta para revisão independente. Não substitui a aprovação do Product Owner nem a homologação técnica final. O desenho foi construído para refletir as decisões consolidadas em documentação, sem inventar novas decisões como se estivessem aprovadas.
