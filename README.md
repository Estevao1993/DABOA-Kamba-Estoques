# DABOA Kamba Estoques v1.0

Sistema profissional de gestão de estoque para Android, com funcionamento **offline-first** e persistência local.

## Visão

Destinado a farmácias, restaurantes, bares, esplanadas, hotéis, lojas e armazéns. O objetivo é controlar produtos, setores, movimentações, validades, inventários e conferências diárias com rastreabilidade e interface empresarial intuitiva.

## Estado atual

A branch `feat/apk-01-fundacao-autenticacao-plano` contém agora a **estrutura Android inicial da APK 0.1**: configuração Gradle, módulo Android, base visual Compose, prévia dos ecrãs de autenticação e modelo inicial Room.

**Atenção:** a estrutura ainda não foi validada por Gradle Sync/build, testes, instalação ou geração de APK. Os ecrãs são uma prévia; os botões de configuração e login estão desativados até a lógica segura de autenticação ser implementada e testada. Este repositório não contém ainda uma APK comprovadamente instalável.

A arquitetura global e os requisitos da V1.0 continuam em consolidação. A criação da fundação da APK 0.1 não equivale à aprovação integral da arquitetura.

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
- [Pacote de revisão e aprovação da arquitetura — não aprovado](docs/pacote-aprovacao-arquitetura.md)
- [Registo de decisões pendentes](docs/decisoes-pendentes.md)
- [Auditoria cruzada de coerência documental](docs/auditoria-coerencia-documental.md)
- [Plano APK 0.1 — fundação e autenticação](docs/plano-apk-01-fundacao-autenticacao.md)
- [Modelo mínimo de dados APK 0.1](docs/modelo-minimo-dados-apk-01.md)
- [Registo de aprovações APK 0.1](docs/apk-01-registo-de-aprovacoes.md)

## Governação

Proprietário aprova visão, decisões e aceitação. ChatGPT propõe arquitetura, documentação, implementação e revisão; GitHub Copilot auxilia sob revisão. GitHub mantém histórico do código e Termux apoia o desenvolvimento e os testes. Nenhum requisito planeado deve ser apresentado como implementado ou homologado.
