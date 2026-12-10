# Arquitetura Técnica — DABOA Kamba Estoques v1.0

**Estado do documento:** arquitetura-base aprovada em 2026-10-25; decisões operacionais e técnicas de domínio consolidadas na matriz v1.0 em 2026-12-10  
**Decisão registada:** aplicação Android nativa com Kotlin + Jetpack Compose  
**Âmbito:** registar a arquitetura-base aprovada e remeter as regras operacionais vigentes para a matriz v1.0  
**Limite:** a aprovação documental não equivale a implementação, testes executados, homologação ou distribuição. Para decisões operacionais, prevalece `docs/decisoes-operacionais-tecnicas-v1.0.md`.

> **Nota de precedência (10-12-2026):** este documento contém propostas e registos históricos. A matriz `decisoes-operacionais-tecnicas-v1.0.md` é a referência normativa para as decisões operacionais/técnicas já aprovadas. A navegação Navigation Compose não foi adotada na fundação atual e a dependência foi removida por ausência de uso comprovado; não a reintroduzir sem necessidade técnica demonstrada. O modelo físico Room v5.0 continua por especificar.\n\n## 1. Objetivo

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
- SQLite local como tecnologia de armazenamento proposta.
- Room como camada de persistência Android proposta.
- Repositórios para separar os casos de uso dos detalhes de armazenamento.
- Operações que exijam atomicidade deverão ocorrer em transações de base de dados.

**Âmbito desta secção:** a matriz abaixo regista a proposta arquitetural global e o seu estado de aprovação; não pretende descrever integralmente a implementação atual da APK 0.1. Na branch `feat/fase-02-categorias`, a evidência documental de reconciliação identifica Room/SQLite v2, migração 1→2 e gestão de categorias implementados. Isso não equivale a aprovação da arquitetura global nem do esquema completo da V1.0. O modelo global de dados continua sujeito a revisão e aprovação.

## 4. Matriz de decisões tecnológicas

| Área | Decisão ou proposta atual | Estado |
|---|---|---|
| Linguagem | Kotlin | **Decidido** |
| Interface Android | Jetpack Compose | **Decidido** |
| Arquitetura por camadas | Apresentação, aplicação, domínio e dados | Base aprovada; contratos concretos refinados por módulo |
| Armazenamento local | SQLite | Aprovado como base técnica; esquema global sujeito à modelagem |
| Camada de persistência | Room | Aprovado como base técnica; migrações continuam sujeitas a testes |
| Operações assíncronas | Coroutines | Base aprovada; uso concreto conforme o módulo |
| Estado observável | StateFlow | Base aprovada; uso concreto conforme o módulo |
| Navegação | Solução mínima nativa/Compose conforme o fluxo atual | Navigation Compose removida por ausência de uso comprovado; adicionar apenas quando necessária e testada |
| Versão mínima | minSdk 26 | Recomendação técnica registada; validação pendente |
| Versão-alvo inicial | targetSdk 36 | Referência inicial; confirmar antes de configurar/publicar |
| Leitura por câmara | CameraX ou alternativa compatível | Pendente de confirmação de âmbito |
| Leitores físicos | Integração Android conforme equipamentos e contratos identificados | Pendente de levantamento |
| Utilizadores e permissões | Perfis e operações protegidas | Pendente de definição funcional |
| Backup e restauro | Requisito local/offline; validação de integridade e falha sem restauro parcial | Direção geral aceite; contrato (formato, versão, destino, proteção, permissões, retenção e recuperação) pendente |
| Relatórios e gráficos | PDF e gráficos básicos no âmbito preliminar; CSV fora até confirmação | Direção de âmbito aceite; conteúdo, filtros, permissões, proteção e destino pendentes; não implementados |
| Migrações de dados | Estratégia de evolução segura do esquema | Pendente |
| Testes | Unidade, integração, persistência, concorrência e aceitação | Critérios finais pendentes |

A aprovação da arquitetura-base e da matriz operacional v1.0 não transforma propostas de bibliotecas ou detalhes de implementação em dependências obrigatórias. O build deve conter apenas dependências efetivamente usadas.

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
- **Perfis iniciais aceites documentalmente:** Operador, Supervisor/Responsável e Administrador. A matriz de permissões por ação continua proposta e não aprovada; a aceitação dos nomes não ativa poderes.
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

A política diferenciada de saldo negativo foi selecionada documentalmente e está descrita em [política de estoque negativo e reversões](politicas-estoque-negativo-e-reversoes.md). A decisão base não está pendente; continuam pendentes o alinhamento final com permissões/reversões e a execução autorizada dos critérios NEG-*. A direção geral de ajustes, cancelamentos e reversões já foi aceite documentalmente; o procedimento completo, os movimentos dependentes, a matriz de permissões e os critérios AJR/CAN/REV continuam pendentes de aprovação detalhada e de testes.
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
| Operação | Offline-first e dados persistentes localmente | Requisito central; persistência concreta ainda por aprovar. |
| Persistência | SQLite local + Room | Proposta, não aprovada; nenhuma base física ou esquema definitivo criado nesta etapa. |
| Arquitetura interna | Apresentação, aplicação, domínio e dados; UI sem cálculo de saldo/SQL | Proposta a consolidar antes do modelo documental. |
| Movimentações | Histórico rastreável; transferência atómica; contagem não ajusta stock | Invariantes funcionais documentadas; implementação/testes pendentes. |
| Saldo negativo | Saídas/perdas reais podem produzir saldo negativo; pendência visível e rastreável até ação explícita, justificada e auditável; operações não relacionadas continuam sob controlos próprios; transferência normal exige saldo suficiente | Regra base e direção funcional do alerta aceites documentalmente; critérios NEG-* ainda não executados; permissões e detalhes de encerramento pendentes. |
| Conferência | Corte explícito, esperado histórico preservado, movimentos posteriores revalidados e ajuste autorizado por delta ao saldo corrente; possibilidade de **Encerrada com pendências** | Direção geral aceite documentalmente; arquitetura global, permissões detalhadas, relógio offline e testes futuros continuam pendentes. |
| Estados de conferência | Rascunho, Em contagem, Submetida, Em revisão, Encerrada, Reaberta, Cancelada; encerramento com pendências é uma modalidade explícita | Direção geral do ciclo e encerramento com pendências aceite documentalmente; transições detalhadas, permissões e arquitetura global ainda por aprovar. Conforme/Falta/Sobra são resultados da comparação, não estados do ciclo de vida. |
| Ajuste pelo conferente | Autoaprovação limitada apenas com permissão específica e condições/limites previamente aprovados; segunda aprovação proporcional ao risco | Modalidade condicional e segunda aprovação baseada no risco aceites documentalmente; critérios objetivos, limites e matriz por ação pendentes. Nenhum limite numérico assumido. |
| Unidades/precisão | Unidade-base explícita; inteiros para contáveis; até 3 casas decimais para mensuráveis; sem arredondamento silencioso | Política proposta; aprovação final e precisão especial pendentes. |
| Lotes/validades | Direção geral aceite: rastreio configurável por produto, FEFO como sugestão, bloqueio padrão de saída/venda normal de lote vencido e alerta configurável | Detalhes de negócio pendentes: produtos com lote obrigatório, prazos, validade desconhecida e exceções autorizadas; não implementado. |
| Utilizadores/permissões | Menor privilégio; administração não concede automaticamente permissão crítica | Matriz proposta; perfis, limites e recuperação de acesso pendentes. |
| Relatórios e gráficos | PDF e gráficos no âmbito funcional preliminar; CSV não confirmado | Conteúdo, visualizações, filtros, permissões e destino pendentes; PDF/gráficos ainda não implementados. |
| Backup/restauro | Operações locais verificadas, sem restauro parcial | Contrato preliminar; formato, destino, proteção, retenção e recuperação pendentes. |
| Dispositivos de leitura | Leitor físico a avaliar; câmara opcional | Equipamentos e âmbito V1.0 pendentes. |
| Compatibilidade/distribuição | minSdk 26 recomendado; targetSdk 36 como referência; APK direto previsto | Recomendações a validar em build/dispositivos; não aprovação final de publicação. |
| Testes | Unidade, integração, persistência, concorrência, UI/acessibilidade e aceitação | Critérios propostos; nenhum teste executado nesta revisão documental. |

### Gate seguinte

A revisão cruzada identificou e corrigiu referências antigas sobre o corte temporal e sobre os estados da conferência. A arquitetura continua **EM ELABORAÇÃO**. Antes de iniciar o modelo de dados documental, o proprietário deve rever e aprovar explicitamente a arquitetura técnica e os fluxos funcionais incluídos no pacote de aprovação.

As decisões operacionais pendentes devem ser classificadas em dois grupos:
- **Bloqueiam o pacote arquitetural:** qualquer contradição ainda aberta sobre os princípios de integridade, operação offline, persistência, fronteiras de camadas ou comportamento fundamental da aplicação.
- **Bloqueiam a capacidade dependente:** detalhes como permissões específicas, exceções de lotes/vencidos, fecho/reabertura de conferências, filtros de relatórios e contrato de backup/restauro. Podem permanecer pendentes na aprovação geral apenas se a capacidade afetada ficar explicitamente fora da modelagem detalhada e da implementação até existir decisão.

Nenhuma pendência pode ser tratada como decidida por silêncio. Nenhuma base física, código de aplicação ou APK é autorizado por esta secção. A revisão efetuada é documental e estática; não demonstra compilação, execução ou homologação.


## 15. Aditamento de reconciliação — aceitação das recomendações gerais (13 de outubro de 2026)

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

### Pendências e respetivo alcance de bloqueio
A matriz concreta de permissões; condições/limites de autoaprovação e segunda aprovação; detalhes de reabertura e autorização para encerrar com pendências; produtos que exigem lote obrigatório, prazos e exceções para vencidos; movimentos dependentes e fecho da investigação; granularidade por setor/produto/lote; filtros/permissões/destino dos relatórios; formato, proteção, destino e retenção do backup; e eventuais necessidades reais de precisão superior devem ser decididos antes de modelar ou implementar as capacidades a que pertencem. A possibilidade de **Encerrada com pendências** foi aceite documentalmente e não deve voltar a ser tratada como pergunta aberta; os detalhes de autorização e salvaguardas continuam pendentes. Estas pendências não são automaticamente bloqueios de toda a arquitetura se as capacidades correspondentes ficarem explicitamente adiadas. A validação da arquitetura técnica proposta e a ausência de contradições nos princípios fundamentais continuam a bloquear a aprovação global.

SQLite/Room, camadas detalhadas, Coroutines/StateFlow, Navigation Compose, parâmetros de SDK e distribuição continuam sujeitos à revisão e aprovação técnica indicadas neste documento. Esta reconciliação não cria modelo de dados, base física, código, testes ou APK e não declara qualquer funcionalidade implementada ou homologada.


## Reconciliação de estado implementado — APK 0.1 e Fase 2 (2026-10-24)

**Esta secção corrige descrições históricas incompatíveis abaixo; tem precedência sobre frases anteriores que descrevam a persistência da APK 0.1 como inexistente ou Room/SQLite como apenas proposta para esse âmbito limitado. Não aprova a arquitetura global da V1.0.**

A inspeção do código na branch `feat/fase-02-categorias` (commit `7c8aa6856671e6826852835bc601e69a6138e793`) confirma que a fundação executável usa Kotlin, Jetpack Compose e Room sobre SQLite local. `AppDatabase` declara entidades de autenticação e `CategoryEntity`, usa `daboa_kamba_estoques.db`, exportação de esquema e migração Room 1→2 para criar `stock_categories` e índice único de `name_normalized`. A Fase 2 tem código para listar/pesquisar, criar, renomear e desativar categorias.

| Tema | Estado reconciliado | Limite |
|---|---|---|
| Kotlin + Jetpack Compose | Decidido e usado no código | Não equivale à aprovação da arquitetura global. |
| Room + SQLite | Implementado na APK 0.1 experimental e usado na branch de categorias | Não significa modelo global V1.0 aprovado. |
| Esquema físico | Existe esquema Room v2 e migração 1→2 no código | Não é o modelo completo da V1.0. |
| Fase 2 — categorias | Implementação presente na branch | Setores/produtos não estão demonstrados como implementados; não declarar Fase 2 completa. |
| Testes/CI | Existem ficheiros de teste; a existência não prova execução bem-sucedida | Só um run verificável permite declarar CI aprovado. |
| APK experimental | Existe histórico de publicação experimental reportado | Não é produção nem homologação V1.0. |

Textos que dizem “não implementado” ou “Room apenas proposta” devem ser lidos como registos históricos de planeamento ou referentes à arquitetura global, não como retrato atual do código limitado. Esta secção prevalece onde o âmbito não estiver explícito.

Fora do âmbito: arquitetura global V1.0; modelo completo; setores, produtos e movimentos; matriz final de permissões; backup/restauro; aprovação de telas; novos módulos; testes, build, publicação ou homologação. Estes continuam sujeitos aos respetivos gates.

