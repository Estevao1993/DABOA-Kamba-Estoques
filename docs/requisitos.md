# Requisitos — versão documental inicial

**Estado:** requisitos funcionais em consolidação preliminar, sujeitos à aprovação do proprietário. A arquitetura-base tecnológica (Android nativo, Kotlin, Jetpack Compose e persistência local offline com SQLite/Room) foi aprovada em 25/10/2026; essa aprovação não equivale à aprovação integral dos requisitos funcionais, do modelo físico, da implementação, dos testes ou da homologação.

## Funcionais
- Autenticação local, utilizadores com papéis/permissões, mudança de palavra-passe e saída segura.
- Dashboard com produtos, estoque, estoque baixo, vencidos e movimentações do dia.
- Cadastro e pesquisa de categorias, setores e produtos (código interno, código de barras, nome, categoria, unidade, estoque mínimo e observações). **Preços aparecem apenas como ponto a confirmar**: não devem ser tratados como requisito aprovado enquanto o proprietário não confirmar se são necessários no âmbito V1.0.
- **Correção de cadastro:** prever edição controlada de dados de produtos inseridos com erro, validação de identificadores duplicados e preservação do histórico. Alterações sensíveis (especialmente unidade de medida), desativação e eliminação continuam sujeitas a regras e permissões a aprovar; a edição não pode alterar movimentos ou saldo silenciosamente. Ver o fluxo candidato em [fluxos funcionais e critérios propostos](fluxos-e-criterios-propostos.md), ainda não aprovado.
- Estoque inicial com quantidade, data e responsável.
- Entradas e saídas com produto, setor, quantidade, motivo, data e responsável.
- Transferências entre setores; perdas, extravios e desperdícios com classificação, motivo e registo.
- Lotes, fabricação, validade e alertas normal/próximo do vencimento/vencido.
- Inventário e conferência diária com esperado, físico, diferença, observação, estado e histórico.
- Consultas geral, por setor, categoria, código e código de barras; scanner para consulta, entrada, saída e inventário.
- Relatórios de estoque e operações, incluindo conferência e validade, exportáveis em PDF.
- Gráficos de entradas, saídas, transferências, perdas, desperdícios, movimentação e estoque por categoria.
- Auditoria com utilizador, ação, módulo, data e hora.
- Backup e restauração local com verificação de integridade; configurações.

## Regras de estoque
Por produto e setor, no período e com corte temporal definido:

**Esperado = Inicial + Entradas + Transferências recebidas − Transferências enviadas − Saídas − Perdas − Extravios − Desperdícios ± Ajustes autorizados.**

**Diferença = Físico − Esperado.** Zero = conforme; negativo = falta; positivo = sobra.

- Categorias de saída devem impedir dupla contagem entre saída, perda, extravio e desperdício.
- **Política de saldo negativo registada documentalmente:** saídas/vendas e ocorrências efetivas de perda, extravio ou desperdício podem produzir saldo negativo com alerta e rastreabilidade; transferências normais exigem saldo suficiente na origem. A saída e entrada de uma transferência são atómicas. A contagem física não ajusta automaticamente o saldo. Ver `politicas-estoque-negativo-e-reversoes.md`. Esta política ainda precisa de alinhamento na arquitetura consolidada e de critérios/testes aprovados; não representa implementação.
- Conferência e inventário registam diferenças sem ajuste silencioso. Ajuste exige permissão, justificação e auditoria.
- A política proposta de unidade-base/precisão, o tratamento de lotes, as correções/exclusões e as regras de estoque inicial precisam de consolidação e aprovação antes do modelo de dados.

## Não funcionais
- APK Android real; funções essenciais 100% offline, sem dependência obrigatória de internet para a operação normal; dados persistentes no dispositivo.
- Interface responsiva para smartphone, acessível e de baixo atrito.
- Separação entre UI, domínio e dados; validação, erros tratados e testes.
- Operações críticas transacionais; migrações versionadas do armazenamento local SQLite/Room, cuja base tecnológica foi aprovada; a estratégia e o esquema de migrações continuam por definir e rever.
- Credenciais armazenadas com derivação de chave e sal, nunca em texto simples.
- Backup/restauração seguros, com proteção contra substituição de dados válidos por cópia inválida.
- Sem dados reais, palavras-passe ou ficheiro de base operacional no GitHub.

## Decisões técnicas registadas e pendentes

- **Registado na arquitetura técnica:** aplicação Android nativa com Kotlin + Jetpack Compose.
- **Recomendação técnica registada, validação pendente:** `minSdk = 26`; a compatibilidade efetiva depende das dependências, compilação e testes.
- **Aprovado na arquitetura-base em 25/10/2026:** SQLite como armazenamento local offline e Room como camada de persistência Android. **Ainda pendentes:** modelo físico final, entidades/relações, constraints, índices, migrações, transações detalhadas e validação das restantes bibliotecas de apoio, conforme a matriz em `docs/arquitetura-tecnica.md`.
- **Pendentes de decisão funcional/técnica:** papéis e permissões finais (incluindo autoaprovação condicional); granularidade de lotes e setores; limites de ajuste e dupla aprovação; limiar de alerta de validade; equipamentos e âmbito do scanner; política de backup/restauro; migrações; proteção/exportação de relatórios; critérios de teste e aceitação; necessidade de preços no cadastro de produtos. O corte temporal e o ciclo da conferência têm política proposta específica, mas aguardam aprovação no gate da arquitetura e futura validação.
- A política de quantidades decimais, unidades, arredondamento, cancelamentos, alterações/exclusões e estoque inicial deverá ser definida antes de aprovar o modelo de dados.

- **Estoque negativo — regra base registada e tratamento do alerta em revisão:** saídas/vendas e ocorrências efetivas de perda, extravio ou desperdício podem produzir saldo negativo com alerta e rastreabilidade; a preferência operacional é destacar o produto no painel até a divergência ser analisada, sem bloquear operações não relacionadas. Transferências normais exigem saldo suficiente na origem. A contagem não ajusta automaticamente o saldo. A regra de apresentação/fecho do alerta ainda não é aprovação funcional definitiva; permissões, critérios finais e testes continuam pendentes; não há implementação comprovada. Ver [políticas de estoque negativo, cancelamentos e reversões](politicas-estoque-negativo-e-reversoes.md).
- **Movimentos confirmados:** a política de cancelamento/reversão ainda precisa de aprovação, incluindo tratamento de movimentos dependentes e transferências. A proposta recomenda não apagar silenciosamente o histórico, mas isso não substitui a definição formal das regras e permissões.
- **Conferência diária e lotes:** consultar também [fluxos funcionais e critérios propostos](fluxos-e-criterios-propostos.md); os fluxos e testes aí descritos continuam por aprovar e executar.

Nenhuma proposta pendente deve ser tomada como aprovação tácita. Este documento descreve requisitos preliminares; não prova que qualquer funcionalidade esteja implementada, testada ou homologada.


## Resolução prática de divergências de inventário — proposta selecionada

Quando a quantidade física não coincidir com o saldo esperado, o sistema deve apresentar claramente **esperado, contado e diferença**. A contagem não altera o saldo. Para reduzir burocracia no trabalho diário, deve ser possível rever a diferença e, quando confirmada por utilizador autorizado, executar uma ação separada de **Regularizar stock**, com motivo curto selecionável e auditoria. Não exigir texto longo em todos os casos; permitir “motivo não identificado” sem inventar uma causa e manter a investigação aberta quando necessário.

Exemplo: esperado 11, físico 13, diferença +2. Após validação e autorização do ajuste +2, o saldo reconhecido passa a 13; só então a transferência normal de 13 pode ser confirmada, se o saldo continuar suficiente. Sem ajuste autorizado, a transferência normal de 13 é rejeitada sem movimento parcial. A transferência deve debitar a origem e creditar o destino numa única operação atómica.

A interface pode manter a contagem e a ação de regularização próximas no mesmo fluxo, mas nunca criar o ajuste automaticamente ao submeter a contagem. Permissões, motivos definitivos, exigência de segunda aprovação e reversões permanecem pendentes. O tratamento do corte temporal e dos movimentos posteriores está descrito na política de ciclo de vida da conferência diária; aguarda aprovação arquitetural e não está implementado, testado ou homologado. Ver também a política proposta de resolução de divergências.

## Regra proposta — unidade-base e precisão
Cada produto deve apresentar uma unidade-base explícita. Quantidades de itens contáveis são inteiras; unidades mensuráveis admitem até três casas decimais. Precisão excedente deve ser rejeitada com mensagem clara, sem arredondamento silencioso. Conversões de embalagens só são permitidas quando configuradas e validadas para o produto. A regra é proposta documental, sujeita à aprovação da arquitetura; não determina o esquema físico. Ver [política de unidades e precisão](politica-unidades-e-precisao.md).

## Ajustes, cancelamentos e reversões — referência normativa proposta
Cancelar um rascunho não cria movimento. Após confirmação, movimentos e ajustes não podem ser apagados ou alterados silenciosamente; correções devem preservar ligação ao original, motivo, responsável e instante. A contagem não altera saldo automaticamente. Ajustes autorizados são eventos separados, ligados à conferência; transferências continuam atómicas e exigem saldo suficiente na origem. Reversões com movimentos dependentes exigem revisão controlada. A política detalhada continua proposta e não implementada: [política de ajustes, cancelamentos e reversões](politica-ajustes-cancelamentos-reversoes.md).


## 11. Aditamento de estado dos requisitos — 13 de outubro de 2026

O proprietário aceitou as direções gerais de engenharia registadas em `docs/decisoes-pendentes.md`, secção M. Este aditamento clarifica o estado dos requisitos e prevalece sobre formulações anteriores que descrevam essas direções gerais como ainda sem resposta.

**Direções aceites documentalmente:** unidades/precisão inicial (com exceções reais a identificar); lotes configuráveis por produto, FEFO como sugestão, bloqueio padrão de saída/venda normal de lote vencido e alertas configuráveis; menor privilégio sem autoaprovação presumida; cancelamento pré-confirmação e reversão compensatória após persistência; conferência com corte explícito e regularização separada sobre saldo corrente; política diferenciada de saldo negativo; leitor físico como caminho inicial e câmara opcional; PDF/gráficos básicos no âmbito preliminar; preços/moeda e CSV adiados; backup/restauro local/offline com contrato detalhado antes da implementação.

**Continuam pendentes:** matriz operacional final de permissões; ciclo de fecho/reabertura da conferência; regras de divergências não resolvidas; produtos que exigem lote obrigatório e exceções de produto vencido; movimentos dependentes e autoridade de fecho da investigação; granularidade por setor/produto/lote; filtros/permissões/destino de relatórios; formato/proteção/destino/retenção do backup; exceções reais de precisão superior; e aprovação da arquitetura técnica.

**Estado:** requisitos ainda em consolidação preliminar; esta aceitação não significa implementação, teste, homologação ou autorização para criar modelo/base física ou código.


## Reconciliação normativa dos requisitos — 2026-11-01

Este aditamento prevalece sobre frases anteriores que ainda descrevam como não decididas direcções entretanto aceites. O âmbito funcional continua preliminar e não equivale a implementação ou homologação.

- **Unidades e conversões:** direcção consolidada: unidade-base explícita por produto; inteiros para contáveis; até três casas decimais para mensuráveis; conversões explícitas, exactas, directas e versionadas. Precisão excedente é rejeitada sem arredondamento silencioso. Ver política e modelo lógico correspondentes.
- **Saldo negativo:** regra diferenciada documentalmente seleccionada; saídas e ocorrências reais de perda/extravio/desperdício podem gerar saldo negativo com alerta; transferências normais exigem saldo suficiente; a contagem não ajusta saldo.
- **Movimentos:** cancelamento antes da confirmação; depois da confirmação, compensação auditável ligada ao original; transferências e reversões de transferência atómicas; dependências vão para revisão controlada; reversão parcial desactivada por omissão.
- **Conferência:** corte explícito, resultado separado do estado, contagem sem ajuste automático; regularização separada, autorizada e justificada, após revalidar movimentos posteriores e aplicar o delta ao saldo corrente.
- **Lotes/validade:** rastreio configurável por produto; FEFO é sugestão; bloqueio padrão de saída/venda normal de lote vencido; alertas configuráveis e excepções explícitas/autorizadas/auditáveis.
- **Permissões:** padrão mínimo A–D definido; poderes críticos explícitos; autoaprovação não activa por omissão.
- **Divergências:** contagem, investigação/validação e ajuste são eventos distintos; a regularização não é automática.

**Pendências que permanecem:** matriz detalhada por acção e autoridade de fecho/reabertura; produtos com lote obrigatório e prazos de alerta; excepções de lote vencido; reversões com dependências; relógio offline; campos e regras de correcção de produtos; contrato de backup/restauro; filtros/permissões/destino dos relatórios; excepções reais de precisão; aprovação do esquema físico e testes.

Room/SQLite como tecnologia-base foi aprovado em 2026-10-25. O esquema físico global continua por modelar e aprovar. Estes requisitos não provam que as funcionalidades estejam implementadas, testadas ou homologadas.
