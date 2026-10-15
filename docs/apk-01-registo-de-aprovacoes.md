# APK 0.1 — Registo de aprovações e âmbito autorizado

**Projeto:** DABOA Kamba Estoques v1.0  
**Branch de trabalho:** `feat/apk-01-fundacao-autenticacao-plano`  
**Data do registo:** 2026-10-15  
**Estado:** decisões funcionais aprovadas; estrutura inicial criada; build e testes ainda não verificados.

## 1. Decisões aprovadas pelo proprietário

1. A primeira APK terá ecrã de configuração inicial do administrador e ecrã de login.
2. O administrador inicial só pode ser criado quando ainda não existir nenhum utilizador.
3. Não haverá conta nem palavra-passe predefinida embutida.
4. A recuperação de acesso fica fora da APK 0.1 até existir um processo seguro aprovado.
5. A persistência local será SQLite com Room, para o âmbito da APK 0.1.
6. Regra inicial proposta e aprovada para proteção contra tentativas repetidas: após 5 falhas dentro de uma janela de 10 minutos, suspender novas tentativas por 15 minutos. O estado deve persistir após fechar/reabrir a aplicação e a resposta externa não deve revelar se o utilizador existe.

## 2. Âmbito autorizado nesta alteração

O proprietário autorizou a criação da estrutura Android inicial da APK 0.1, incluindo configuração Gradle, módulo Android, Kotlin, Jetpack Compose, preparação Room e estrutura visual dos ecrãs de configuração inicial e login.

Esta autorização é limitada à fundação e autenticação da APK 0.1. Não autoriza antecipar os módulos de produtos, categorias, estoque, movimentos, inventário, validades, conferência diária, relatórios ou backup/restauro completo.

## 3. Estado real da implementação

Esta alteração cria a estrutura Gradle, configuração inicial do módulo Android, tema Compose, prévia visual dos ecrãs e entidades/DAO Room de autenticação.

**Ainda não implementado:** lógica de criação do administrador, derivação/verificação de senha, transação de bootstrap, login, sessão, logout, limitação de tentativas, gravação de eventos de auditoria e proteção efetiva de navegação.

Os botões dos ecrãs permanecem desativados intencionalmente. A interface avisa que é uma prévia e que não se deve introduzir uma senha real nesta versão estrutural.

## 4. Validação pendente

- Executar Gradle Sync e build de debug em ambiente Android com JDK 17 e Android SDK adequado.
- Confirmar disponibilidade/compatibilidade das versões fixadas e corrigir eventuais problemas de compilação.
- Gerar e inspecionar o esquema Room.
- Criar testes unitários e de integração para bootstrap, login, logout, persistência e bloqueio.
- Instalar e testar num dispositivo Android, incluindo modo avião e reinício da aplicação.
- Registar comandos, ambiente, resultados e commit testado.

Nenhum build, teste, instalação ou APK é declarado como concluído por este commit.

## 5. Governação

A arquitetura global da V1.0 permanece em elaboração/não aprovada. As escolhas registadas aqui são decisões limitadas à fundação da APK 0.1 e não aprovam automaticamente os restantes módulos ou a arquitetura completa.
