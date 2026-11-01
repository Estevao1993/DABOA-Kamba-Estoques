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

Importante: continua a ser documentação técnica e não implementação. Não altera código Kotlin, entidades Room, DAOs, AppDatabase, Gradle, workflows e não cria migrações reais.

## Estado do documento

- Base tecnológica aprovada: Android nativo, Kotlin, Jetpack Compose, SQLite/Room
- Modelo lógico de unidades/apresentações/conversões: consolidado e documentado
- Esquema físico global: proposta técnica em revisão documental, com correções da segunda revisão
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
10. Pendências e decisões dependentes de aprovação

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

- Não usar Float nem Double para stock
- Preferir Integer escalado por produto
- Escala recomendada para V1.0: 3 casas decimais na unidade-base
- Quantidade em stock armazenada como `quantidade_escala = quantidade_base * 1000`
- Exemplo: 1,250 kg => `1250`; 13 unidades => `13`
- `quantidade_escala` deve ser sempre inteiro
- se a operação gerar valor fora da precisão, falha explícita sem arredondamento silencioso

## Limites desta proposta

- Não substitui decisões de Product Owner
- Não valida permissões finais, autoaprovação, lote obrigatório por produto nem backup/restauro completo
- Não cria código, não altera ficheiros Kotlin, nem migrações reais
- Mantém explícito o que é “proposta a validar” versus “decisão consolidada”

## Status final recomendado

A proposta está pronta para revisão independente, mas continua dependente de validação funcional dos pontos listados no documento de pendências.
