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
10. Critérios finais e plano de testes de homologação

## 10.2 Recomendações técnicas sem declarar aprovação

### Permissões

- separar permissões de leitura, escrita, ajuste, reversão e restauração
- exigir autorização explícita para ações críticas
- `admin` não deve conceder permissões críticas por omissão

### Lotes e validade

- tornar o lote obrigatório por produto quando o negócio exigir
- bloquear saída normal de lote vencido por defeito
- manter registo de exceção autorizada e auditada

### Reversões

- usar `revertes_movimento` como registo de compensação e manter `movimento_original_id`
- bloquear reversão parcial por omissão
- encaminhar dependências para revisão e não automatizar cascata

### Offline

- guardar `created_at` local e `source_clock` quando aplicável
- manter ordem interna e sinalizar eventos com relógio suspeito

### Backup/restauro

- usar `sha256` e verificação
- permitir restauração apenas após confirmação reforçada
- manter cópia de segurança da base atual antes da restauração

## 10.3 Pontos que continuam em proposta a validar

- autoaprovação limitada do conferente
- segunda aprovação em divergências críticas
- qual o tipo de lote obrigatório por categoria de produto
- como o backup/restauro deve ser registado no dispositivo
- limiares de alerta e thresholds sem inventar regras de negócio

## 10.4 Conclusão da fase documental

A proposta física apresentada está pronta para revisão independente. Não substitui a aprovação do Product Owner nem a homologação técnica final. O desenho foi construído para refletir as decisões consolidadas em documentação e para eliminar ambiguidades de modelagem, sem transformar recomendações técnicas em decisões aprovadas.
