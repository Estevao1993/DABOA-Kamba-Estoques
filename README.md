# DABOA Kamba Estoques v1.0

Sistema profissional de gestão de estoque para Android, com funcionamento **offline-first** e persistência local.

## Visão

Destinado a farmácias, restaurantes, bares, esplanadas, hotéis, lojas e armazéns. O objetivo é controlar produtos, setores, movimentações, validades, inventários e conferências diárias com rastreabilidade e interface empresarial intuitiva.

## Estado atual — leitura por âmbito

- **Branch `main`:** mantém a linha documental e a consolidação da arquitetura global da V1.0. A sua natureza documental não significa que o repositório inteiro esteja sem código.
- **Branch `feat/apk-01-auth-implementation`:** contém a fundação Android da APK 0.1 e o fluxo de autenticação local implementado, com Kotlin, Jetpack Compose, Room, configuração inicial do administrador, login, sessão, logout, proteção contra tentativas repetidas e eventos de auditoria.
- **APK experimental:** existe uma release de debug destinada a instalação e testes, não a produção. A existência da release não equivale a homologação da aplicação completa.
- **Fase 2 — cadastro mestre:** categorias e setores estão integrados na branch-base `feat/fase-02-categorias`. A branch de trabalho `feat/fase-02-produtos-arquitetura` acrescenta o cadastro de produtos; a conclusão depende da revisão e do CI desta branch.
- **Movimentações, validades, inventário, conferência diária e relatórios:** não declarar implementados nesta etapa.
- **Arquitetura global da V1.0:** continua sujeita aos gates de revisão e aprovação previstos na documentação. A implementação limitada da APK 0.1 não aprova automaticamente a arquitetura completa.

A compilação/testes e a instalação no aparelho devem ser descritos apenas com a evidência correspondente ao commit e ao artefacto efetivamente verificados. Consultar o código, por si só, não prova que todos os testes funcionam em todos os dispositivos.

## Princípios

- APK Android instalável; funções essenciais independentes de internet, servidores e serviços na nuvem.
- Dados operacionais armazenados localmente, com backup e restauração seguros.
- Separação entre interface, regras de negócio e persistência.
- Movimentações consistentes; transferências atômicas por produto e setor.
- Divergências de inventário não ajustam automaticamente o estoque; ajustes exigem autorização e auditoria.
- Implementação incremental, revisão, testes e evidências por etapa.
- Projeto novo e independente do antigo DABOA KAMBA ESTOQUE V1.0.

## Documentação

- [Visão geral](docs/visao-geral.md)
- [Requisitos](docs/requisitos.md)
- [Módulos](docs/modulos.md)
- [Banco de dados — proposta](docs/banco-dados.md)
- [Roadmap](docs/roadmap.md)
- [Identidade institucional — em elaboração](docs/identidade-institucional.md)
- [Arquitetura técnica — base aprovada; detalhes pendentes](docs/arquitetura-tecnica.md)
- [Pacote de revisão e aprovação da arquitetura](docs/pacote-aprovacao-arquitetura.md)
- [Registo de decisões pendentes](docs/decisoes-pendentes.md)
- [Auditoria cruzada de coerência documental](docs/auditoria-coerencia-documental.md)
- [Plano APK 0.1 — fundação e autenticação](docs/plano-apk-01-fundacao-autenticacao.md)
- [Modelo mínimo de dados APK 0.1](docs/modelo-minimo-dados-apk-01.md)
- [Registo de aprovações APK 0.1](docs/apk-01-registo-de-aprovacoes.md)
- [Reconciliação do estado da APK 0.1 — 2026-10-19](docs/reconciliacao-estado-apk-2026-10-19.md)

## Governação

Proprietário aprova visão, decisões e aceitação. ChatGPT propõe arquitetura, documentação, implementação e revisão; GitHub Copilot auxilia sob revisão. GitHub mantém histórico do código e Termux apoia o desenvolvimento e os testes. Nenhum requisito planeado deve ser apresentado como implementado ou homologado.
