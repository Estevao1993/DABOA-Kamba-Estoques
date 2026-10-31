# Arquitetura Técnica — DABOA Kamba Estoques v1.0

**Estado do documento:** Arquitetura-base aprovada em 25/10/2026; arquitetura completa e modelo físico ainda em consolidação  
**Decisão registada:** Android nativo, Kotlin, Jetpack Compose e persistência local offline com SQLite/Room (arquitetura-base aprovada)  
**Âmbito:** consolidar as decisões complementares e o contrato do modelo de dados, sem confundir a aprovação da base com a aprovação do pacote completo  
**Limite:** esta aprovação não autoriza, por si só, implementação adicional, criação do esquema físico definitivo ou desenvolvimento de telas finais.

## 1. Objetivo

Definir a arquitetura técnica do DABOA Kamba Estoques v1.0 antes de iniciar a implementação. A aplicação deverá ser instalável em Android, funcionar offline, guardar os dados localmente e preservar a integridade das movimentações de estoque, dos inventários e dos registos de auditoria.

## 2. Decisões técnicas registadas

### 2.1 Interface e linguagem

Fica registada a escolha de **Kotlin + Jetpack Compose** para a aplicação Android nativa.

Fundamentação:
- Integração direta com o ecossistema Android.
- Adequação a uma aplicação offline-first com armazenamento local.
- Integração com permissões, ciclo de vida e acessibilidade.
- Possibilidade de integrar leitores físicos e, se confirmado no âmbito, leitura por câmara.
- Separação entre interface, casos de uso, regras de domínio e persistência.

Esta decisão substitui a opção de usar HTML/CSS/JavaScript numa WebView como interface principal da versão 1.0. WebView não é considerada inerentemente insegura; neste projeto, não apresenta vantagem suficiente para justificar uma ponte adicional entre JavaScript e código nativo.

### 2.2 Compatibilidade e distribuição — recomendação registada

- **Versão mínima recomendada:** `minSdk = 26` (Android 8.0).
- **Versão-alvo inicial de referência:** `targetSdk = 36` (Android 16), a rever ao configurar o projeto e antes de publicar.
- **Primeiro canal de distribuição previsto:** APK direto.
- **Canal futuro previsto:** Google Play, sujeito aos requisitos vigentes no momento da publicação.

A API 26 procura equilibrar o suporte a aparelhos antigos com a manutenção de uma aplicação baseada em bibliotecas Android modernas. Isto é uma recomendação documental, não prova de compatibilidade real. A seleção final deverá ser confirmada com as dependências efetivas, compilação, testes e dispositivos/emuladores representativos. Não se promete suporte universal a todos os aparelhos Android 8.0.

## 3. Arquitetura proposta por responsabilidades

### 3.1 Apresentação
- Kotlin + Jetpack Compose para ecrãs e componentes visuais.
- ViewModels para coordenar o estado da interface.
- StateFlow para expor estados observáveis.
- Navegação separada das regras de negócio.
- A apresentação não executa SQL nem calcula diretamente o estoque.

### 3.2 Aplicação
- Casos de uso para entrada, saída, transferência, perda, inventário e conferência diária.
- Coordenação de operações e dos fluxos de validação.
- Sem dependência de componentes visuais.

### 3.3 Domínio
- Entidades e regras centrais do estoque.
- Cálculo do estoque esperado a partir de movimentações válidas.
- Regras de transferência, inventário, diferenças, validades e autorizações.
- Regras independentes da interface e da persistência, sempre que tecnicamente viável.

### 3.4 Dados e persistência
- SQLite local como tecnologia de armazenamento e Room como camada de persistência Android, abrangidos pela aprovação da arquitetura-base de 25/10/2026.
- O modelo físico definitivo, as entidades e relações finais, constraints, índices, migrações e contratos transacionais continuam sujeitos a modelagem e revisão próprias.
- Repositórios para separar os casos de uso dos detalhes de armazenamento.
- Operações que exijam atomicidade deverão ocorrer em transações de base de dados.

**Importante:** nenhuma base de dados definitiva, tabela, SQL ou versão de esquema foi aprovada ou criada por este documento. O modelo de dados será definido numa etapa própria.

## 4. Matriz de decisões tecnológicas

| Área | Decisão ou proposta atual | Estado |
|---|---|---|
| Linguagem | Kotlin | **Decidido** |
| Interface Android | Jetpack Compose | **Decidido** |
| Arquitetura por camadas | Apresentação, aplicação, domínio e dados | Proposta arquitetural a consolidar |
| Armazenamento local | SQLite | **Arquitetura-base aprovada em 25/10/2026** para persistência local offline; esquema físico definitivo pendente. |
| Camada de persistência | Room | **Arquitetura-base aprovada em 25/10/2026**; entidades, relações, migrações e contratos finais continuam por modelar e rever. |
| Operações assíncronas | Coroutines | Proposta |
| Estado observável | StateFlow | Proposta |
| Navegação | Navigation Compose | Proposta |
| Versão mínima | minSdk 26 | Recomendação técnica registada; validação pendente |
| Versão-alvo inicial | targetSdk 36 | Referência inicial; confirmar antes de configurar/publicar |
| Leitura por câmara | CameraX ou alternativa compatível | Pendente de confirmação de âmbito |
| Leitores físicos | Integração Android conforme equipamentos e contratos identificados | Pendente de levantamento |
| Utilizadores e permissões | Perfis e operações protegidas | Pendente de definição funcional |
| Backup e restauro | Requisito local/offline, validação de integridade e proibição de restauro parcial | Direção geral aceite; formato, destino, proteção, retenção, permissões e recuperação após falha pendentes. Não implementar até fechar o contrato. |
| Relatórios e gráficos | PDF e gráficos constam dos requisitos funcionais preliminares; CSV não está confirmado | PDF e gráficos previstos, mas não implementados; conteúdo, filtros, permissões e destino pendentes; CSV depende de confirmação |
| Migrações de dados | Estratégia de evolução segura do esquema | Pendente |
| Testes | Unidade, integração, persistência, concorrência e aceitação | Critérios finais pendentes |

A aprovação de Kotlin e Jetpack Compose não aprova automaticamente as restantes propostas.

## 5. Invariantes operacionais a preservar

1. **Offline-first:** as funções essenciais não podem depender de internet, servidor, Firebase ou API remota obrigatória.
2. **Fonte do estoque:** o estoque esperado é calculado a partir de movimentações válidas e registadas, segundo regras a formalizar no modelo de dados.
3. **Transferência atómica:** débito na origem e crédito no destino são confirmados juntos numa única transação; uma falha não pode deixar a transferência parcialmente aplicada.
4. **Inventário:** a diferença entre quantidade física e estoque esperado deve ser apresentada e registada; não pode corrigir o estoque automaticamente.
5. **Conferência diária:** diferenças detetadas passam por revisão e autorização definidas para o produto.
6. **Auditoria:** operações relevantes preservam registo suficiente para identificar ação, responsável, momento e justificação aplicável.
7. **Separação de responsabilidades:** os ecrãs não contornam os casos de uso nem alteram diretamente a base de dados.
8. **Falhas explícitas:** erros de persistência ou validação não podem ser apresentados como operações concluídas.
9. **Leitura de códigos:** uma leitura de código, física ou por câmara, não regista isoladamente uma movimentação sem as validações e confirmações aprovadas.

Os detalhes e exceções serão formalizados nos requisitos, contratos e modelo de dados antes da implementação.

## 6. Segurança, cópias de segurança e relatórios

- Definir autenticação, perfis e permissões antes de implementar fluxos protegidos.
- Definir proteção de dados locais, credenciais e cópias de segurança; armazenamento local, por si só, não elimina riscos.
- A cópia de segurança e a restauração devem validar o ficheiro, tratar erros e prevenir substituição acidental.
- Relatórios PDF e gráficos, constantes dos requisitos funcionais preliminares, devem ser produzidos a partir dos dados persistidos, sempre que possível localmente, e nunca alterar o estoque. Conteúdo, filtros, permissões e destino precisam de definição. A inclusão de CSV continua pendente de confirmação.
- A estratégia de exportação deve esclarecer quais dados são exportados, quem pode fazê-lo e como os ficheiros são protegidos.

## 7. Qualidade e testes previstos

A arquitetura deverá permitir testar regras de domínio e casos de uso sem depender dos ecrãs. Conforme aplicável, os testes deverão abranger:
- validação de entradas e saídas;
- aplicação da política diferenciada de saldo negativo já selecionada documentalmente: saídas/perdas reais podem produzir saldo negativo com alerta e rastreabilidade; transferências normais exigem saldo suficiente;
- atomicidade de transferências, incluindo falhas e concorrência;
- diferenças de inventário sem ajuste automático;
- permissões e auditoria;
- persistência depois de fechar e reabrir a aplicação;
- cópia de segurança e restauro;
- tratamento de erros;
- compatibilidade com versões e equipamentos Android selecionados.

A lista final e os critérios de aceitação serão definidos depois de estabilizados os requisitos e o modelo de dados. A existência de testes planeados não significa que foram executados.

## 8. Recomendações técnicas para revisão — NÃO APROVADAS

Esta secção apresenta opções de trabalho para acelerar a revisão. Não fecha decisões de produto nem autoriza implementação.

### 8.1 Leitores de códigos
- **Recomendação:** tratar primeiro leitores físicos que enviam o código como entrada de teclado (keyboard wedge), desde que o equipamento real seja compatível e o fluxo consiga distinguir a leitura de entrada manual.
- **Recomendação:** manter leitura por câmara como caminho opcional, condicionado à confirmação do proprietário, avaliação de acessibilidade e testes de desempenho.
- **Controlo obrigatório:** qualquer leitura apenas preenche uma captura pendente; nunca confirma nem regista uma movimentação por si só.
- **Pendente:** modelos/equipamentos prioritários, formato dos códigos, comportamento de Enter/CRLF, tratamento de leituras duplicadas e fluxo de confirmação.

### 8.2 Autenticação, papéis e auditoria
- **Recomendação:** definir uma matriz explícita de permissões por operação antes de desenhar tabelas ou ecrãs.
- **Perfis iniciais aceites documentalmente:** Operador, Supervisor/Responsável e Administrador. A aceitação dos nomes não aprova a matriz de permissões nem concede poderes por omissão.
- **Recomendação:** manter registos de auditoria resistentes a alterações silenciosas, incluindo ator, ação, instante, alvo e justificação quando aplicável.
- **Pendente:** criação inicial do administrador, recuperação de acesso, bloqueio de sessão, alteração de permissões e possibilidade de anular/corrigir operações. A autoaprovação do próprio ajuste pelo conferente é apenas uma recomendação condicional: requer decisão explícita, permissão própria e limites definidos; até lá, não se presume autorizada.

### 8.3 Backup e restauro
- **Recomendação:** backup iniciado explicitamente por utilizador autorizado, com validação de integridade e indicação clara da data/versão; restauro deve exigir confirmação antes de substituir dados e falhar sem deixar o conjunto de dados parcialmente restaurado.
- **Recomendação:** não depender de conta na nuvem ou serviço remoto para backup essencial.
- **Pendente:** destino permitido (ficheiro local escolhido pelo utilizador ou outro mecanismo local), proteção/cifragem, política de retenção, tratamento de conflitos e procedimento de recuperação após falha.
- **Gate de implementação:** a Fase 1 pode preparar o contrato, mas não implementar backup/restauro antes de serem aprovados a persistência e o formato, metadados/versionamento, destino, integridade/proteção, permissões, retenção e recuperação após falha. Os testes BACKUP-* permanecem propostas até existir ambiente autorizado e evidência.

### 8.4 Relatórios
- **Recomendação:** priorizar relatórios PDF e gráficos previstos nos requisitos preliminares; definir as visualizações e filtros com foco nas entradas, saídas, transferências, perdas, desperdícios, movimentação e estoque por categoria. CSV só deve ser incluído após confirmação do âmbito e das necessidades de utilização.
- **Controlo obrigatório:** gerar relatórios a partir de dados persistidos, identificar período e filtros usados, respeitar permissões e nunca modificar movimentações ou saldos.
- **Pendente:** campos por relatório, filtros, acesso à exportação, destino dos ficheiros e eventual proteção de dados sensíveis.

### 8.5 Estratégia de testes e aceitação
- **Recomendação:** separar testes unitários do domínio, testes de integração/persistência, testes de transação/concorrência e testes de interface/acessibilidade.
- **Critérios mínimos propostos:** transferências sem estado parcial perante falha; nenhuma alteração de estoque por mera contagem; dados preservados após fechar/reabrir; backup inválido recusado sem destruir dados válidos; falhas visíveis ao utilizador; funções essenciais operacionais sem rede.
- **Pendente:** ferramenta/ambiente de execução, conjunto de dispositivos/emuladores, valores-limite, evidências a guardar e quem aprova cada resultado.

## 9. Pendências para concluir a arquitetura

A política diferenciada de saldo negativo foi selecionada documentalmente e está descrita em [política de estoque negativo e reversões](politicas-estoque-negativo-e-reversoes.md). A regra base e a direção geral de ajustes, cancelamentos e reversões estão registadas como aceites; continuam pendentes as permissões, os movimentos dependentes, o procedimento completo e os critérios AJR/CAN/REV, que não foram testados.
1. Consolidar autenticação, perfis e permissões com os requisitos funcionais.
2. Definir o âmbito de leitores físicos e leitura por câmara.
3. Definir política de cópia de segurança e restauro.
4. Definir proteção e permissões de exportação de relatórios.
5. Definir estratégia de migrações futuras.
6. Fixar estratégia de testes e critérios de aceitação.
7. Rever coerência com os documentos de requisitos, módulos e roadmap.
8. Registar explicitamente quais propostas ficam decididas e quais permanecem abertas.
9. Confirmar com o proprietário se preços integram o cadastro de produtos e se CSV é necessário na V1.0.
10. Alinhar a política diferenciada de saldo negativo já selecionada com permissões, ajustes/reversões e critérios de aceitação; os critérios NEG-* permanecem não executados.
11. Fechar a política de cancelamento/reversão, incluindo movimentos dependentes, transferências e efeitos em inventários e relatórios.

Estas pendências não devem ser fechadas por suposição. Quando dependerem de uma decisão de produto, será apresentada uma recomendação fundamentada ao proprietário.

## 10. Critérios de conclusão da etapa de arquitetura

A etapa de arquitetura só poderá ser considerada concluída quando:
- as decisões tecnológicas aprovadas estiverem distinguidas das propostas e das pendências;
- as invariantes de integridade do estoque estiverem preservadas e encaminhadas para contratos/modelo de dados;
- segurança, autenticação, backup, relatórios, leitores e testes tiverem decisões suficientes ou pendências explicitamente aceites;
- os documentos relacionados não apresentarem contradições relevantes;
- o proprietário tiver oportunidade de rever e aprovar o resultado da etapa.

A revisão documental, por si só, não demonstra que a aplicação compila, funciona ou foi homologada em aparelhos reais.

## 11. Limites de autorização

A autorização atual cobre a elaboração e consolidação documental da arquitetura técnica. **Não autoriza**:
- implementação de código;
- criação da base de dados definitiva, tabelas SQL ou esquema final;
- desenvolvimento das telas finais;
- declaração de funcionalidades como implementadas, testadas ou homologadas sem evidências.

## 12. Transição prevista

**Etapa atual:** consolidação da arquitetura técnica.  
**Próxima etapa, apenas após revisão e aprovação da arquitetura:** elaboração do modelo de dados.  
**Depois:** definição da estrutura de pastas e preparação técnica da implementação.  
**Implementação:** exige autorização própria e cumprimento das etapas documentais anteriores.

## Integração transversal — unidade de medida e precisão
A arquitetura deverá garantir que a unidade-base do produto seja respeitada nos fluxos de entrada, saída, transferência, perda, inventário e relatórios. A proposta funcional é: quantidades inteiras para itens contáveis; até três casas decimais para unidades mensuráveis; rejeição de precisão excedente sem arredondamento silencioso; conversões explícitas e validadas por produto; alteração da unidade-base após movimentos somente por fluxo controlado. A aritmética de quantidades deve preservar exatidão decimal. O tipo físico, esquema, tecnologia de persistência e implementação não são decididos por esta secção. A política permanece sujeita à aprovação consolidada da arquitetura. Ver [política de unidades e precisão](politica-unidades-e-precisao.md).

## Integração arquitetural — conferência diária
A camada de aplicação/domínio deverá tratar o corte temporal e a conferência como processo rastreável. Movimentos posteriores ao corte não podem alterar retroativamente o esperado; ajustes devem ser validados contra a sequência posterior e aplicar delta ao saldo corrente, sem sobrescrever o saldo com uma contagem antiga. Se a sequência de movimentos ou o tempo não for confiável, a operação deve parar e ser encaminhada para revisão. Estados, permissões e modelo persistido permanecem por aprovar. Ver [política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md).

## Requisito transversal — perfis e permissões
A arquitetura deve verificar autorização no ponto de confirmação da operação protegida, não apenas ocultar controlos na interface. A administração de utilizadores não concede automaticamente permissão para ajustes, reversões ou restauro. A matriz de perfis é proposta e aguarda decisão do proprietário; mecanismo de autenticação, recuperação de acesso e armazenamento de credenciais permanecem por definir. Ver [matriz proposta de perfis e permissões](matriz-proposta-perfis-permissoes.md).

## 13. Matriz consolidada de estado — revisão documental de 13 de outubro de 2026

Esta matriz distingue escolhas registadas, recomendações de arquitetura e decisões funcionais ainda por aprovar. A inclusão nesta matriz não equivale a autorização de código, base física, testes ou homologação.

| Área | Direção atual | Estado e gate |
|---|---|---|
| Plataforma | Android nativo, Kotlin e Jetpack Compose | Kotlin/Compose registados como decididos; não prova de aplicação funcional. |
| Operação | Offline-first e dados persistentes localmente | Requisito central; base SQLite/Room aprovada, modelo físico e contratos de persistência pendentes. |
| Persistência | SQLite local + Room | Arquitetura-base aprovada em 25/10/2026; modelo físico, migrações, transações e estratégia detalhada continuam pendentes. |
| Arquitetura interna | Apresentação, aplicação, domínio e dados; UI sem cálculo de saldo/SQL | Proposta a consolidar antes do modelo documental. |
| Movimentações | Histórico rastreável; transferência atómica; contagem não ajusta stock | Invariantes funcionais documentadas; implementação/testes pendentes. |
| Saldo negativo | Saídas/perdas reais podem produzir saldo negativo com alerta e rastreabilidade; transferência normal exige saldo suficiente | Regra base e direção geral do alerta aceites documentalmente; permissões, encerramento da investigação e critérios NEG-* pendentes. |
| Conferência | Corte explícito, esperado histórico preservado, movimentos posteriores revalidados, ajuste por delta ao saldo corrente | Direção geral aceite documentalmente; permissões, relógio offline, reabertura detalhada e testes pendentes. |
| Estados de conferência | Rascunho, Em contagem, Submetida, Em revisão, Encerrada, Reaberta, Cancelada; encerramento com pendências como modalidade distinta | Direção geral e possibilidade de encerrar com pendências aceites documentalmente; transições, permissões e salvaguardas detalhadas pendentes. Conforme/Falta/Sobra são resultados, não estados do ciclo de vida. |
| Ajuste pelo conferente | Autoaprovação apenas condicional, com permissão explícita e limites aprovados; segunda aprovação proporcional ao risco | Não ativa por omissão; critérios objetivos, limites e matriz por ação pendentes. |
| Unidades/precisão | Unidade-base explícita; inteiros para contáveis; até 3 casas decimais para mensuráveis; sem arredondamento silencioso | Direção aceite documentalmente; exceções reais que exijam maior precisão devem ser analisadas antes da modelagem. |
| Lotes/validades | Rastreio configurável por produto; FEFO como sugestão; bloqueio padrão de saída normal de lote vencido; alerta configurável | Direção geral aceite documentalmente; produtos que exigem lote, prazos e exceções autorizadas pendentes. |
| Utilizadores/permissões | Menor privilégio; administração não concede automaticamente permissão crítica | Nomes dos perfis iniciais aceites documentalmente; matriz por ação, recuperação de acesso e limites de autoaprovação pendentes. |
| Relatórios e gráficos | PDF e gráficos no âmbito funcional preliminar; CSV não confirmado | Conteúdo, visualizações, filtros, permissões e destino pendentes; PDF/gráficos ainda não implementados. |
| Backup/restauro | Requisito local/offline, validação de integridade e prevenção de restauro parcial | Direção geral aceite documentalmente; formato, destino, proteção, retenção, permissões e recuperação pendentes. |
| Dispositivos de leitura | Leitor físico como caminho inicial; câmara opcional/futura | Direção geral aceite; equipamentos prioritários e âmbito detalhado pendentes. |
| Compatibilidade/distribuição | minSdk 26 recomendado; targetSdk 36 como referência; APK direto previsto | Recomendações a validar em build/dispositivos; não aprovação final de publicação. |
| Testes | Unidade, integração, persistência, concorrência, UI/acessibilidade e aceitação | Critérios propostos; nenhum teste executado nesta revisão documental. |

### Gate seguinte

A aprovação da arquitetura-base em 25/10/2026 não encerra a arquitetura completa. Antes de aprovar o pacote arquitetural e avançar para a modelagem física detalhada, devem ser fechadas ou explicitamente mantidas como condicionantes as decisões ainda pendentes: políticas funcionais; granularidade de lotes; permissões e autoaprovação; cancelamentos/reversões; backup/restauro; relatórios; leitura de códigos; compatibilidade e plano de testes. SQLite/Room já integra a base tecnológica aprovada; isso não aprova o esquema físico nem autoriza implementação.

Nenhuma base física, código de aplicação ou APK é autorizado por esta secção. A revisão efetuada é documental e estática; não demonstra compilação, execução ou homologação.


## 14. Aditamento de reconciliação — aceitação das recomendações gerais (13 de outubro de 2026)

O proprietário aceitou as recomendações gerais registadas na secção M de `docs/decisoes-pendentes.md`. Para leitura desta arquitetura, essas direções deixam de ser apenas sugestões sem resposta, mas **não equivalem à aprovação do pacote arquitetural completo**.

### Direções funcionais aceites documentalmente
- Unidade-base explícita; inteiros para artigos contáveis; até três casas decimais para unidades mensuráveis; sem arredondamento silencioso; conversões configuradas por produto.
- Rastreio de lote configurável por produto; FEFO como sugestão e sem seleção silenciosa; bloqueio padrão de saída/venda normal de lote vencido; alerta com antecedência configurável.
- Menor privilégio; poderes críticos explícitos; sem autoaprovação presumida.
- Cancelamento antes da confirmação e evento compensatório auditável depois da persistência; reversão parcial não permitida por omissão; transferências e reversões atómicas.
- Conferência com corte explícito e ajuste separado por delta revalidado sobre o saldo corrente; incerteza temporal encaminhada para revisão.
- Política diferenciada de saldo negativo e alerta persistente conforme os documentos de política.
- Leitor físico como caminho inicial, câmara opcional/futura; PDF e gráficos básicos no âmbito preliminar; CSV e preços/moeda adiados.
- Backup/restauro local e offline como requisito, com contrato detalhado por fechar antes da implementação.

### Pendências que bloqueiam a aprovação final
A matriz concreta de permissões; autoaprovação e segunda aprovação; fecho/reabertura e encerramento com divergências; produtos que exigem lote obrigatório, prazos e exceções para vencidos; movimentos dependentes e fecho da investigação; granularidade por setor/produto/lote; filtros/permissões/destino dos relatórios; formato, proteção, destino e retenção do backup; eventuais necessidades reais de precisão superior; e validação da arquitetura técnica proposta.

A base SQLite/Room está abrangida pela aprovação da arquitetura-base de 25/10/2026. Camadas internas detalhadas, Coroutines/StateFlow, Navigation Compose, parâmetros de SDK e distribuição continuam sujeitos à revisão e aprovação específicas indicadas neste documento. Esta reconciliação não cria modelo de dados, base física, código, testes ou APK e não declara qualquer funcionalidade implementada ou homologada.


## 15. Reconciliação de estado — 19 de outubro de 2026

**Nota de leitura histórica:** esta secção regista o estado documental em 19/10/2026. A aprovação posterior da arquitetura-base em 25/10/2026, descrita na secção 16, atualiza o âmbito da decisão sobre SQLite/Room; os restantes limites e pendências desta secção mantêm-se quando não forem explicitamente atualizados.

Esta atualização clarifica o estado documental após a existência da APK experimental 0.1 e a integração da reconciliação documental. Não aprova a arquitetura global nem altera a autorização de implementação.

- **Decidido:** Android nativo, Kotlin e Jetpack Compose.
- **Aprovado apenas para a fundação experimental APK 0.1:** SQLite com Room e o fluxo local de configuração inicial/login, conforme o registo específico de aprovações da APK 0.1. Isto não estende automaticamente a decisão a toda a V1.0.
- **Aceite como direção funcional/documental:** política diferenciada de saldo negativo; unidades e precisão propostas; rastreio configurável de lotes, FEFO como sugestão e bloqueio padrão de saída normal de lote vencido; separação de funções críticas; correção após persistência por evento compensatório; conferência por corte temporal e regularização por delta validado; backup/restauro local sem restauro parcial; PDF e gráficos básicos como âmbito preliminar; leitor físico como prioridade e câmara opcional.
- **Ainda por aprovar ou concluir:** camadas internas, bibliotecas complementares, navegação, modelo físico e migrações, compatibilidade final e estratégia de testes. A tecnologia-base SQLite/Room foi aprovada em 25/10/2026; essa decisão não aprova automaticamente os detalhes acima.
- **Pendências por capacidade:** matriz detalhada de permissões; casos de autoaprovação e segunda aprovação; exceções de lote/validade; tratamento de movimentos dependentes; relógio offline; contrato completo de backup/restauro; filtros, permissões e destino dos relatórios; critérios de aceitação.
- **Gate:** antes do modelo de dados operacional, o proprietário deve rever o pacote arquitetural e aprovar explicitamente a arquitetura e os fluxos funcionais aplicáveis. As capacidades com decisões pendentes devem permanecer fora da modelagem detalhada e da implementação até serem decididas.

A existência de código, entidades Room ou uma APK experimental não equivale a aprovação arquitetural global, teste de aceitação ou homologação. Esta reconciliação é documental e não autoriza código, esquema físico, testes ou alterações da APK.


## 16. Reconciliação posterior — aprovação da arquitetura-base (2026-10-26)

O proprietário aprovou a **arquitetura-base** em 2026-10-25. As secções históricas anteriores que indicam que toda a arquitetura continua “EM ELABORAÇÃO” refletem o estado documental anterior e devem ser lidas com esta atualização. A base tecnológica adotada é Android nativo, Kotlin, Jetpack Compose e persistência local offline com SQLite/Room, sem credenciais administrativas embutidas.

O âmbito desta aprovação é a base arquitetural, não um esquema físico completo nem uma autorização geral para implementar todas as capacidades. O modelo físico Room/SQLite — entidades e relações finais, tipos, constraints, índices, migrações, transações e eventual projeção de saldos — ainda deve ser modelado e revisto antes da implementação. Capacidades dependentes de decisões em aberto continuam condicionadas pelos documentos de política. A PR documental A–D consolida os contratos operacionais sem declarar código, build, testes ou homologação novos.

## Reconciliação do estado real da arquitetura e da implementação — 2026-10-31

Esta secção prevalece sobre formulações históricas anteriores que descrevam SQLite/Room apenas como recomendação ou afirmem genericamente que não existe implementação de persistência. O histórico é preservado; o estado atual é:

- **Arquitetura-base aprovada em 2026-10-25:** Android nativo, Kotlin, Jetpack Compose e persistência local offline com SQLite/Room.
- **Implementação parcial identificada na branch feat/fase-02-categorias:** AppDatabase Room/SQLite versão 4; entidades de autenticação, categorias, setores e produtos; migrações 1→2, 2→3 e 3→4; base local daboa_kamba_estoques.db.
- **Evidência de execução:** CI #108 validou o commit 3172afa01dbd5a7d885862c7eea454b3a57897ed. A comparação com o HEAD atual da branch (6b3e09e93baae00dad7c509f338121ff754ac1dc) indicou três commits apenas documentais à frente e nenhum atrás; a diferença não alterou código Android. Isto não transforma o HEAD atual num commit diretamente executado pelo CI.
- **Limite de âmbito:** não se demonstram movimentos de estoque, saldos, lotes, validade, transferências, inventário, conferência diária, relatórios ou backup/restauro completos.
- **Modelo físico global V1.0:** continua por consolidar e aprovar. A implementação parcial não aprova o esquema global nem as entidades futuras.
- **Estado global:** arquitetura-base aprovada; arquitetura detalhada e contratos das capacidades ainda em consolidação. Implementação parcial não equivale a homologação funcional.

As secções históricas devem ser interpretadas à luz desta reconciliação e da decisão de 25/10/2026. Esta atualização é documental; não altera código, esquema Room, testes ou workflows.
