# APK 0.1 — Modelo mínimo de dados e inspeção Android

**Projeto:** DABOA Kamba Estoques v1.0  
**Estado:** referência conceptual para revisão; não é esquema físico aprovado.  
**Branch documental histórica:** `feat/apk-01-fundacao-autenticacao-plano`.  
**Branch de implementação observada:** `feat/apk-01-auth-implementation`.

## 1. Correção do estado da inspeção

A conclusão antiga abaixo refere-se exclusivamente à árvore da branch documental histórica: nessa branch não foram encontrados ficheiros Gradle, módulo Android nem código Kotlin. Essa descrição não deve ser interpretada como estado atual do projeto.

Na branch `feat/apk-01-auth-implementation` existe uma estrutura Android com Gradle, módulo `app/`, Kotlin, Jetpack Compose e Room. O registo específico de aprovações da APK 0.1 identifica a autenticação local como implementada e a APK como experimental.

**Conclusão atual:** a estrutura Android existe na branch de implementação. A existência dessa estrutura não aprova a arquitetura global da V1.0, o esquema definitivo da base de dados, nem a homologação da APK.

## 2. Âmbito deste modelo

Este documento refere-se apenas à fundação experimental e autenticação local da APK 0.1. Não é o modelo de dados operacional de categorias, setores, produtos, lotes, movimentos, transferências, inventários, conferências, relatórios ou backup/restauro completo.

A escolha de SQLite com Room está aprovada para a fundação experimental APK 0.1, conforme o registo específico de aprovações. Essa aprovação limitada não fecha a decisão de persistência para toda a V1.0.

## 3. Entidades conceptuais da fundação

A proposta conceptual da APK 0.1 contempla:

- **Utilizadores locais:** identificador estável, nome de apresentação, identificador de login normalizado e único, dados derivados para validação segura da credencial, estado ativo/inativo e datas de criação/alteração.
- **Eventos de auditoria de autenticação:** tipo de evento, referência opcional ao utilizador, instante registado e resultado não sensível.
- **Estado de segurança local:** contagem de falhas, início da janela de contagem, fim de bloqueio quando aplicável e informação auxiliar para detetar alterações suspeitas do relógio.

Estes são campos conceptuais, não nomes ou tipos físicos aprovados. A implementação existente deve ser consultada antes de propor alterações ao modelo da APK 0.1. A auditoria não deve conter credenciais nem segredos.

## 4. Regras de integridade conceptuais

- A configuração inicial só deve estar disponível enquanto não existir utilizador.
- Não deve existir conta padrão embutida.
- A criação inicial deve ser protegida contra execuções concorrentes.
- Erros de autenticação não devem revelar se o utilizador existe.
- A sessão só pode ser aberta após validação da credencial e conclusão bem-sucedida das operações necessárias de persistência.
- Uma falha de persistência não pode ser apresentada como login concluído.
- O encerramento de sessão deve devolver a aplicação ao fluxo de autenticação.
- A auditoria não deve guardar credenciais nem segredos.
- A recuperação de acesso permanece fora do âmbito experimental até existir um processo seguro aprovado.

A política concreta de limitação de tentativas e os detalhes de autenticação devem seguir o registo de aprovações da APK 0.1, e não versões históricas deste documento.

## 5. Organização lógica — referência, não alteração de pastas

A separação lógica poderá manter a apresentação Compose, as regras/casos de uso de autenticação e os detalhes de persistência em responsabilidades distintas. Esta sugestão não exige criar módulos Gradle separados nem autoriza reorganizar os ficheiros Kotlin existentes.

## 6. Estado e gates

- Inspeção histórica da branch documental: concluída; a estrutura Android não existia naquela árvore.
- Estrutura Android atual: presente na branch `feat/apk-01-auth-implementation`.
- Autenticação APK 0.1: registada como implementada; APK experimental, não homologada.
- Modelo conceptual: referência para a fundação da APK 0.1; não é o esquema físico global da V1.0.
- Arquitetura global: continua em elaboração e não aprovada.
- Próximo gate: revisão e aprovação explícita da arquitetura global antes de avançar para o modelo de dados operacional.

**Limite:** este documento não autoriza tabelas novas, alterações a Room, código, testes, compilação, APK ou homologação.
