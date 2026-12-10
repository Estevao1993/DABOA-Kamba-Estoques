# APK 0.1 — Plano técnico da fundação e autenticação local

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Projeto:** DABOA Kamba Estoques v1.0  
**Estado:** proposta técnica para revisão do proprietário; não é prova de implementação.  
**Branch:** `feat/apk-01-fundacao-autenticacao-plano`  
**Base documental:** `docs/consolidacao-regras-criticas-2026-10-14`

## 1. Objetivo e limite

Preparar a primeira capacidade executável: fundação Android nativa e autenticação local, inteiramente funcional sem internet. Esta etapa prepara os contratos mínimos necessários à implementação. Não autoriza por si só código, base física, testes executados, APK ou homologação; essas ações dependem da aprovação do presente plano e de autorização explícita de implementação.

Ficam fora do âmbito: produtos, categorias, unidades, setores, saldos, movimentos, transferências, inventário, lotes/validades, conferência diária, relatórios e backup/restauro completo.

## 2. Decisões técnicas propostas para esta capacidade

- Kotlin e Jetpack Compose: decisões já registadas.
- Persistência local: SQLite com Room.
- Organização por responsabilidades: apresentação, aplicação, domínio e dados.
- Coroutines para operações assíncronas; StateFlow para estado observável.
- Navigation Compose para navegação.
- Testes automatizados para regras de autenticação e persistência.
- Dependências fixadas em versões compatíveis e verificadas no momento da configuração; não assumir versões sem validar build e compatibilidade.

Esta seleção de SQLite/Room e bibliotecas é limitada à APK 0.1 e deve ser registada como decisão técnica explícita antes da implementação. Não equivale à aprovação integral da arquitetura V1.0.

## 3. Fluxo mínimo

1. Na primeira execução, apresentar configuração inicial controlada do administrador.
2. Impedir a criação repetida do administrador inicial após existir uma conta.
3. Guardar credenciais com derivação de palavra-passe adequada, salt individual e parâmetros de custo versionados; nunca guardar palavra-passe em texto simples.
4. Permitir autenticação local com mensagens genéricas para credenciais inválidas.
5. Permitir terminar a sessão.
6. Proteger a navegação autenticada contra acesso direto sem sessão válida.
7. Registar eventos de autenticação relevantes sem guardar palavra-passe, hash, salt ou outros segredos nos registos.
8. Não exigir rede, conta externa, Firebase, servidor ou serviço remoto.

### Primeiro administrador e recuperação

O método de inicialização e recuperação é um ponto de segurança que não deve ser inventado durante a implementação. Proposta para a primeira APK de teste: configuração inicial disponível apenas quando ainda não existe utilizador; não incluir conta/senha padrão embutida. O procedimento de recuperação de acesso pós-configuração fica fora da APK 0.1 até ser decidido; a interface deve declarar que a recuperação ainda não está disponível, em vez de simular uma recuperação insegura. Confirmar esta política antes do código.

## 4. Modelo mínimo de dados proposto (documental)

### Utilizador
- identificador local estável;
- nome de apresentação;
- identificador de login normalizado e único;
- material derivado da palavra-passe (nunca palavra-passe em texto simples);
- salt individual;
- identificador/versão do algoritmo e parâmetros de derivação;
- estado ativo/inativo;
- indicação de administrador inicial, se necessária para impedir repetição do bootstrap;
- instante de criação e última alteração.

### Evento de auditoria de autenticação
- identificador local;
- tipo de evento (configuração inicial, sucesso, falha, logout ou alteração de credencial autorizada);
- referência ao utilizador quando conhecido;
- instante local e informação temporal suficiente para interpretar a ordem, sem fingir precisão de relógio não disponível;
- resultado e código de motivo não sensível.

Não registar palavras-passe, hashes, salts, tokens ou dados secretos. Evitar armazenar o texto livre de credenciais tentadas. Definir política de retenção e limite contra tentativas repetidas antes de ampliar a autenticação para produção.

Este é um modelo conceptual para aprovação, não um esquema Room/SQL aprovado. A política de bloqueio/limitação de tentativas e recuperação de credenciais precisa de decisão antes de se declarar a autenticação pronta para uso real.

## 5. Estrutura de pastas proposta

A estrutura final deve respeitar o projeto Gradle já existente, caso exista; não criar um segundo projeto Android nem duplicar módulos sem inspeção do repositório.

Estrutura lógica sugerida:
- `app/`: configuração e ponto de entrada Android;
- `presentation/`: ecrãs Compose, navegação e ViewModels;
- `domain/`: modelos e regras puras de autenticação;
- `data/`: entidades Room, DAO, base local e repositórios;
- `application/` ou `usecase/`: configuração inicial, autenticar e terminar sessão;
- testes unitários e de integração junto das fontes correspondentes.

Os nomes físicos de módulos/pacotes serão adaptados à estrutura Gradle real antes de qualquer alteração de código.

## 6. Critérios de aceitação verificáveis

- Compilação de debug concluída sem erros.
- Instalação e arranque em emulador/dispositivo Android compatível.
- Configuração inicial permitida apenas quando não há utilizadores.
- Não existe credencial padrão embutida.
- Login correto permite acesso; credenciais inválidas recusam acesso.
- Encerrar sessão bloqueia o conteúdo protegido.
- Utilizador e credenciais derivadas persistem após reiniciar a aplicação.
- Fluxo essencial funciona em modo avião.
- A base não guarda palavra-passe em texto simples.
- Eventos de auditoria não expõem segredos.
- Testes automatizados cobrem bootstrap repetido, login válido/inválido, persistência e logout.
- Falhas de persistência não produzem sessão autenticada.
- O relatório final identifica commit, ambiente, comandos, testes realmente executados e caminho/identificador da APK, se produzida.

## 7. Riscos e limites

- Recuperação de acesso não definida: não inventar fluxo nem criar bypass.
- Bloqueio/limitação de tentativas ainda requer decisão; não afirmar resistência a ataques sem teste.
- Auditoria local num dispositivo não é inviolável contra alguém com controlo físico/root; não prometer garantias impossíveis.
- Backup/restauro completo não faz parte desta entrega; considerar compatibilidade futura e não criar exportação improvisada.
- Não implementar permissões de estoque nesta etapa.
- Não declarar APK funcional, testes executados ou homologação sem evidência observável.

## 8. Sequência de controlo

1. Proprietário revê este plano e confirma os pontos assinalados.
2. Coordenador fecha o modelo conceptual, contratos e estrutura adaptada ao repositório.
3. Proprietário autoriza explicitamente implementação da capacidade 01.
4. Copilot implementa apenas o âmbito autorizado numa branch de implementação.
5. Coordenador revê diffs e evidências; testes são reportados como executados apenas quando houver resultados verificáveis.
6. Proprietário decide aceitação antes da capacidade seguinte.

## 9. Aprovações necessárias antes do código

- [ ] Confirmar SQLite + Room para a capacidade APK 0.1.
- [ ] Confirmar que a configuração inicial só aparece quando não existem utilizadores e que não haverá credencial padrão embutida.
- [ ] Aceitar que recuperação de acesso fica fora desta primeira capacidade até decisão própria.
- [ ] Definir ou aceitar uma proteção mínima contra tentativas repetidas antes de uso real.
- [ ] Aprovar o modelo conceptual e a estrutura física após inspeção do Gradle existente.
- [ ] Autorizar explicitamente o início do código.

**Estado atual:** plano documental preparado; nenhuma implementação, compilação, execução de testes ou APK é declarada.
