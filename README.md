# DABOA Kamba Estoques v1.0

Sistema profissional de gestão de estoque para Android, com funcionamento **100% offline** e persistência local em SQLite.

## Visão
Destinado a farmácias, restaurantes, bares, esplanadas, hotéis, lojas e armazéns. O objetivo é controlar produtos, setores, movimentações, validades, inventários e conferências diárias com rastreabilidade e interface empresarial intuitiva.

## Estado
**Fase 0 — documentação inicial em elaboração.** Este repositório ainda não contém código de aplicação, banco de dados executável ou APK. A arquitetura e os contratos técnicos serão submetidos à aprovação do proprietário antes da implementação.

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
- [Arquitetura técnica — em elaboração](docs/arquitetura-tecnica.md)

## Governação
Proprietário aprova visão, decisões e aceitação. ChatGPT propõe arquitetura, documentação, implementação e revisão; GitHub Copilot auxilia sob revisão. GitHub mantém histórico do código e Termux apoia o desenvolvimento e os testes. Nenhum requisito planeado deve ser apresentado como implementado ou homologado.
