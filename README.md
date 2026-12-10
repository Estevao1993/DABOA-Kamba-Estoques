# DABOA Kamba Estoques

Aplicação Android nativa de gestão de stock, concebida para funcionar **offline-first**, com persistência local e rastreabilidade operacional.

## Objetivo do produto

Uma aplicação única, adaptável a supermercados, farmácias, lojas, bares, restaurantes, roulottes, armazéns e outros negócios que gerem produtos e stock.

## Estado real do projeto

O repositório contém uma fundação Android funcional em evolução, não a aplicação comercial completa.

**Implementado no código atualmente auditado:**
- Kotlin, Jetpack Compose, Room/SQLite e configuração Android.
- Autenticação local, preparação inicial do administrador, sessão, logout e controlos de segurança.
- Cadastro local de categorias, setores e produtos.
- Base Room v4, com migrações v1→v2, v2→v3 e v3→v4.
- Componentes de backup/restauro V1 em desenvolvimento, sujeitos a validação e fecho do contrato.

**Planeado/aprovado, mas ainda não deve ser apresentado como implementado:**
- Motor transacional de stock e ledger de movimentos.
- Localizações, saldos derivados, lotes, validade e FEFO.
- Entradas, saídas, transferências em duas fases e receções parciais.
- Inventário, ajustes autorizados e conferência diária integrada no inventário.
- Consultas avançadas, leitura de códigos de barras e relatórios PDF.
- Dashboard operacional completo, auditoria de stock e backup/restauro integral homologado.

A presença de requisitos ou testes propostos não prova implementação ou execução. O estado deve ser confirmado pelo código e pelos resultados de CI do commit específico.

## Princípios obrigatórios

- Offline-first; operações essenciais sem internet.
- Histórico de movimentos confirmados como fonte oficial da verdade.
- Saldos derivados e reconstruíveis; nunca saldo editável no produto.
- Stock negativo proibido por padrão.
- Contagem física não ajusta stock automaticamente.
- Transferência em duas fases com stock em trânsito.
- Movimentos confirmados imutáveis; correções por eventos compensatórios.
- Operações críticas transacionais, idempotentes e auditáveis.
- Backup/restauro validado antes de ser considerado concluído.

## Decisões aprovadas

Consultar [Matriz Final de Decisões Operacionais e Técnicas v1.0](docs/decisoes-operacionais-tecnicas-v1.0.md). Esta matriz aprova regras e princípios documentais, não o esquema Room futuro nem a implementação.

## Estrutura documental

- [Visão geral](docs/visao-geral.md)
- [Requisitos e âmbito](docs/requisitos.md)
- [Módulos e capacidades](docs/modulos.md)
- [Roadmap e gates](docs/roadmap.md)
- [Arquitetura técnica](docs/arquitetura-tecnica.md)
- [Matriz de decisões aprovada](docs/decisoes-operacionais-tecnicas-v1.0.md)
- [Modelo de dados — proposta anterior](docs/banco-dados.md)
- [Auditoria de persistência Room v4](docs/auditoria-persistencia-room-v4.md)
- [Identidade institucional](docs/identidade-institucional.md)

## Desenvolvimento e governação

O proprietário define o produto e aprova a aceitação. O trabalho técnico é realizado incrementalmente em branches, com revisão, testes e evidências. Nenhuma branch de limpeza deve apagar histórico de dados, migrações, testes ou funcionalidades aprovadas. Não integrar alterações sem CI e revisão adequados.

## Fora do âmbito atual

Sincronização cloud, ERP externo, BI avançado, CSV como módulo de exportação, preços/moeda como módulo independente e automações não essenciais.
