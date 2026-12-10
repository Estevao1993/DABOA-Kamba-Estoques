# Roadmap — DABOA Kamba Estoques

**Estado:** plano consolidado com decisões operacionais v1.0 aprovadas. O roadmap não equivale a implementação.

## Estado atual confirmado

A fundação Android e o cadastro mestre parcial existem no repositório: autenticação local, categorias, setores, produtos e Room v4. O núcleo transacional de stock ainda não está implementado no commit de referência auditado. Os componentes de backup/restauro estão em desenvolvimento e não devem ser declarados homologados.

## Sequência de trabalho

### Gate 0 — Limpeza e consolidação
- Remover apenas dependências e ficheiros comprovadamente sem uso.
- Corrigir contradições documentais e atualizar o estado real do repositório.
- Executar CI e comparar artefactos equivalentes antes de afirmar redução do APK.
- Preservar histórico, migrações, testes, contratos e funcionalidades aprovadas.

### Gate 1 — Especificação física Room v5.0
- Definir entidades, campos, relações, chaves estrangeiras, constraints e índices.
- Definir migração Room v4→v5 sem inventar saldos históricos.
- Atualizar contrato de backup/restauro e cobertura de todas as entidades.
- Preparar testes de migração, integridade, idempotência, concorrência e reconstrução de projeções.
- Rever a especificação antes de qualquer implementação.

### Gate 2 — Núcleo transacional
- Ledger imutável de movimentos confirmados.
- Saldos derivados por produto, localização e lote.
- Unidade-base, precisão decimal exata e conversões históricas.
- Stock inicial por movimento SALDO_INICIAL.
- Entradas e saídas com regras de disponibilidade.

### Gate 3 — Transferências e ocorrências
- Expedição, trânsito e confirmação de receção.
- Receções parciais e multi-produto/multi-lote.
- Ocorrências para falta, excesso, dano e divergências.
- Quarentena e regularização controlada.

### Gate 4 — Lotes, validade e inventário
- Lotes e validade configuráveis por produto.
- FEFO configurável.
- Inventário com contagem, revisão, aprovação e ajuste separado.
- Conferência diária integrada no inventário.

### Gate 5 — Consultas e operação
- Consultas e pesquisa.
- Leitura de código de barras.
- Dashboard operacional.
- Auditoria consultável.

### Gate 6 — Relatórios e backup
- Relatórios de stock, movimentos, inventário, validade, stock baixo e transferências em PDF.
- Backup/restauro offline completo, versionado e validado.
- Testes de recuperação e integridade.

### Gate 7 — Qualidade e homologação
- Testes unitários, instrumentados, migração e regressão.
- Testes em Android API 26 e versões alvo suportadas.
- Testes em dispositivos físicos representativos.
- Medição de desempenho, consumo e tamanho do APK.
- Homologação somente com evidência e aceitação registadas.

## Regras de avanço

1. Não iniciar modelagem física antes de fechar a especificação Room v5.0.
2. Não iniciar um módulo sem contratos, casos-limite e critérios de teste.
3. Implementar em branches pequenas, com revisão e CI.
4. Não remover funcionalidades aprovadas para reduzir tamanho.
5. Não marcar requisito como concluído com base apenas em documentação ou código sem teste.
6. Não integrar alterações com CI pendente ou falhado.

## Fora do âmbito

Sincronização cloud, ERP externo, BI avançado, CSV como módulo de exportação, preços/moeda como módulo independente e automações não essenciais.
