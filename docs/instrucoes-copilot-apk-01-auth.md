# Instruções de implementação para GitHub Copilot — APK 0.1 Autenticação Local

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Projeto:** DABOA Kamba Estoques v1.0  
**Branch de implementação:** `feat/apk-01-auth-implementation`  
**Branch-base:** `feat/apk-01-fundacao-autenticacao-plano`  
**Autorização:** o proprietário autorizou explicitamente a implementação da autenticação local da APK 0.1 nesta conversa.  
**Escopo:** apenas fundação de autenticação local offline. Não implementar módulos de stock.

## 1. Objetivo

Transformar a prévia existente de configuração do primeiro administrador e login numa capacidade funcional, persistente, testável e utilizável sem internet. Antes de editar, inspeciona a branch, os ficheiros existentes, o catálogo de versões e o workflow CI. Preserva a estrutura Android/Compose/Room que já existe; não criar um segundo projeto nem substituir a aplicação por outra arquitetura.

## 2. Regras de negócio aprovadas para esta capacidade

1. O primeiro administrador só pode ser criado quando não existir nenhum utilizador.
2. Não pode existir conta nem palavra-passe predefinida embutida.
3. A recuperação de acesso fica fora da APK 0.1; não criar bypass, botão falso ou recuperação improvisada.
4. Limitação persistente de tentativas: após 5 falhas dentro de uma janela de 10 minutos, suspender novas tentativas durante 15 minutos.
5. A resposta visível para credenciais inválidas deve ser genérica e não revelar se o login existe, se a conta está inativa ou qual foi a causa interna.
6. A sessão desta APK é mantida apenas em memória. Ao encerrar/reiniciar a aplicação, exigir novo login.
7. Se a validação, a transação ou a persistência necessária falhar, não conceder nem manter sessão autenticada.
8. O essencial da capacidade tem de funcionar sem rede.
9. Não registar palavra-passe, hash, salt, tokens ou credenciais tentadas nos eventos de auditoria nem em logs.
10. Nenhuma contagem/conferência/funcionalidade de stock faz parte desta tarefa.

## 3. Inspeção e desenho mínimo antes de codificar

- Confirmar os ficheiros existentes e os contratos das entidades/DAOs Room.
- Consultar `gradle/libs.versions.toml` e usar versões compatíveis já declaradas sempre que possível. Não adicionar bibliotecas de segurança externas sem necessidade demonstrada.
- Usar os mecanismos JCA disponíveis no Android para derivação de palavras-passe, com algoritmo/versionamento e salt aleatório individual por utilizador. Preferir `PBKDF2WithHmacSHA256` se a compatibilidade real do minSdk/API estiver confirmada.
- Definir os parâmetros de derivação através de medição documentada no ambiente Android disponível. Não escolher um custo arbitrário sem medição; armazenar algoritmo e parâmetros na entidade já preparada, para permitir migração futura.
- Executar derivação/verificação fora da thread principal.
- Normalizar o login de forma determinística e consistente (por exemplo, remoção de espaços externos e minúsculas com `Locale.ROOT`) tanto no registo como no login.
- Confirmar limites de comprimento e rejeitar entradas inválidas sem truncamento silencioso.
- Não expor stack traces ou erros internos na interface.

## 4. Implementação exigida

### A. Domínio/aplicação e persistência

Criar apenas os componentes necessários e manter separação simples de responsabilidades, usando os pacotes existentes ou subpacotes coerentes:

- derivação e verificação de palavra-passe, com salt aleatório e comparação segura dos bytes derivados;
- repositório/casos de uso para verificar estado inicial, criar administrador, autenticar e terminar sessão;
- estado de autenticação observável pela interface (por exemplo, ViewModel + StateFlow, compatível com dependências existentes);
- sessão em memória, sem persistir a palavra-passe ou tornar a sessão automaticamente válida após reinício;
- registo de eventos relevantes de configuração inicial, login bem-sucedido/falhado e logout, com códigos não sensíveis;
- estado persistente da limitação de tentativas usando a entidade `AuthSecurityStateEntity` existente;
- operação transacional para verificar que não há utilizadores e inserir o administrador inicial. Duas operações concorrentes não podem criar duas contas iniciais;
- operações de segurança que precisem de consistência (contador/bloqueio e evento de auditoria) devem ser atómicas sempre que tecnicamente possível;
- falha de gravação do estado de segurança deve falhar de forma segura: não conceder sessão nem fingir que a tentativa foi registada.

### B. Política de tentativas e relógio

- Persistir a janela, contador, instante de bloqueio e último instante observado.
- Bloquear após a quinta falha ocorrida dentro da janela de 10 minutos e manter o bloqueio por 15 minutos.
- Reabrir a aplicação não pode limpar o bloqueio.
- Uma tentativa durante o bloqueio é recusada sem revelar existência de conta.
- Uma autenticação válida, quando não há bloqueio ativo, pode limpar o contador de falhas conforme a política aprovada.
- Tratar regressão grosseira do relógio do dispositivo de forma conservadora; não permitir que mudar a hora para trás elimine facilmente um bloqueio. Documentar a limitação inevitável de uma aplicação offline sujeita a controlo do dispositivo.
- Usar relógio injetável/abstraído nos testes para evitar esperas reais.

### C. Interface e navegação

- Ao iniciar, consultar a base local: se não houver utilizadores, mostrar configuração inicial; caso contrário, mostrar login.
- Ativar os botões apenas quando os campos forem válidos e não houver operação em curso.
- Apresentar estados de carregamento, sucesso e erro compreensíveis em português.
- Após criar o primeiro administrador, não permitir repetir o fluxo inicial; encaminhar para login.
- Após login válido, mostrar apenas uma página inicial protegida mínima para demonstrar que existe sessão, com ação de terminar sessão. Não criar dashboard de stock nem antecipar módulos futuros.
- Ao terminar sessão, limpar a sessão em memória e regressar ao login.
- Garantir que nenhuma rota/conteúdo protegido é acessível sem sessão válida.
- Não guardar palavras-passe em `rememberSaveable`, SavedStateHandle, logs ou armazenamento persistente. Usar estado efémero para os campos de senha e limpá-los depois da submissão e ao mudar de ecrã/modo.
- Remover da interface a mensagem de “prévia técnica” apenas quando os fluxos funcionais estiverem ligados; não apresentar como funcional qualquer ação ainda não implementada.

## 5. Testes obrigatórios

Adicionar testes apropriados ao projeto, sem declarar teste executado se não tiver sido corrido. Cobrir, pelo menos:

1. Criação do primeiro administrador numa base vazia.
2. Recusa de segundo bootstrap quando já existe utilizador.
3. Concorrência de bootstrap: no máximo um administrador inicial.
4. Login correto.
5. Palavra-passe incorreta e login inexistente com resposta externa equivalente.
6. Conta inativa não autentica.
7. Hash/salt individuais; palavra-passe em texto simples nunca persistida.
8. Bloqueio após 5 falhas dentro de 10 minutos.
9. Expiração do bloqueio depois de 15 minutos.
10. Bloqueio e contador persistem após reconstrução/reabertura do componente.
11. Regressão do relógio é tratada de forma conservadora.
12. Logout elimina a sessão e impede acesso protegido.
13. Falha de persistência não cria sessão.
14. Eventos de auditoria não contêm segredos.
15. Estados de primeiro arranque/login e botões principais são testados quando viável.
16. A capacidade funciona sem permissões de rede e sem dependência de serviços remotos.

Preferir testes determinísticos com relógio injetável e armazenamento de teste. Se for necessária dependência de teste Room adicional, justificar e fixar versão coerente com o Room existente.

## 6. Limites de alteração

- Não alterar requisitos ou decisões de negócio já aprovadas.
- Não implementar produtos, categorias, unidades, setores, movimentos, saldos, transferências, inventário, lotes, validades, conferência diária, relatórios, backup ou restauro.
- Não introduzir Firebase, servidor, nuvem, analytics ou dependência obrigatória de internet.
- Não adicionar credenciais de demonstração nem dados sensíveis.
- Não fazer alterações cosméticas amplas ou refatoração fora do necessário.
- Não alterar branch-base nem fazer merge.
- Não afirmar que a APK foi instalada/homologada sem evidência.

## 7. Verificação e entrega

Executar, conforme o ambiente disponível:

- testes unitários;
- testes de integração/persistência disponíveis;
- `gradle --no-daemon :app:testDebugUnitTest`;
- `gradle --no-daemon :app:assembleDebug`;
- testes instrumentados apenas se houver dispositivo/emulador disponível.

Se um comando não puder ser executado, indicar exatamente qual e porquê. Corrigir falhas causadas pelas alterações antes de concluir.

No fim, apresentar:
1. resumo funcional;
2. lista de ficheiros alterados e motivo;
3. decisões técnicas/parâmetros de derivação e medição usada;
4. comandos executados e resultados reais;
5. testes passados/falhados/não executados;
6. limitações ou riscos remanescentes;
7. caminho do APK apenas se o ficheiro tiver sido realmente gerado;
8. commit SHA e estado do branch.

Não fazer merge nem declarar homologação. Entregar a branch para revisão do coordenador e decisão final do proprietário.
