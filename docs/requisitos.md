# Requisitos e âmbito — DABOA Kamba Estoques v1.0

**Estado:** âmbito funcional aprovado documentalmente; implementação parcial. Consultar [matriz de decisões operacionais e técnicas v1.0](decisoes-operacionais-tecnicas-v1.0.md) para regras normativas.

## 1. Objetivo

Aplicação Android nativa, offline-first, para gestão de stock em diferentes tipos de estabelecimento, com rastreabilidade, integridade transacional e operação simples.

## 2. Requisitos funcionais aprovados

- Autenticação local, gestão de utilizadores e permissões.
- Dashboard operacional.
- Cadastro de categorias, setores, localizações e produtos.
- Stock inicial registado como movimento SALDO_INICIAL.
- Entradas e saídas.
- Transferências em duas fases, com stock em trânsito e confirmação de receção.
- Receções parciais, ocorrências e regularização autorizada.
- Lotes e validade quando aplicáveis; FEFO configurável por produto.
- Consultas e pesquisa por produto, categoria, código, localização e lote.
- Leitura de código de barras.
- Inventário com contagem, revisão, aprovação e ajuste separado.
- Conferência diária integrada no inventário.
- Relatórios exportáveis em PDF, preferencialmente offline.
- Auditoria das operações críticas.
- Backup/restauro local, íntegro e versionado.
- Configurações.

## 3. Regras obrigatórias de stock

- O ledger de movimentos confirmados é a fonte oficial da verdade; saldos são derivados.
- Stock negativo proibido por padrão.
- Disponibilidade considera apenas stock elegível; trânsito e quarentena não são disponíveis.
- Movimentos confirmados são imutáveis; correções são compensatórias.
- Unidade-base por produto; conversões determinísticas e fator usado guardado em cada movimento.
- Quantidades críticas usam precisão decimal exata.
- Inventário não altera saldo automaticamente.
- Ajustes exigem autorização, motivo e auditoria.
- Transferência: saída da disponibilidade da origem na expedição; trânsito independente; entrada na disponibilidade do destino após receção.
- Divergências, faltas, excessos e danos são ocorrências rastreáveis; não são perdas automáticas.
- Operações críticas são transacionais, idempotentes e protegidas contra concorrência.
- Backup/restauro cobre todas as entidades, valida integridade e preserva consistência.

## 4. Requisitos não funcionais

- Android nativo, Kotlin, Jetpack Compose, Room/SQLite.
- Operação essencial offline-first.
- Separação entre apresentação, aplicação, domínio e dados.
- Migrações versionadas e testadas.
- Credenciais protegidas; nunca armazenadas em texto simples.
- Sem dados reais, palavras-passe ou bases operacionais no repositório.
- Interface responsiva, acessível e adequada a utilização diária.

## 5. Estado de implementação

No commit auditado da fundação existem autenticação local, categorias, setores, produtos e Room v4. O núcleo de stock, transferências, lotes, inventário, scanner e relatórios PDF continuam por implementar. Os componentes de backup/restauro estão em desenvolvimento; não considerar concluídos sem testes integrais.

## 6. Fora do âmbito desta fase

- Sincronização cloud.
- Integração ERP externo.
- BI avançado.
- Exportação CSV como módulo.
- Preços/moeda como módulo independente.
- Automações não essenciais.

## 7. Critério de conclusão

Cada capacidade só pode ser declarada concluída após implementação identificável, testes adequados executados, evidência associada ao commit e revisão. A homologação exige validação funcional no ambiente e dispositivos definidos.
