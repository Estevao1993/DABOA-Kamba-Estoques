# Modelo físico global da base de dados — DABOA Kamba Estoques v1.0

## Visão geral

Este conjunto documental apresenta uma proposta física de base de dados para o projecto DABOA Kamba Estoques v1.0, em Android nativo com Kotlin, Jetpack Compose, Room e SQLite local.

Importante: esta proposta é documental e técnica, não é implementação nem aprovação funcional. O documento acompanha o estado atual da main do repositório e traduz as decisões consolidadas e as pendências em estrutura física sugerida para futura implementação.

## Estado do documento

- Base tecnológica aprovada: Android nativo, Kotlin, Jetpack Compose, SQLite/Room
- Modelo lógico de unidades/apresentações/conversões: consolidado e documentado
- Esquema físico global: proposta técnica em revisão documental
- Não é código executável, nem migração real, nem alteração de entidades Room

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

A proposta baseia-se na regra de que o histórico de movimentos confirmados é a fonte de verdade. Saldos e projecções são vistas derivadas do histórico, nunca fontes independentes.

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

## Limites desta proposta

- Não substitui decisões de Product Owner
- Não valida permissões finais, autoaprovação, lote obrigatório por produto ou backup/restauro completo
- Não cria código, não altera ficheiros Kotlin, nem migrações reais
- Mantém explicitamente o que é “proposta a validar” versus “decisão consolidada”

## Status final recomendado

A proposta está pronta para revisão independente, mas ainda depende de validação funcional dos pontos pendentes listados no documento de pendências.
