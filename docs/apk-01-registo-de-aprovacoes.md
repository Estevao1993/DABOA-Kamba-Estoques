# APK 0.1 — Registo de aprovações e âmbito autorizado

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Projeto:** DABOA Kamba Estoques v1.0  
**Branch de referência da implementação:** `feat/apk-01-auth-implementation`  
**Última reconciliação documental:** 2026-10-19  
**Estado:** decisões funcionais da fundação aprovadas; autenticação local implementada no código consultado; a APK continua experimental.

## 1. Decisões aprovadas pelo proprietário

1. A primeira APK terá ecrã de configuração inicial do administrador e ecrã de login.
2. O administrador inicial só pode ser criado quando ainda não existir nenhum utilizador.
3. Não haverá conta nem palavra-passe predefinida embutida.
4. A recuperação de acesso fica fora da APK 0.1 até existir um processo seguro aprovado.
5. A persistência local será SQLite com Room, para o âmbito da APK 0.1.
6. Proteção inicial contra tentativas repetidas: após 5 falhas dentro de uma janela de 10 minutos, suspender novas tentativas por 15 minutos. O estado deve persistir após fechar/reabrir a aplicação e a resposta externa não deve revelar se o utilizador existe.
7. A alteração de senha para PIN de seis dígitos foi adiada pelo proprietário depois de já ter criado a conta de administrador. A autenticação atual será mantida nesta versão experimental para evitar uma migração de credenciais desnecessária. Qualquer mudança futura deve preservar acesso à conta existente e ter fluxo de migração/testes próprio.

## 2. Âmbito autorizado

A autorização inicial abrange a fundação Android da APK 0.1, configuração Gradle, Kotlin, Jetpack Compose, Room e os fluxos de configuração inicial e login local.

A autorização não abrange automaticamente os módulos de categorias, setores, produtos, estoque, movimentos, inventário, validades, conferência diária, relatórios ou backup/restauro completo. Esses módulos continuam sujeitos aos gates documentais e às autorizações específicas.

## 3. Estado da implementação observado

Na branch `feat/apk-01-auth-implementation`, a vistoria encontrou código para:
- configuração inicial do administrador sem credenciais predefinidas;
- login local;
- sessão autenticada e logout;
- derivação/verificação de credenciais através de `PasswordHasher`;
- limitação persistente de tentativas;
- registo de eventos de auditoria;
- entidades/DAO Room e configuração Gradle Android.

O ecrã autenticado mínimo apresenta uma mensagem de boas-vindas e terminação de sessão, e informa que os módulos de estoque ainda não estão integrados nessa etapa.

**Limite da evidência:** inspeção de código não substitui execução de testes, instalação em aparelho nem verificação do comportamento em todas as condições. Para cada alegação de build/teste, consultar o workflow e o commit exatos. A release de debug, quando usada, é experimental, não é produção e não representa homologação da V1.0.

## 4. Validação e aceitação ainda necessárias

- Verificar o workflow de build/testes para o commit exato em análise.
- Instalar a APK experimental no aparelho-alvo e testar criação/login, bloqueio, logout, reinício e modo avião.
- Confirmar persistência local e falhas de armazenamento.
- Confirmar que a auditoria não guarda segredos.
- Rever os módulos operacionais e respetivos modelos/contratos antes de os implementar.

## 5. Governação

A arquitetura global da V1.0 permanece em consolidação e não é aprovada automaticamente pela fundação da APK 0.1. Nenhum módulo planeado deve ser apresentado como implementado ou homologado sem evidência correspondente.
