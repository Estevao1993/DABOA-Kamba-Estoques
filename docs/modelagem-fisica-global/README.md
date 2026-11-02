# Modelo físico global da base de dados — DABOA Kamba Estoques v1.0

## Visão geral

Este conjunto documental apresenta a segunda revisão da proposta física da base de dados para o projecto DABOA Kamba Estoques v1.0, em Android nativo com Kotlin, Jetpack Compose, Room e SQLite local.

A revisão foi ajustada para corrigir os pontos identificados na primeira revisão:

- representação decimal exacta em SQLite e limites de INTEGER
- estrutura definitiva de movimentos e linhas de movimento
- relação entre transferência, saída, trânsito e recepção
- reversões, idempotência e dependências
- dicionário completo por entidade, com tipos SQLite, PK/FK, nullability, UNIQUE, CHECK e índices
- coerência entre ERD, transacções, constraints e testes
- propriedade composta de estabelecimento, armazém, sector, localização, produto, categoria e lote
- transferência V1.0 limitada a um produto e a armazéns distintos do mesmo estabelecimento

Importante: continua a ser documentação técnica e não implementação. Não altera código Kotlin, entidades Room, DAOs, AppDatabase, Gradle, workflows e não cria migrações reais.

## Estado do documento

- Base tecnológica aprovada: Android nativo, Kotlin, Jetpack Compose, SQLite/Room
- Modelo lógico de unidades/apresentações/conversões: consolidado e documentado
- Baseline funcional PO-01 a PO-13: consolidada documentalmente por delegação do Product Owner
- Room v4: fundação de autenticação/categorias/sectores/produtos observada em branches de desenvolvimento
- Esquema físico global: candidato documental produzido no documento 12, revisto no documento 13 e ainda NÃO APROVADO
- Sem implementação no código da main

## Índice

1. Diagnóstico do estado actual
2. Modelo físico global proposto
3. Dicionário de dados
4. ERD e relações
5. Regras de integridade e constraints
6. Transações, fluxos e cálculo de saldo
7. Room/SQLite e estratégia de migração
8. Matriz de rastreabilidade
9. Plano de testes
10. Pendências, decisões e estado consolidado
11. Reconciliação de branches e baseline Room v4
12. Modelo físico candidato
13. Relatório de revisão integrada

## Decisão principal da proposta

A proposta baseia-se na regra de que o histórico de movimentos confirmados é a fonte de verdade. Saldos e projecções são visões derivadas do histórico, nunca fontes independentes.

A arquitectura física tenta reduzir ambiguidade, preservar histórico, impedir edição silenciosa de eventos confirmados e manter transacções atómicas em operações críticas.

## Estrutura geral recomendada

- Estabelecimentos e armazéns
- Sectores e localizações
- Categorias e produtos
- Unidades, apresentações e conversões
- Estoque inicial e sessões de abertura
- Movimentos e linhas
- Transferências e etapas de trânsito
- Lotes, validade e rastreabilidade
- Inventários, contagens, divergências e ajustes
- Utilizadores, perfis, permissões e auditoria
- Backup/restauro e metadados de consistência

## Regras de representação decimal exacta em SQLite

- Não usar `Float` nem `Double` para stock.
- Todas as quantidades, incluindo as contáveis, devem manter-se em `INTEGER` escalado por unidade-base com factor de escala `1000`.
- Regra de escala: `quantidade_escala = quantidade_base * 1000` para qualquer valor com precisão até 3 casas decimais.
- Para contagem inteira, `quantidade_escala` continua em escala 1000; por exemplo: `13` unidades => `13000`, `1` unidade => `1000`.
- Qualquer cálculo de stock deve operar em inteiros e em escala 1000; a conversão para apresentação final acontece apenas na leitura.
- `quantidade_escala` deve ser sempre inteiro e exacto; não há arredondamento nem truncamento silenciosos.
- A precisão por produto ou unidade-base deve ficar entre `0` e `3` casas decimais.
- Se a operação produzir um valor fora da escala permitida ou exceder o limite seguro do `INTEGER` em SQLite, a operação falha explicitamente e não é gravada.
- A validação da escala e do limite de precisão acontece antes do `INSERT`/`UPDATE`; não é permitido persistir valores em `Float`/`Double` nem em valores não escalados.

## Limites desta proposta

- Não substitui a aprovação formal do modelo físico pelo Product Owner.
- A baseline PO-01 a PO-13 está fechada documentalmente; os limites técnicos remanescentes estão enumerados nos documentos 10 e 13.
- Máquina documental de divergência/recontagem/devolução está especificada; faltam implementação e testes. A política criptográfica de backup está aprovada; parâmetros KDF/envelope e testes reais permanecem por validar. Parâmetros numéricos de risco e execução Room também permanecem pendentes.
- Define requisitos documentais de backup/restauro e migração segura, mas não contém implementação Room/SQLite, cadeia real de migrações, schemas exportados nem testes instrumentados executados.
- Não cria código, não altera ficheiros Kotlin, nem migrações reais.
- Mantém explícito o que é “proposta a validar” versus “decisão consolidada”

## Estado actual

A baseline funcional PO-01 a PO-13 está consolidada. O candidato físico está no documento 12 e o resultado da revisão integrada está no documento 13. Room v4 na branch de categorias é a baseline provisória de leitura; as branches continuam divergentes e não foram integradas. O esquema físico global continua **NÃO APROVADO**. Não houve implementação física global, migração real, teste instrumentado, merge, build ou release nesta fase.

- reversões V1.0 integrais com correspondência 1:1 por linha (`reversao_linhas`), dependências de saldo e reversão atómica das duas pernas de transferência

- inventário temporal: sequência local imutável do livro, snapshot esperado por linha de contagem e ajuste por delta sobre o saldo corrente

- lotes: obrigatoriedade por produto, validade inclusiva, bloqueio de saída vencida e sugestão FEFO com override auditado

- fila offline idempotente por envelope completo, conflitos append-only, lease/token e ordenação local por instalação


## Validação técnica de backup

O documento [`14-validacao-tecnica-criptografia-backup.md`](14-validacao-tecnica-criptografia-backup.md) regista a compatibilidade documentada das APIs Android, o perfil criptográfico candidato, o desenho do envelope/AAD e os benchmarks/testes ainda obrigatórios. A análise documental não equivale a execução de testes nem autoriza implementação; o modelo físico global permanece NÃO APROVADO.


## Vectores e benchmark criptográfico

O documento [`15-vectores-criptograficos-e-protocolo-benchmark.md`](15-vectores-criptograficos-e-protocolo-benchmark.md) contém vectores de referência PBKDF2/AES-GCM cruzados em Java SE/Python e o protocolo de benchmark Android. Estes resultados não são testes Android; o modelo físico global continua NÃO APROVADO.
