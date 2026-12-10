# Reconciliação do estado da APK 0.1

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Projeto:** DABOA Kamba Estoques v1.0  
**Data:** 2026-10-19  
**Branch desta reconciliação:** `docs/reconciliacao-estado-apk-2026-10-19`  
**Tipo de alteração:** documentação apenas; nenhum código de aplicação foi alterado.

## 1. Problema encontrado

A documentação da branch `main` descrevia o repositório como se não contivesse código de aplicação nem APK. Isso era verdadeiro para o âmbito documental daquela branch, mas era demasiado amplo quando lido como estado de todo o repositório: existe uma branch separada de implementação da APK 0.1.

Além disso, o registo de aprovações na branch de autenticação ainda dizia que a lógica de autenticação não estava implementada, embora os ficheiros consultados contenham a implementação de criação do administrador, login, sessão, logout, proteção contra tentativas e auditoria.

## 2. Evidência consultada

- Repositório privado: `Estevao1993/DABOA-Kamba-Estoques`.
- Branch de implementação: `feat/apk-01-auth-implementation`.
- Ficheiro `AuthPreparationScreen.kt`: apresenta os fluxos de configuração inicial, login e ecrã autenticado.
- Ficheiro `AuthRepositoryImpl.kt`: implementa operações de autenticação local.
- Ficheiro `app/build.gradle.kts`: configura o módulo Android, Compose, Room, SDK 36 e JVM 17.
- Ficheiro `.github/workflows/android-foundation-build.yml` na branch de implementação: define execução de testes unitários, compilação de fontes de testes Android e compilação debug; publicação experimental é limitada a execução manual na branch de implementação.
- A documentação histórica desta conversa regista uma release experimental debug v0.1.0 e workflow bem-sucedido. A aceitação de uma release não equivale a homologação da V1.0 completa.

## 3. Estado reconciliado por âmbito

| Área | Estado |
|---|---|
| Linha documental da branch `main` | Mantida como linha de consolidação documental |
| Fundação Android da APK 0.1 | Presente na branch de implementação |
| Autenticação local | Código presente; a validação deve ser ligada ao workflow/commit exatos |
| Release de debug experimental | Registada no histórico; não é produção |
| Categorias, setores e produtos | Não integrados na área protegida mínima consultada |
| Movimentações, validades, inventário e conferência diária | Planeados; não devem ser marcados como implementados sem evidência |
| Arquitetura global da V1.0 | Continua em consolidação; não aprovada por inferência |
| Backup/restauro completo | Não declarado implementado ou homologado |

## 4. Próximo passo proposto

Após revisão desta reconciliação, o próximo módulo operacional é o cadastro mestre, pela ordem:
1. categorias;
2. setores;
3. produtos.

Antes de escrever código operacional, rever os documentos de arquitetura, fluxos, unidades/precisão e modelo de dados para garantir que o cadastro não introduz decisões físicas de Room/SQLite ainda não aprovadas. Nenhuma tabela ou funcionalidade operacional foi criada nesta alteração documental.

## 5. Limites

Esta reconciliação não modifica o código Kotlin, o esquema Room, a base de dados, os workflows, a release ou a branch `main`. Também não afirma que testes foram executados nesta ação. O seu propósito é separar claramente o que existe no ramo experimental, o que permanece planeado e o que ainda exige validação.
