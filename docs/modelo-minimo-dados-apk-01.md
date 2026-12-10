# APK 0.1 — Modelo mínimo de dados e inspeção Android

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Projeto:** DABOA Kamba Estoques v1.0  
**Estado:** proposta conceptual histórica; não é esquema físico aprovado nem inventário completo da base atual.  
**Branch inspecionada originalmente:** `feat/apk-01-fundacao-autenticacao-plano`  
**Escopo original:** preparação documental da fundação e autenticação local da APK 0.1. A adenda final delimita o que foi observado nessa branch e distingue-o da implementação parcial posterior em `feat/fase-02-categorias`.

## 1. Resultado da inspeção do repositório

Foi consultada a árvore completa da branch em análise.

**Resultado observado:** o repositório contém `README.md` e documentação em `docs/`. Não foram encontrados `settings.gradle`, `build.gradle`, `gradlew`, módulo `app/`, diretório `src/`, código Kotlin, testes Android ou configuração de projeto Android.

O README também declara que este marco é documental e ainda não contém código de aplicação, base executável ou APK.

**Conclusão:** não existe uma estrutura Gradle existente nesta branch para inspecionar ou adaptar. A estrutura física Android não pode ser confirmada até ser obtida uma estrutura real do projeto ou haver autorização explícita para criar o projeto Android inicial. Não criar um segundo projeto nem afirmar que existe um módulo Android sem evidência.

## 2. Decisões já confirmadas pelo proprietário para a APK 0.1

1. O primeiro administrador só pode ser configurado quando a base ainda não tiver utilizadores.
2. Não haverá conta ou palavra-passe predefinida embutida.
3. A recuperação de acesso fica fora desta capacidade, até existir um processo próprio aprovado.
4. A proteção contra tentativas repetidas tem de possuir comportamento definido e testável.

Estas regras autorizam a modelação documental da capacidade; não aprovam automaticamente Room, o esquema físico, a arquitetura global ou a implementação.

## 3. Modelo conceptual mínimo proposto

### 3.1 `auth_users` — utilizadores locais

| Campo conceptual | Tipo lógico sugerido | Regra |
|---|---|---|
| `id` | identificador local estável | Chave primária; não depender do nome de utilizador. |
| `display_name` | texto | Nome de apresentação obrigatório. |
| `login_normalized` | texto | Obrigatório, normalizado antes de gravar e único na base. |
| `password_hash` | bytes | Resultado da derivação da palavra-passe; nunca guardar a palavra-passe original. |
| `password_salt` | bytes | Salt aleatório individual por utilizador. |
| `password_scheme` | texto/código | Identifica o algoritmo e a versão usados. |
| `password_cost` | inteiro/parâmetros versionados | Permite validar e migrar parâmetros de derivação sem adivinhação. |
| `is_active` | booleano | Conta inativa não autentica. |
| `is_initial_admin` | booleano | Indica a conta criada no fluxo inicial; não substitui a verificação transacional de que a base está vazia. |
| `created_at_utc` | instante | Data/hora de criação registada em UTC. |
| `updated_at_utc` | instante | Última alteração relevante. |

**Regras de integridade:**
- A unicidade de `login_normalized` deve ser imposta pela base de dados, não apenas pela interface.
- A criação do administrador deve verificar e inserir dentro de uma operação transacional, para impedir duas configurações iniciais concorrentes.
- O fluxo de criação inicial não deve expor uma conta padrão nem permitir repetir o bootstrap depois de existir uma conta.
- O algoritmo e os parâmetros de derivação devem ser escolhidos após inspeção de compatibilidade e teste de desempenho em aparelho-alvo; não fixar números sem medição.
- Erros de autenticação não devem revelar se o nome de utilizador existe.

### 3.2 `auth_audit_events` — auditoria de autenticação

| Campo conceptual | Tipo lógico sugerido | Regra |
|---|---|---|
| `id` | identificador local estável | Chave primária. |
| `event_type` | código enumerado | Ex.: bootstrap concluído, login, logout, conta inativa. |
| `user_id` | referência opcional | Nulo quando a conta não puder ser identificada. |
| `occurred_at_utc` | instante | Momento registado para o evento. |
| `result_code` | código enumerado | Sucesso/falha e motivo não sensível. |

**Proibições:** não registar palavras-passe, hashes, salts, tokens, palavra-passe tentada ou texto livre com segredos. Não assumir que uma auditoria guardada apenas no dispositivo é inviolável contra alguém com controlo físico avançado do dispositivo.

### 3.3 `auth_security_state` — estado persistente de limitação de tentativas

Proposta de registo único para o dispositivo, para que tentativas repetidas com nomes diferentes não contornem facilmente o limite.

| Campo conceptual | Tipo lógico sugerido | Regra |
|---|---|---|
| `id` | inteiro fixo | Uma única linha para a política local. |
| `failed_attempts` | inteiro | Contador de falhas na janela atual. |
| `window_started_at_utc` | instante | Início da janela contabilizada. |
| `blocked_until_utc` | instante opcional | Fim do período de espera, se aplicado. |
| `last_observed_time_utc` | instante | Ajuda a detetar regressões grosseiras do relógio do dispositivo. |

**Política comportamental proposta para teste — pendente de validação técnica:** após 5 falhas de autenticação dentro de 10 minutos, suspender novas tentativas por 15 minutos; aplicar a mesma resposta externa a utilizadores existentes e inexistentes; persistir o estado para que fechar/reabrir a aplicação não elimine o limite. Uma autenticação válida limpa o contador quando não existe bloqueio ativo.

**Limite conhecido:** por ser uma aplicação offline, a política local não resiste a alguém que apague os dados da aplicação, altere o sistema ou tenha controlo privilegiado do dispositivo. Alterações suspeitas do relógio devem ser tratadas de forma conservadora. Os valores 5/10/15 são uma proposta inicial testável, não uma alegação de segurança já comprovada, e devem ser revistos após teste em aparelho-alvo.

## 4. Regras transacionais e de sessão

- Verificar a existência de utilizadores e criar o administrador inicial numa única transação.
- Só abrir sessão depois de a credencial ser validada e as operações de persistência necessárias terminarem com sucesso.
- Se a base de dados falhar, não criar sessão autenticada.
- Logout remove a sessão ativa da memória e devolve a navegação ao ecrã de autenticação.
- Ao reiniciar a aplicação, exigir novo login; não persistir palavra-passe nem considerar a sessão automaticamente válida apenas por existir um utilizador.
- O conteúdo protegido não pode ser acessível através de navegação direta sem sessão válida.
- A recuperação de acesso não terá botão/fluxo que simule uma funcionalidade ainda não implementada.

## 5. Estrutura lógica proposta — não é a estrutura física existente

Após autorização para criar o projeto Android inicial, a organização poderá seguir esta separação lógica, adaptada à escala da APK 0.1:

- `app/`: entrada Android, configuração e composição principal.
- `presentation/auth/`: ecrãs Compose e estado de apresentação.
- `domain/auth/`: regras e contratos de autenticação independentes da UI.
- `data/local/`: entidades, DAO e base de dados local.
- `data/auth/`: repositório de autenticação e implementação da persistência.
- `application/auth/`: casos de uso de configuração inicial, login e logout.
- testes unitários para regras; testes de persistência e fluxo Android para os comportamentos de aceitação.

Os nomes são ilustrativos. Não criar módulos Gradle separados sem uma razão concreta; para a primeira APK, pacotes bem separados dentro de um único módulo Android podem ser mais simples de construir e manter.

## 6. Critérios de validação para o próximo gate

Antes de implementar:
- [ ] Proprietário confirma SQLite + Room para a APK 0.1.
- [ ] Proprietário revê o modelo conceptual, incluindo os campos de segurança.
- [ ] Proprietário aceita ou altera a política proposta de 5 falhas / 10 minutos / 15 minutos.
- [ ] É esclarecido que a branch atual não contém projeto Android; a criação da estrutura inicial requer autorização explícita.
- [ ] A estrutura Gradle, versões de dependências e versão Android mínima serão fixadas apenas depois de criar/inspecionar o projeto real e validar compatibilidade.

Depois de implementação autorizada, testar no mínimo: bootstrap apenas com base vazia; tentativa concorrente de bootstrap; login correto/incorreto; limitação de tentativas; persistência após reinício; logout; acesso sem sessão; modo avião; falha de persistência; ausência de segredos na auditoria.

## 7. Estado desta etapa

- Inspeção da árvore GitHub: concluída.
- Existência de estrutura Android/Gradle nesta branch: **não encontrada**.
- Modelo conceptual: **proposta preparada, não aprovada como esquema físico**.
- Código, base Room/SQLite executável, testes executados, compilação e APK: **não realizados/não confirmados**.
- Próximo gate: revisão e decisão explícita do proprietário antes de qualquer código.


## Adenda de contexto histórico e âmbito — 2026-10-24

Este documento foi produzido para a branch documental `feat/apk-01-fundacao-autenticacao-plano`. A afirmação acima de que não existia estrutura Android/Gradle refere-se exclusivamente à inspeção daquela branch naquele momento; não descreve a branch `feat/fase-02-categorias` nem o estado atual da APK 0.1.

Na branch de categorias existe Room/SQLite v2, entidades de autenticação e categorias, migração 1→2 e gestão de categorias. Este documento continua a ser uma **proposta conceptual histórica para autenticação da APK 0.1**, não uma descrição exaustiva do esquema físico atual nem um modelo global V1.0 aprovado. Consultar as secções de reconciliação em `docs/arquitetura-tecnica.md` e `docs/banco-dados.md`.

