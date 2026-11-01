# Registo de decisões técnicas pendentes — DABOA Kamba Estoques v1.0

**Estado atual (reconciliação de 2026-10-30):** a arquitetura-base foi aprovada pelo proprietário em 2026-10-25, incluindo Android nativo, Kotlin, Jetpack Compose e persistência local SQLite/Room. Este ficheiro conserva registos históricos e pendências funcionais; as formulações antigas que dizem que a arquitetura-base ou Room/SQLite ainda não foram aprovados antecedem essa decisão e não descrevem o estado atual.
**Finalidade:** acompanhar decisões ainda abertas e os gates que continuam necessários antes de modelar ou implementar capacidades dependentes.
**Regra:** nenhuma decisão é inferida por silêncio. A aprovação da base tecnológica não aprova o esquema físico, nem todos os contratos funcionais, nem autoriza implementação, testes ou homologação. Para os limites da decisão posterior, ver docs/pacote-aprovacao-arquitetura.md secção 9 e docs/decisoes-operacionais-fecho-a-d.md.

## A. Decisões técnicas já registadas

| Tema | Estado | Observação |
|---|---|---|
| Aplicação Android nativa | Registado como decidido | Não é PWA nem aplicação WebView como interface principal. |
| Linguagem Kotlin | Decidido | Registado na arquitetura técnica. |
| Interface Jetpack Compose | Decidido | Registado na arquitetura técnica. |
| Operação essencial offline | Requisito central | Sem dependência obrigatória de internet, servidor ou nuvem. |
| Integridade das movimentações | Invariante | Transferências atómicas; inventário não ajusta estoque automaticamente. |

## B. Recomendações técnicas ainda não aprovadas

A aprovação da arquitetura-base já decidiu Android nativo/Kotlin/Jetpack Compose e SQLite local com Room como tecnologia-base. As recomendações abaixo continuam por validar quando não estiverem cobertas por essa decisão; a aprovação tecnológica não fecha detalhes de implementação.

| Tema | Recomendação para avaliar | Por que precisa de validação |
|---|---|---|
| Armazenamento | SQLite local com Room — **APROVADO como tecnologia-base** | A decisão de 2026-10-25 substitui a formulação histórica de que esta tecnologia ainda não estava aprovada. O esquema físico, tipos, constraints, índices, migrações e transações continuam sujeitos a modelagem/revisão próprias. |
| Camadas | Apresentação, aplicação, domínio e dados | Ajuda a isolar regras de estoque da interface e da persistência. |
| Estado e tarefas | StateFlow e Coroutines | Proposta para estado observável e trabalho assíncrono; confirmar no desenho final. |
| Navegação | Navigation Compose | Proposta para navegação nativa; ainda não aprovada como dependência final. |
| Versão mínima | minSdk 26 (Android 8.0) | Recomendação documental, sujeita a avaliação das dependências e testes em aparelhos/emuladores. |
| Versão-alvo | targetSdk 36 como referência inicial | Deve ser confirmada quando o projeto Android for configurado e antes da distribuição. |
| Leitura de códigos | Priorizar avaliação de leitor físico compatível; câmara opcional | Faltam modelos de equipamento e confirmação do âmbito da leitura por câmara. |
| Relatórios e gráficos | PDF e gráficos constam do âmbito funcional preliminar; CSV só se confirmado | PDF e gráficos são funcionalidades previstas, ainda não implementadas; conteúdo, filtros, permissões e exportação permanecem por definir; CSV não foi aprovado. |
| Testes | Unidade, integração, persistência, concorrência, interface e acessibilidade | Os critérios finais e evidências ainda precisam de ser fixados. |

## C. Decisões de produto a confirmar pelo proprietário

Estas decisões afetam os requisitos e/ou o modelo de dados. Não devem ser fechadas apenas por recomendação técnica.

**Documentos de apoio para revisão:**
- [Propostas de fluxos funcionais e critérios de aceitação](fluxos-e-criterios-propostos.md) — conferência diária, lotes e critérios de teste.
- [Políticas propostas — estoque negativo, cancelamentos e reversões](politicas-estoque-negativo-e-reversoes.md) — alternativas, riscos e critérios NEG-* / REV-*.

Os documentos de apoio são propostas não aprovadas. Os critérios neles descritos não foram executados nem homologados.

1. **Preços no cadastro de produtos:** incluir preços na V1.0 ou manter o cadastro centrado em identificação e estoque?
2. **Leitores de códigos:** quais leitores físicos serão prioritários? A leitura pela câmara deve fazer parte da V1.0 ou ficar opcional/futura?
3. **Perfis e permissões:** quais tipos de utilizador existirão e quem pode criar, alterar, anular, ajustar, exportar e restaurar dados?
4. **Unidades e quantidades:** aceitar quantidades fracionárias? Quais exemplos reais de unidades e precisão precisam de suporte?
5. **Saldo negativo — DECIDIDO DOCUMENTALMENTE:** política diferenciada por operação. Saídas/vendas e ocorrências efetivas de perda, extravio ou desperdício podem produzir saldo negativo, com alerta e rastreabilidade; transferências normais exigem saldo suficiente na origem; inventário/conferência não ajustam automaticamente o saldo. A política foi selecionada pelo assistente no âmbito da delegação explícita do proprietário e está descrita em `politicas-estoque-negativo-e-reversoes.md`. Critérios NEG-* ainda não foram executados nem homologados.
6. **Lotes e validades:** todos os produtos podem ter lotes? Que antecedência deve gerar alertas de vencimento?
7. **Conferência diária:** aprovar a proposta de corte explícito e imutável com aplicação do delta ao saldo corrente após revalidar movimentos posteriores; decidir quem abre/submete/revê/encerra/reabre, escopo por setor/produto/lote, encerramento com divergência e tratamento de relógio/fuso horário em operação offline. Ver a política de ciclo de vida e os fluxos atualizados.
8. **Backup/restauro:** permitir escolher um ficheiro local? Exigir palavra-passe/cifragem? Como tratar restauração de uma cópia antiga?
9. **Correções e anulações:** definir cancelamento antes da confirmação, reversão após persistência, reversão integral/parcial, permissões e efeitos de movimentos posteriores. Ver alternativas e critérios REV-* no documento de políticas.
10. **Identidade visual:** rever logo, slogan, cores, tipografia e mensagens institucionais em conjunto antes de aprovar.
11. **Compatibilidade:** qual a versão Android mais antiga que é importante suportar, se houver uma exigência concreta além da recomendação técnica?
12. **Distribuição:** confirmar APK direto na primeira fase e avaliar Google Play apenas numa fase posterior.
13. **Correção de produtos:** definir campos editáveis, alterações sensíveis (unidade/categoria/código), validação de duplicados, permissões, desativação e limites para eliminação de produtos com histórico. A edição não deve alterar saldo ou movimentos silenciosamente; ver a proposta PROD-* nos fluxos.

## D. Priorização para revisão — proposta de sequência, não decisão

Para evitar tentar fechar todas as escolhas de uma só vez, as pendências são agrupadas pelo impacto e pelo momento em que precisam de resposta. Esta priorização organiza o trabalho; **não aprova opções nem altera o âmbito por si só**.

### P0 — Resolver antes de fechar o modelo de dados documental

| Tema | Pergunta concreta | Por que é prioritário |
|---|---|---|
| Unidades e precisão (decisão 4) | Que unidades e quantidades fracionárias reais devem ser suportadas? | Afeta a interpretação de todas as quantidades e os saldos. |
| Saldo negativo (decisão 5) | **Decidido documentalmente:** regra diferenciada por operação; ver documento de políticas. | A regra base está selecionada; continuam pendentes permissões, alinhamento cruzado e testes. |
| Cancelamentos/reversões (decisão 9) | Como distinguir cancelamento antes da confirmação de reversão após persistência e que política usar para movimentos dependentes? | Afeta o histórico, o cálculo do saldo e as referências entre movimentos. |
| Lotes/validades (decisão 6) | Que produtos exigem rastreio por lote e que antecedência gera alerta? | Afeta a granularidade do saldo e a rastreabilidade. FEFO e operações com lotes expirados também precisam de regra explícita. |
| Conferência diária (decisão 7) | Aprovar a proposta de corte explícito, delta sobre saldo corrente e movimentos posteriores; definir perfis, escopo, encerramento/reabertura e tratamento temporal offline. | Afeta o significado do saldo esperado, o histórico e a segurança dos ajustes. |
| Perfis/permissões (decisão 3) | Quais perfis existem e que operações cada um pode executar? | Afeta autorização para movimentar, ajustar, corrigir, reverter, exportar e restaurar. |
| Correção de produtos (decisão 13) | Que campos podem ser editados, como tratar unidade/código/duplicados e se existe desativação? | Afeta identidade, referências históricas, validação e auditoria. |

### P1 — Resolver antes de implementar cada capacidade dependente

| Tema | Quando é necessário |
|---|---|
| Persistência e backup/restauro (decisão 8) | Antes de implementar cópias: aprovar tecnologia/formato persistido, versão, destino, integridade/proteção, permissões, retenção e recuperação. |
| Leitores (decisão 2) | Antes de fechar os contratos de captura e testes com equipamento real. |
| Preços e CSV (decisões 1 e recomendação de relatórios) | Antes de fechar os campos do cadastro e o âmbito final de relatórios V1.0. |
| Compatibilidade Android e distribuição (decisões 11 e 12) | Antes de fixar configuração de build, validar aparelhos e preparar distribuição. |
| Identidade visual (decisão 10) | Antes dos mockups finais e acabamento visual; não bloqueia por si só a definição das invariantes do estoque. |

### Como responder às decisões prioritárias

O proprietário pode responder pelo número e pela escolha, e pode deixar qualquer item explicitamente **PENDENTE**. Não é necessário decidir todos os itens de uma vez. Para as escolhas de negócio, apresentaremos a consequência prática antes de registar a decisão. Se uma opção não estiver clara, não será inferida.

**Importante:** uma decisão pode ser registada como escolhida sem que a funcionalidade esteja implementada. A implementação, o banco físico e os testes continuam sujeitos aos seus próprios gates e autorizações.

## E. Sequência recomendada

1. **Concluído nesta passagem:** selecionar e registar documentalmente a política diferenciada de saldo negativo sob delegação explícita do proprietário.
2. Concluído documentalmente: alinhar requisitos, módulos, fluxos, política de conferência e modelo conceptual ao corte temporal/delta; as decisões A–D constam do fecho operacional posterior.
3. Reconciliar as formulações históricas deste registo com as decisões posteriores e continuar a resolver as pendências funcionais P0: unidades/precisão, cancelamentos/reversões, lotes/validades, conferência diária, permissões e correção de produtos.
4. **Concluído:** a arquitetura-base foi aprovada em 2026-10-25. Não reabrir esse gate por causa de texto histórico desatualizado.
5. Próximo gate: modelagem/revisão do esquema físico de dados, depois de verificar que os contratos das capacidades dependentes estão suficientemente definidos.
6. Banco físico, código, execução de testes e homologação continuam dependentes de gates e autorização próprios.

## F. Limites atuais

Este registo reconhece a aprovação da tecnologia-base SQLite/Room, mas não aprova entidades/tabelas finais, esquema SQL, telas finais ou implementação de código. Também não declara qualquer funcionalidade como implementada, testada ou homologada.


## G. Nova decisão documental — resolução de divergências de inventário

**Decisão selecionada sob delegação técnica explícita do proprietário:** adotar como direção funcional um fluxo de baixa burocracia, com contagem e regularização separadas, mas próximas no percurso do utilizador.

- Mostrar esperado, físico e diferença imediatamente.
- Permitir motivo curto selecionável e encaminhamento para revisão, evitando texto longo obrigatório em todos os casos.
- A contagem nunca altera o saldo por si só. Um utilizador autorizado confirma a ação separada **Regularizar stock**.
- Exemplo: sistema 11, físico 13, diferença +2. Após ajuste autorizado +2, o saldo reconhecido passa a 13 e a transferência de 13 pode prosseguir se o saldo continuar suficiente. Sem ajuste válido, a transferência normal de 13 é rejeitada sem movimento parcial.
- A regularização guarda referência à conferência, quantidade anterior/diferença/ajuste, motivo, responsável e instante. A correção de um evento confirmado preserva o histórico.
- A baixa burocracia é objetivo de UX, não dispensa autorização nem atomicidade.

**Estado:** direção funcional documentada; os detalhes de negócio e permissões ainda não estão todos fechados, e nada está implementado, testado ou homologado. Ver docs/politica-resolucao-divergencias-inventario.md e a secção 9 de docs/fluxos-e-criterios-propostos.md.

### Próxima sequência atualizada

1. Registar e rever a reconciliação documental entre saldo negativo e divergências/ajustes; manter explícitas as dependências ainda abertas. A regra proposta impede regularização automática incerta ou que possa produzir saldo negativo inesperado, sem impedir o registo do acontecimento real.
2. Decidir unidades e precisão das quantidades.
3. Fechar cancelamentos/reversões, lotes/validades, corte e ciclo de vida da conferência diária e perfis/permissões.
4. Repetir a leitura cruzada e apresentar a arquitetura consolidada para aprovação explícita.
5. Só depois da aprovação, iniciar a modelagem de dados documental; base física e código continuam sujeitos a autorização própria.

## C. Unidade de medida e precisão — decisão proposta a validar
A política recomendada estabelece unidade-base explícita por produto, quantidades inteiras para itens contáveis, até três casas decimais para unidades mensuráveis, rejeição de precisão excedente sem arredondamento silencioso e conversões apenas quando configuradas por produto. Permanecem por confirmar a necessidade de precisão superior a três casas decimais, conversões especiais do negócio e o tratamento futuro de preços/moeda. Esta política não aprova SQLite/Room, tipo de coluna, esquema físico ou implementação. Referência: [política de unidades e precisão](politica-unidades-e-precisao.md).

## D. Ajustes, cancelamentos e reversões — proposta técnica
A recomendação documental é distinguir cancelamento antes da confirmação, ajuste autorizado de divergência e reversão compensatória de movimento confirmado. Nenhum movimento confirmado deve desaparecer silenciosamente; transferência e reversão de transferência devem ser atómicas; movimentos posteriores dependentes exigem revisão controlada. Continuam pendentes os perfis/permissões, dupla aprovação por limite, fecho de investigação, tratamento de movimentos dependentes, eventual reversão parcial e interação com lotes/conferências. Ver [política de ajustes, cancelamentos e reversões](politica-ajustes-cancelamentos-reversoes.md). Esta proposta não é implementação nem homologação.

## E. Conferência diária — ciclo de vida e corte temporal
Recomendação documental: cada conferência fixa um corte temporal explícito; os movimentos posteriores permanecem válidos e não alteram retroativamente o esperado do corte. Antes de um ajuste, revalidar os movimentos posteriores e aplicar o delta ao saldo corrente, nunca substituir o saldo atual pelo físico contado no corte. Proposta de estados: rascunho, em contagem, submetida, em revisão, encerrada e reaberta com motivo/auditoria. Permanecem pendentes perfis, dupla aprovação, encerramento com diferenças abertas, reabertura e granularidade por lote. Ver [política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md).

## F. Perfis e permissões — matriz candidata
Foi criada uma matriz mínima de perfis candidatos (Operador, Supervisor/Responsável, Administrador) segundo o princípio do menor privilégio. Ser administrador não concede automaticamente permissão para ajustar estoque, reverter movimentos ou restaurar backup. A matriz não está aprovada; o proprietário precisa confirmar perfis, limites operacionais, dupla aprovação, exportação e recuperação de acesso. Ver [matriz proposta de perfis e permissões](matriz-proposta-perfis-permissoes.md).

## H. Autoaprovação limitada do ajuste pelo conferente

Foi registada como **recomendação para decisão do proprietário**, não como regra aprovada, a possibilidade de o conferente autorizar o próprio ajuste em divergências simples, apenas mediante permissão explícita e condições/limites previamente definidos. Sem essa decisão, não se presume autoaprovação. Divergências fora das condições, suspeitas ou recorrentes devem ser encaminhadas para outra pessoa autorizada conforme a política final. A auditoria deve distinguir contagem e aprovação, mesmo quando a mesma pessoa desempenha ambos os papéis.

**Pendências concretas:** (1) permitir ou não autoaprovação limitada; (2) definir condições e limites sem os inventar; (3) definir casos que exigem segunda aprovação; (4) definir se recorrência/suspeita bloqueia autoaprovação. A matriz de perfis e a política de conferência foram atualizadas para refletir esta recomendação condicional. Nenhuma implementação, teste ou homologação ocorreu.


## I. Pacote de revisão e aprovação da arquitetura

**Objetivo:** permitir ao proprietário rever a arquitetura numa passagem estruturada. Marcar um item como aprovado exige manifestação explícita; nenhuma opção fica aprovada por estar recomendada, documentada ou não contestada.

### I.1 Direção técnica para decisão explícita

| Item | Direção submetida à revisão | Confirmação do proprietário |
|---|---|---|
| Plataforma e linguagem | Android nativo, Kotlin e Jetpack Compose | Kotlin/Compose já estão registados como decididos; confirmar que se mantêm como base da V1.0. |
| Organização interna | Camadas de apresentação, aplicação, domínio e dados; regras e saldo fora da UI | ☐ Aprovar ☐ Alterar |
| Persistência | SQLite local com Room | ☐ Aprovar ☐ Alterar — ainda não aprovado. |
| Trabalho assíncrono/estado | Coroutines e StateFlow | ☐ Aprovar ☐ Alterar |
| Navegação | Navigation Compose | ☐ Aprovar ☐ Alterar |
| Compatibilidade | minSdk 26 recomendado; targetSdk 36 como referência inicial | ☐ Aceitar para validação técnica ☐ Rever |
| Distribuição | APK direto primeiro; Google Play apenas em fase posterior | ☐ Aprovar direção ☐ Rever |
| Testes | Unidade, integração/persistência, transações/concorrência, interface/acessibilidade e aceitação | ☐ Aprovar estratégia-base ☐ Rever |

A confirmação de uma direção não comprova compatibilidade, compilação, execução nem homologação. Dependências e parâmetros finais devem ser verificados no ambiente autorizado.

### I.2 Regras de domínio que devem permanecer protegidas

- Operação essencial offline, sem dependência obrigatória de internet/servidor.
- Transferência normal atómica e com saldo suficiente na origem.
- Saídas e ocorrências reais de perda/extravio/desperdício podem produzir saldo negativo com alerta e rastreabilidade, conforme política já selecionada documentalmente.
- Contagem física/inventário não altera o saldo por si só.
- Ajustes exigem ação separada autorizada, justificação e auditoria.
- Movimentos confirmados não desaparecem silenciosamente; cancelamentos e reversões preservam histórico.
- Scanner apenas captura dados para validação e confirmação; não autoriza nem regista movimento por si só.
- Conferência com corte explícito; movimentos posteriores não reescrevem o esperado histórico; qualquer ajuste usa delta revalidado sobre o saldo corrente.
- Permissões são verificadas no ponto de confirmação da operação protegida; ser administrador não concede automaticamente poderes críticos.

**Qualquer alteração a estas regras deve ser explicitamente discutida e aprovada; a revisão técnica não as modifica por inferência.**

### I.3 Decisões funcionais prioritárias antes do modelo de dados

Estas respostas não podem ser substituídas pela aprovação técnica da arquitetura:

1. Unidades e precisão: confirmar a proposta de inteiros para itens contáveis, até três casas decimais para unidades mensuráveis e rejeição de precisão excedente sem arredondamento silencioso; declarar se existem exceções reais.
2. Cancelamentos, ajustes e reversões: aprovar a distinção entre cancelamento antes da confirmação, ajuste autorizado e reversão compensatória; definir tratamento de movimentos dependentes e transferências.
3. Lotes e validades: definir se o rastreio por lote é obrigatório por produto ou configurável, como tratar lote/validade desconhecidos ou expirados, regra FEFO e antecedência dos alertas.
4. Conferência diária: confirmar corte temporal, estados/transições, âmbito da conferência, permissões, encerramento com diferenças e reabertura.
5. Perfis e permissões: aprovar perfis e autorizações por operação; decidir expressamente sobre autoaprovação limitada pelo conferente, condições, limites e casos de segunda aprovação. Não assumir valores numéricos.
6. Preços/moeda: confirmar se preços integram a V1.0.
7. Leitura de códigos: confirmar equipamentos físicos prioritários e se a câmara integra a V1.0 ou fica opcional/futura.
8. Backup/restauro: definir formato/versionamento, destino local, proteção, permissões, retenção, tratamento de cópia antiga e recuperação após falha.
9. Relatórios e gráficos: definir campos, filtros, visualizações, permissões e destino dos PDF/gráficos; confirmar separadamente se CSV integra a V1.0.
10. Operação offline: definir tratamento de relógio incorreto, mudança de fuso e ordenação/confiabilidade temporal relevante para auditoria e conferências.
11. Compatibilidade/distribuição: confirmar requisitos concretos de aparelhos e distribuição, ou aceitar que os parâmetros atuais são apenas referências para validação técnica.

### I.4 Resultado da revisão — preencher sem inferências

- Arquitetura técnica: ☐ Aprovada ☐ Aprovada com alterações registadas ☐ Devolver para revisão
- Decisões funcionais prioritárias acima: ☐ Resolvidas ☐ Parcialmente resolvidas (listar) ☐ Por resolver
- Autorização para iniciar modelo de dados documental: ☐ Sim, após registar todas as decisões necessárias ☐ Não
- Observações/alterações exigidas pelo proprietário: registar na próxima atualização deste documento antes de alterar o estado.

**Estado atual deste pacote:** preparado para revisão; ainda não aprovado pelo proprietário. A aprovação da arquitetura não autoriza base física, código, telas finais, execução de testes ou homologação. Esses passos continuam sujeitos aos seus próprios gates e autorizações.


## J. Tratamento do alerta de saldo negativo — preferência a consolidar

O proprietário pediu um parecer antes de fechar a decisão e escolheu como preferência operacional a **opção 2**: permitir que as operações não relacionadas continuem e destacar o produto com saldo negativo no painel até a divergência ser analisada.

**Parecer técnico:** esta é a melhor das alternativas apresentadas para o objetivo de manter o sistema simples e profissional, sem deixar a divergência passar despercebida. O alerta não deve bloquear globalmente o trabalho, e uma entrada posterior não deve apagar automaticamente a pendência. As regras normais de cada operação continuam válidas — em particular, transferência normal exige saldo suficiente na origem.

**Estado:** preferência escolhida para orientar a consolidação documental; não marcar ainda como aprovação funcional definitiva. Antes de fechar, alinhar: (1) quais dados aparecem no alerta; (2) quem pode registar a análise/encaminhamento; (3) quando a pendência pode ser considerada tratada; (4) como evitar encerramento automático apenas porque o saldo voltou a ser positivo. Não inventar limites nem acrescentar autorização superior para cada operação real.

Esta preferência não autoriza código, base de dados física, testes ou homologação. A proposta será integrada na revisão cruzada e apresentada no pacote consolidado de arquitetura para decisão explícita.


## K. Parecer técnico consolidado para decisões funcionais remanescentes — proposta, não aprovação

**Objetivo:** reduzir decisões dispersas e apresentar padrões recomendados para a V1.0, priorizando simplicidade operacional, controlo proporcional ao risco e funcionamento offline. Estas recomendações não se tornam decisões definitivas sem a revisão/aprovação exigida no gate da arquitetura.

| Tema | Recomendação técnica para revisão | Porquê / limite |
|---|---|---|
| Lotes e validades | Tornar o rastreio por lote configurável por produto; exigir lote/validade quando o produto ou operação estiver marcado como sujeito a controlo. Para produtos com validade, priorizar FEFO (vence primeiro, sai primeiro) na sugestão, sem escolher silenciosamente um lote diferente do confirmado pelo utilizador. | Evita obrigar artigos não perecíveis a carregar dados desnecessários, sem perder controlo onde importa. Definir tratamento de validade ausente, vencida e alertas antes do modelo de dados. |
| Produto vencido | Por defeito, impedir saída/venda normal de lote vencido e explicar o motivo; qualquer exceção operacional deve ser explicitamente autorizada e auditada, se o negócio decidir permiti-la. | Evita venda acidental de produto vencido. A exceção não fica ativa por omissão. |
| Preços e moeda | Manter preços/custos fora do núcleo da V1.0 até haver necessidade de negócio confirmada; não inventar moeda, cálculo de margem ou precisão monetária. | O foco inicial é controlo físico de estoque; evita ampliar escopo e modelo sem necessidade demonstrada. |
| Backup/restauro | Backup local iniciado pelo utilizador autorizado, com versão, data, validação de integridade e resultado explícito. Restauro exige confirmação reforçada e verificação completa antes de substituir dados; falha não pode deixar restauro parcial. Não depender de nuvem. | Simples e offline-first, preservando recuperabilidade. Formato, proteção/cifragem, destino e retenção precisam de decisão antes da implementação. |
| Scanner | Dar prioridade a leitores físicos que enviam o código como entrada de teclado e terminam com Enter; câmara é alternativa opcional. Código lido preenche uma sessão de captura e nunca confirma movimento contabilístico sozinho. | Reduz dependências e cobre equipamentos comuns; mantém a confirmação e validação de negócio separadas da leitura. |
| Relatórios | Incluir PDF e gráficos básicos no âmbito preliminar; começar por entradas, saídas, transferências, perdas/desperdícios e stock por categoria/período. CSV fica fora até confirmação. | Entrega valor sem multiplicar formatos. Filtros, permissões, destino e conteúdo final continuam por definir. |
| Relógio offline | Registar instante local e preservar uma ordem interna estável dos eventos; detetar saltos/alterações suspeitas do relógio. Se a sequência temporal necessária à conferência não for fiável, bloquear o ajuste automático e encaminhar para revisão. | Sem servidor/Internet não se pode presumir hora absoluta inviolável; é mais seguro detetar incerteza do que inventar ordem. A estratégia concreta exige revisão técnica. |
| Compatibilidade | Definir a versão mínima após confirmar os aparelhos reais; compilar e testar em pelo menos um aparelho-alvo antes de declarar compatibilidade. | Evita prometer compatibilidade só com base em configuração teórica do SDK. |

### Prioridade para fechar a arquitetura

1. Confirmar a política de lotes/validades e tratamento de produto vencido.
2. Fechar perfis, permissões, autoaprovação e condições de segunda aprovação.
3. Aprovar cancelamentos/reversões e o tratamento de movimentos dependentes.
4. Definir contrato de backup/restauro e regras de relógio offline.
5. Confirmar âmbito de scanner, relatórios/gráficos, preços/moeda e compatibilidade.
6. Registar decisões aceites e manter como pendências explícitas as que o proprietário prefira adiar.

**Limite:** este quadro é um parecer de engenharia e produto. Não aprova automaticamente qualquer regra de negócio, não cria esquema físico e não autoriza código, APK, execução de testes ou homologação.


## L. Lista curta de decisões necessárias para fechar a arquitetura — 13 de outubro de 2026

Esta lista reduz a revisão às escolhas que afetam integridade, autorização e estrutura dos dados. As recomendações abaixo são a posição técnica do assistente, apoiada na delegação de escolher opções coerentes com o projeto; **não substituem a aprovação explícita do proprietário quando indicada**.

### L.1 Confirmar ou corrigir as recomendações P0

1. **Unidades e precisão — recomendação:** inteiros para artigos contáveis; até três casas decimais para unidades mensuráveis; rejeitar precisão excedente sem arredondamento silencioso; conversões apenas quando explicitamente configuradas por produto. Só é necessária intervenção do proprietário se houver exceções reais do negócio.
2. **Lotes, validade e FEFO — recomendação:** controlo por lote configurável por produto; FEFO como sugestão, nunca seleção silenciosa; bloquear saída/venda normal de lote vencido por defeito; alerta com antecedência configurável. O proprietário deve confirmar se existem produtos que obrigatoriamente exigem lote e se há exceções legais/operacionais para produtos vencidos.
3. **Perfis, permissões e autoaprovação — recomendação:** menor privilégio; separar gestão de utilizadores de poderes críticos; não conceder ajuste, reversão ou restauro só por ser administrador. **Requer decisão explícita:** perfis reais, quem pode ajustar/reverter/restaurar e se o conferente pode aprovar o próprio ajuste simples. Não inventar limites numéricos; se não houver decisão de autoaprovação, manter separação de aprovação como padrão seguro.
4. **Cancelamentos, ajustes e reversões — recomendação:** cancelar apenas antes da confirmação; depois de persistido, corrigir por evento compensatório auditável; transferências e respetivas reversões são atómicas; movimentos dependentes ou reversões parciais vão para revisão controlada. **Requer decisão explícita:** permitir reversão parcial e quem fecha a investigação de movimentos dependentes.
5. **Conferência diária — recomendação:** corte temporal explícito; estados separados dos resultados conforme/falta/sobra; contagem não altera saldo; regularização separada com motivo e auditoria; recalcular sobre o saldo corrente após validar movimentos posteriores. **Requer decisão explícita:** quem submete/revê/encerra/reabre, se se pode encerrar com divergência aberta, granularidade por setor/produto/lote e regras para autoaprovação.
6. **Relógio offline — recomendação:** preservar ordem interna estável e sinalizar saltos suspeitos; não aplicar ajuste automaticamente quando a sequência temporal relevante não é confiável. Confirmar apenas se existe requisito de auditoria temporal específico que altere esta direção.

### L.2 Decisões que podem ficar adiadas sem bloquear a consolidação inicial

- **Preços/moeda:** fora do núcleo até existir necessidade confirmada.
- **CSV:** não incluir até confirmação; PDF e gráficos básicos permanecem âmbito preliminar.
- **Câmara:** opcional/futura; o caminho inicial recomendado é leitor físico que introduz código como teclado. Modelos exatos podem ser decididos quando o equipamento estiver disponível.
- **Backup/restauro:** pode continuar como requisito de segurança de alto nível; formato, destino, proteção/cifragem e retenção têm de estar decididos antes de implementar backup/restauro.
- **Filtros e destino de relatórios:** podem ser detalhados na definição funcional dos relatórios, antes de implementar essa capacidade.
- **minSdk/targetSdk e distribuição:** manter como referências provisórias até conhecer aparelhos reais e validar build/teste. Não declarar compatibilidade antes dessa evidência.
- **Identidade visual:** pode ser fechada depois das invariantes e da arquitetura; não bloqueia a integridade do modelo de estoque.

### L.3 Critério para sair da revisão e submeter a arquitetura

A arquitetura só deve ser submetida como consolidada depois de: (a) registar respostas explícitas às decisões de negócio acima ou marcar cada uma como pendente com impacto conhecido; (b) alinhar requisitos, módulos, fluxos, políticas, matriz de permissões e arquitetura; (c) confirmar que nenhuma recomendação foi rotulada como aprovação. A submissão à aprovação arquitetural é um gate separado.

**Estado atual:** lista preparada para revisão; arquitetura continua **EM ELABORAÇÃO**. Esta secção não autoriza modelo de dados documental, base física, código, telas finais, testes ou homologação.


## M. Registo de aceitação das recomendações de engenharia — 13 de outubro de 2026

**Manifestação explícita do proprietário:** “Aceito as recomendações”, com pedido expresso para que o engenheiro aponte sem receio qualquer escolha que possa causar problemas futuros.

### M.1 Recomendações aceites como direção funcional/técnica

1. **Unidades e precisão:** unidade-base explícita por produto; inteiros para artigos contáveis; até três casas decimais para unidades mensuráveis; rejeitar precisão excedente sem arredondamento silencioso; conversões apenas quando configuradas e validadas por produto. Se surgir um caso real que exija maior precisão, deve ser analisado antes da modelagem — não se deve arredondar nem alterar a regra silenciosamente.
2. **Lotes, validade e FEFO:** rastreio configurável por produto; FEFO como sugestão, nunca seleção silenciosa; bloquear saída/venda normal de lote vencido por defeito; alertas com antecedência configurável. As exceções devem ser explícitas, autorizadas e auditáveis. A lista concreta de produtos sujeitos a lote obrigatório e os prazos de alerta serão configurados/confirmados antes de implementar esses fluxos.
3. **Menor privilégio:** separar administração de utilizadores de permissões críticas; ser administrador não concede automaticamente poderes de ajuste, reversão ou restauro. Não inventar limites numéricos nem presumir autoaprovação. Até decisão operacional mais específica, usar separação entre quem conta e quem aprova como padrão seguro; casos de autoaprovação não ficam autorizados por este registo.
4. **Cancelamentos e reversões:** cancelar antes da confirmação; após persistência, corrigir por evento compensatório auditável; transferência e reversão de transferência atómicas; movimentos dependentes e pedidos de reversão parcial encaminhados para revisão controlada, sem processamento automático.
5. **Conferência diária:** corte temporal explícito; separar estado do ciclo de vida do resultado da contagem; a contagem nunca altera o saldo; regularização separada, autorizada, justificada e auditável; antes de ajustar, revalidar movimentos posteriores e aplicar delta ao saldo corrente, nunca substituir o saldo atual por uma contagem antiga.
6. **Relógio offline:** manter ordenação interna estável e sinalizar alterações suspeitas; se a sequência temporal relevante não for fiável, bloquear a regularização automática e encaminhar para revisão.
7. **Saldo negativo e alertas:** manter a política diferenciada já registada: saídas/vendas e ocorrências reais de perda/extravio/desperdício podem gerar saldo negativo com alerta e rastreabilidade; transferências normais exigem saldo suficiente na origem; contagem não ajusta saldo. Uma entrada posterior que torne o saldo positivo não encerra automaticamente a pendência de divergência.

### M.2 Recomendações de âmbito aceites

- **Núcleo da V1.0:** preços/moeda ficam adiados até necessidade confirmada; CSV não é incluído por enquanto; PDF e gráficos básicos permanecem no âmbito preliminar.
- **Scanner:** priorizar leitor físico que introduza o código como entrada de teclado; câmara permanece opcional/futura. A leitura apenas captura o código e nunca confirma uma movimentação.
- **Backup/restauro:** requisito local e offline, iniciado por utilizador autorizado, com verificação de integridade e sem restauro parcial. Formato, destino, proteção/cifragem, retenção e recuperação têm de ser definidos antes de implementar.
- **Compatibilidade/distribuição:** não declarar compatibilidade sem testar em aparelho-alvo; SDK e distribuição mantêm-se provisórios até essa validação.
- **Identidade visual:** pode ser concluída depois de protegidas as regras de domínio e consolidada a arquitetura.

### M.3 O que esta aceitação NÃO fecha

Continuam pendentes, por dependerem de contexto operacional concreto: (a) matriz final de permissões para cada operação e quem submete/revê/encerra/reabre conferências; (b) possibilidade de encerrar conferência com divergência aberta e regras de reabertura; (c) produtos que exigem lote obrigatório, prazos de alerta e eventuais exceções autorizadas para produto vencido; (d) resolução de movimentos dependentes e autoridade para fechar a investigação; (e) granularidade de conferência por setor/produto/lote; (f) campos, filtros, permissões e destino final dos relatórios; (g) contrato completo de backup/restauro; (h) exceções reais que exijam precisão superior a três casas decimais.

Estes pontos não impedem registar a aceitação das direções gerais, mas devem ser resolvidos antes de modelar ou implementar a capacidade correspondente. Não serão preenchidos por suposição.

### M.4 Parecer crítico do engenheiro

As recomendações são coerentes como base prudente para o projeto, desde que os limites acima sejam preservados. Os principais riscos a vigiar são: precisão insuficiente para algum produto especial; tratar uma sugestão FEFO como seleção automática; permissões excessivas ou autoaprovação sem controlo; ajuste baseado numa contagem antiga; e saldo negativo que fique esquecido após uma entrada posterior. As regras aceites foram formuladas precisamente para evitar esses riscos, mas ainda exigirão testes de aceitação e validação em equipamento real.

**Estado após esta aceitação:** recomendações gerais aceites documentalmente; arquitetura ainda **EM ELABORAÇÃO** e não aprovada como pacote final. Esta manifestação não autoriza modelo de dados, base física, código, telas finais, compilação, execução de testes, APK ou homologação. Cada capacidade continua sujeita às decisões operacionais específicas acima e aos gates próprios.


## N. Parecer do engenheiro sobre as decisões operacionais ainda abertas — 13 de outubro de 2026

**Estado:** propostas para revisão do proprietário; não são decisões aprovadas nem autorização de implementação. O objetivo é evitar que a arquitetura chegue ao gate final com perguntas vagas.

1. **Matriz de permissões — proposta**
   - Operador: consultar e registar operações correntes permitidas; contar produtos; não aprovar o próprio ajuste por omissão; não reverter movimentos confirmados nem restaurar cópias.
   - Supervisor/Responsável: rever divergências, aprovar ajustes e reversões permitidas, submeter/encerrar conferências dentro das regras e encaminhar casos suspeitos.
   - Administrador: gerir utilizadores, configurações e acesso; poderes de negócio críticos continuam a exigir permissões explícitas, não apenas o título de administrador.
   - Restauro: apenas utilizador expressamente autorizado, com reautenticação/confirmacão reforçada, validação integral da cópia e registo auditável. Não presumir que o administrador tem essa permissão.
   - Não definir limites monetários/quantitativos sem dados operacionais. Se o negócio exigir limites, recolher exemplos reais e aprová-los antes de os configurar.

2. **Autoaprovação e segunda aprovação — proposta**
   - V1.0 começa sem autoaprovação do próprio conferente.
   - Exigir segunda pessoa autorizada para casos suspeitos/recorrentes, reversões com movimentos dependentes, exceções a bloqueios de produto vencido e restauros.
   - Qualquer exceção futura deve ter condições explícitas, auditáveis e testadas; não inventar um limite numérico.

3. **Conferência com divergências abertas — proposta**
   - Não permitir que uma conferência com diferença não investigada apareça como simplesmente “conforme” ou “resolvida”.
   - Permitir encerramento operacional apenas como **“encerrada com pendência”**, por perfil autorizado, com motivo/responsável e alerta persistente; se a aplicação não suportar esse estado distinto, manter em revisão.
   - Reabertura apenas com permissão explícita, motivo e preservação da versão anterior/corte original.

4. **Granularidade da conferência — proposta**
   - Unidade mínima: produto por setor/local.
   - Para produtos configurados com rastreio obrigatório por lote, contar e reconciliar por lote; não misturar lotes num total que esconda diferenças de validade ou rastreabilidade.
   - Não exigir granularidade por lote a produtos que não estejam configurados para controlo por lote.

5. **Lotes, vencidos e alertas — proposta**
   - A obrigatoriedade de lote deve ser configurável por produto e aplicada de modo consistente a entradas, saídas, transferências e contagens desse produto.
   - Produto/lote vencido: bloquear saída/venda normal; permitir registar uma ocorrência específica de desperdício/perda por vencimento. Exceção à saída normal só após decisão operacional/legal explícita, autorização e auditoria.
   - Antecedência do alerta configurável por produto/categoria ou regra global ajustável; não escolher já um número de dias sem conhecer os produtos e a rotina do armazém.

6. **Movimentos dependentes e reversão — proposta**
   - Não apagar nem reverter automaticamente em cascata movimentos posteriores.
   - Se uma reversão alterar pressupostos de transferências, vendas, lotes ou conferências posteriores, bloquear a confirmação automática e encaminhar para revisão por supervisor autorizado.
   - Reversão parcial fica desativada por omissão; cada exceção exige regra e testes específicos.

7. **Relatórios — proposta**
   - Filtros iniciais: período/corte, setor/local, produto, categoria, tipo de movimento e responsável, conforme aplicabilidade.
   - Aplicar permissões de leitura/exportação separadamente; a capacidade de consultar stock não deve conceder automaticamente exportação de dados sensíveis.
   - PDF e gráficos básicos permanecem no âmbito preliminar; CSV continua fora até aprovação.

8. **Backup/restauro — proposta**
   - Backup local iniciado por utilizador autorizado; incluir versão/formato, data, integridade verificável e resultado explícito.
   - Antes de restaurar, validar a cópia inteira e compatibilidade; falha deve deixar a base atual intacta. Exigir confirmação reforçada e, se viável, criar uma cópia de segurança da situação atual antes da substituição.
   - Proteção/cifragem, gestão de palavra-passe, destino e retenção devem ser escolhidos considerando que perder a palavra-passe pode tornar a cópia irrecuperável. Não implementar até o contrato estar aprovado.

### Critério para estas propostas
O proprietário pode aceitar, alterar ou manter cada item pendente. Se ficar pendente, a capacidade dependente não deve ser modelada como se a decisão estivesse tomada. Estas propostas procuram reduzir riscos sem inventar limites de negócio.


## Fecho documental das decisões operacionais A–D (2026-10-26)

Por delegação explícita do proprietário, ficam **decididos documentalmente**: (A) contrato de estoque inicial por sessão de carga atómica, sem duplicação e com reposições posteriores como entradas normais; (B) padrão mínimo de permissões dos perfis Operador, Supervisor/Responsável e Administrador, com menor privilégio e poderes críticos explícitos; (C) ciclo de vida de movimentos, cancelamento antes da confirmação e evento compensatório auditável após confirmação, com transferências atómicas e revisão de dependências; e (D) consolidação do modelo de dados conceptual e das suas invariantes.

Registo detalhado: [Fecho documental das decisões operacionais A–D](decisoes-operacionais-fecho-a-d.md). Para estes quatro assuntos, esta decisão mais recente substitui estados anteriores de “proposta” ou “pendente” diretamente contraditórios; o histórico não é apagado.

**Limites mantidos:** D está fechado apenas ao nível conceptual. Esquema físico Room/SQLite, entidades/tabelas finais, tipos, constraints, índices e migrações continuam sujeitos a modelagem e gate próprios. Autoaprovação de ajustes fica desativada por omissão até existirem limites/condições verificáveis. Preços/CSV, lotes/FEFO, backup/restauro, leitores, relógio offline e limites concretos de segunda aprovação permanecem pendentes para as capacidades dependentes. Nenhuma implementação, execução de testes ou homologação decorre deste registo.


## Reconciliação de estado — arquitetura-base (2026-10-26)

**Atualização do estado:** a arquitetura-base foi aprovada pelo proprietário em 2026-10-25. Esta decisão posterior substitui as frases históricas anteriores que descrevem a arquitetura como totalmente “EM ELABORAÇÃO” ou ainda não aprovada. Essas frases são preservadas como registo do estado anterior à aprovação e não devem ser usadas isoladamente para descrever o estado atual.

A aprovação da arquitetura-base não significa que o modelo físico de dados esteja fechado, que todos os contratos de capacidade estejam decididos, nem que qualquer código novo esteja autorizado. Room/SQLite é a tecnologia-base adotada; entidades/tabelas finais, tipos, constraints, índices, estratégia de migrações e eventuais projeções de saldo continuam sujeitos à modelagem e ao respetivo gate. As decisões A–D do documento [Fecho documental das decisões operacionais A–D](decisoes-operacionais-fecho-a-d.md) estão fechadas documentalmente nos limites nele declarados. Preços/CSV, critérios finais de lotes/FEFO, backup/restauro detalhado, relógio offline e limites numéricos de segunda aprovação permanecem pendentes para as capacidades dependentes.


## O. Reconciliação actual das decisões e gates — 2026-11-01

Esta secção prevalece sobre formulações históricas contraditórias das secções anteriores. As secções antigas são mantidas como histórico de como as decisões evoluíram.

### O.1 Fechado documentalmente — não reabrir sem nova evidência/decisão

- Arquitectura-base Android nativo/Kotlin/Jetpack Compose/SQLite/Room aprovada em 2026-10-25.
- Decisões operacionais A–D fechadas documentalmente em 2026-10-26, nos limites de `decisoes-operacionais-fecho-a-d.md`.
- Unidades, precisão, apresentações e conversões consolidadas no modelo lógico e na política correspondente, integrados na `main`.
- Direcção funcional geral aceite para saldo negativo, lotes/validade/FEFO, conferência por corte e delta, compensação de movimentos confirmados e backup/restauro local/offline.

### O.2 Pendências reais antes/dependentes do modelo físico

1. Matriz detalhada de permissões por acção e autoridade para as transições da conferência; autoaprovação desactivada por omissão.
2. Produtos que exigem lote obrigatório, limiares de alerta, excepções para lote vencido e granularidade operacional por produto/setor/lote.
3. Reversões com movimentos posteriores dependentes, autoridade para fechar investigação e efeitos detalhados; reversão parcial bloqueada por omissão.
4. Ordenação temporal, fuso horário e reconciliação de eventos em operação offline.
5. Correcção cadastral: campos editáveis, duplicados, alteração de unidade-base, desactivação e permissões.
6. Contrato detalhado de backup/restauro.
7. Relatórios: filtros, campos, permissões e destino. Preços/moeda e CSV permanecem adiados; PDF/gráficos básicos permanecem no âmbito preliminar.
8. Excepções reais à precisão máxima funcional de três casas decimais.
9. Esquema físico Room/SQLite: entidades/tabelas finais, tipos e codificação decimal, constraints, índices, relações, transacções, migrações e eventuais projecções/cache reconciliáveis.
10. Critérios finais, plano de testes, execução e homologação.

### O.3 Próxima sequência obrigatória

1. Fechar documentalmente os contratos pendentes que alteram a granularidade/identidade dos dados (lotes, conferência, reversões dependentes, correcção de produtos e tempo offline), sem inventar regras de negócio.
2. Produzir o esquema físico Room/SQLite proposto e uma matriz de rastreabilidade requisito → entidade → relação/constraint → transacção → teste.
3. Fazer revisão independente e reconciliar o modelo com o código já existente nas branches, sem presumir que está integrado na `main`.
4. Submeter o modelo físico a aprovação própria antes de alterar entidades Room ou migrações.

A documentação desta secção não autoriza implementação, testes, APK ou release. A arquitectura-base e o modelo conceptual A–D não devem ser reabertos apenas porque existem textos históricos anteriores.


### O.4 Fecho técnico E–M — 2026-11-01

Por delegação expressa do Product Owner ao Coordenador Técnico Principal, os contratos operacionais e parâmetros técnicos E–M foram fechados como baseline documental da V1.0 em [Fecho técnico das decisões operacionais E–M](decisoes-operacionais-fecho-e-m.md). Esta decisão substitui, para a baseline de modelagem, as listas históricas que ainda apresentavam estes temas como decisões inteiramente abertas.

**Fechado como baseline:** rastreio configurável e obrigatório por produto quando activado; validade inclusiva e bloqueio padrão de saída de lote vencido sem override genérico; FEFO apenas como sugestão; conferência com corte imutável, estados persistidos mínimos e sem reabertura de sessão fechada; divergências resolvidas antes do encerramento; reversão integral idempotente e revisão controlada de dependências; ordenação local offline por sequência persistida, com UTC e detecção de anomalias de relógio; correcção cadastral sem reescrever histórico e sem apagar produtos com movimentos; relatórios operacionais PDF sem custos/CSV; precisão máxima de três casas; plano de rastreabilidade e testes.

**Capacidades deliberadamente bloqueadas até contrato específico:** limites numéricos de segunda aprovação e alertas; excepções a lote vencido; reversão parcial; cifragem/recuperação de chave e formato final de backup; sincronização/restauro multi-dispositivo; precisão superior a três casas; encerramento de conferência com divergência não resolvida; custos, preços, margens e CSV.

O backup manual local, snapshot consistente, staging, verificação SHA-256/integridade e rollback são requisitos de segurança definidos; a implementação permanece bloqueada até fechar cifragem e recuperação de chave. Nenhuma pendência bloqueada pode ser implicitamente activada.

**Próxima sequência:** (1) produzir o esquema físico Room/SQLite candidato; (2) mapear requisito → entidade → relação/constraint → transacção → teste; (3) comparar o candidato com código nas branches e rever migrações; (4) efectuar revisão integrada única; (5) submeter o modelo físico à aprovação formal própria. Não alterar entidades Room, migrações ou código antes desse gate.

Este fecho é documental. Não declara testes executados, build, APK, integração em main ou homologação.