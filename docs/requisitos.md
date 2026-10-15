# Requisitos — versão documental inicial

**Estado:** consolidação preliminar sujeita à aprovação do proprietário.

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
- **Política de saldo negativo registada documentalmente:** saídas/vendas e ocorrências efetivas de perda, extravio ou desperdício podem produzir saldo negativo com alerta e rastreabilidade; transferências normais exigem saldo suficiente na origem. A saída e entrada de uma transferência são atómicas. A contagem física não ajusta automaticamente o saldo. Ver `politicas-estoque-negativo-e-reversoes.md`. A regra base está selecionada documentalmente. Os contratos operacionais e critérios de teste continuam sujeitos à consolidação arquitetural e aprovação do pacote; não representa implementação.
- Conferência e inventário registam diferenças sem ajuste silencioso. Ajuste exige permissão, justificação e auditoria.
- A política proposta de unidade-base/precisão, o tratamento de lotes, as correções/exclusões e as regras de estoque inicial precisam de consolidação e aprovação antes do modelo de dados.

## Não funcionais
- APK Android real; funções essenciais 100% offline, sem dependência obrigatória de internet para a operação normal; dados persistentes no dispositivo.
- Interface responsiva para smartphone, acessível e de baixo atrito.
- Separação entre UI, domínio e dados; validação, erros tratados e testes.
- Operações críticas transacionais; migrações versionadas do armazenamento local, conforme a tecnologia que vier a ser aprovada.
- Credenciais armazenadas com derivação de chave e sal, nunca em texto simples.
- Backup/restauração seguros, com proteção contra substituição de dados válidos por cópia inválida.
- Sem dados reais, palavras-passe ou ficheiro de base operacional no GitHub.

## Decisões técnicas registadas e pendentes

- **Registado na arquitetura técnica:** aplicação Android nativa com Kotlin + Jetpack Compose.
- **Recomendação técnica registada, validação pendente:** `minSdk = 26`; a compatibilidade efetiva depende das dependências, compilação e testes.
- **Propostas ainda não definitivamente aprovadas:** SQLite como armazenamento local, Room como camada de persistência e restantes bibliotecas de apoio, conforme a matriz em `docs/arquitetura-tecnica.md`.
- **Pendentes de decisão funcional/técnica:** papéis e permissões finais (incluindo autoaprovação condicional); granularidade de lotes e setores; limites de ajuste e dupla aprovação; limiar de alerta de validade; equipamentos e âmbito do scanner; política de backup/restauro; migrações; proteção/exportação de relatórios; critérios de teste e aceitação; necessidade de preços no cadastro de produtos. A direção geral do corte temporal, da regularização pelo delta sobre o saldo corrente e do encerramento com pendências foi aceite documentalmente; detalhes operacionais e aprovação do pacote arquitetural continuam pendentes.
- A política de quantidades decimais, unidades, arredondamento, cancelamentos, alterações/exclusões e estoque inicial deverá ser definida antes de aprovar o modelo de dados.

- **Estoque negativo — regra base e direção funcional do alerta aceites documentalmente:** saídas/vendas e ocorrências efetivas de perda, extravio ou desperdício podem produzir saldo negativo com alerta e rastreabilidade; o produto/local afetado permanece destacado e a pendência continua rastreável até ação explícita, justificada e auditável de utilizador autorizado. Operações não relacionadas continuam sujeitas aos controlos próprios; transferências normais exigem saldo suficiente na origem. Entrada posterior ou saldo positivo não encerra a pendência. Contagem não ajusta automaticamente o saldo. A matriz de permissões e os critérios operacionais de análise/encerramento continuam pendentes; não há implementação comprovada. Ver [políticas de estoque negativo, cancelamentos e reversões](politicas-estoque-negativo-e-reversoes.md) e [contrato do alerta e reconciliação](contrato-alerta-saldo-negativo-e-reconciliacao.md).
- **Movimentos confirmados:** a direção funcional aceite prevê cancelamento apenas antes da confirmação, correção posterior por evento compensatório auditável, reversão integral autorizada sem dependências relevantes e reversão de transferência atómica; reversão parcial não fica ativa por omissão. Movimentos posteriores afetados ou conferência encerrada exigem revisão controlada. Continuam pendentes o procedimento operacional, a matriz de permissões, os efeitos por lote/conferência e os critérios finais; não há implementação ou testes.
- **Conferência diária e lotes:** consultar também [fluxos funcionais e critérios propostos](fluxos-e-criterios-propostos.md); os fluxos e testes aí descritos continuam por aprovar e executar.

Nenhuma proposta pendente deve ser tomada como aprovação tácita. Este documento descreve requisitos preliminares; não prova que qualquer funcionalidade esteja implementada, testada ou homologada.


## Resolução prática de divergências de inventário — proposta selecionada

Quando a quantidade física não coincidir com o saldo esperado, o sistema deve apresentar claramente **esperado, contado e diferença**. A contagem não altera o saldo. Para reduzir burocracia no trabalho diário, deve ser possível rever a diferença e, quando confirmada por utilizador autorizado, executar uma ação separada de **Regularizar stock**, com motivo curto selecionável e auditoria. Não exigir texto longo em todos os casos; permitir “motivo não identificado” sem inventar uma causa e manter a investigação aberta quando necessário.

Exemplo: esperado 11, físico 13, diferença +2. Após validação e autorização do ajuste +2, o saldo reconhecido passa a 13; só então a transferência normal de 13 pode ser confirmada, se o saldo continuar suficiente. Sem ajuste autorizado, a transferência normal de 13 é rejeitada sem movimento parcial. A transferência deve debitar a origem e creditar o destino numa única operação atómica.

A interface pode manter a contagem e a ação de regularização próximas no mesmo fluxo, mas nunca criar o ajuste automaticamente ao submeter a contagem. Permissões, motivos definitivos, exigência de segunda aprovação e reversões permanecem pendentes. A direção geral do corte temporal e dos movimentos posteriores foi aceite documentalmente: manter o esperado histórico no corte e, se a diferença for validada e o ajuste autorizado, aplicar o delta ao saldo corrente após revalidar os movimentos posteriores. Se a sequência temporal ou o delta não forem fiáveis, bloquear a regularização automática e encaminhar para revisão. A regra não está implementada, testada ou homologada; ver a política de ciclo de vida da conferência diária. Ver também a política proposta de resolução de divergências.

## Regra proposta — unidade-base e precisão
Cada produto deve apresentar uma unidade-base explícita. Quantidades de itens contáveis são inteiras; unidades mensuráveis admitem até três casas decimais. Precisão excedente deve ser rejeitada com mensagem clara, sem arredondamento silencioso. Conversões de embalagens só são permitidas quando configuradas e validadas para o produto. A regra é proposta documental, sujeita à aprovação da arquitetura; não determina o esquema físico. Ver [política de unidades e precisão](politica-unidades-e-precisao.md).

## Ajustes, cancelamentos e reversões — referência normativa proposta
Cancelar um rascunho não cria movimento. Após confirmação, movimentos e ajustes não podem ser apagados ou alterados silenciosamente; correções devem preservar ligação ao original, motivo, responsável e instante. A contagem não altera saldo automaticamente. Ajustes autorizados são eventos separados, ligados à conferência; transferências continuam atómicas e exigem saldo suficiente na origem. Reversões com movimentos dependentes exigem revisão controlada. A política detalhada continua proposta e não implementada: [política de ajustes, cancelamentos e reversões](politica-ajustes-cancelamentos-reversoes.md).


## 11. Aditamento de estado dos requisitos — 13 de outubro de 2026

O proprietário aceitou as direções gerais de engenharia registadas em `docs/decisoes-pendentes.md`, secção M. Este aditamento clarifica o estado dos requisitos e prevalece sobre formulações anteriores que descrevam essas direções gerais como ainda sem resposta.

**Direções aceites documentalmente:** unidades/precisão inicial (com exceções reais a identificar); lotes configuráveis por produto, FEFO como sugestão, bloqueio padrão de saída/venda normal de lote vencido e alertas configuráveis; menor privilégio sem autoaprovação presumida; cancelamento pré-confirmação e reversão compensatória após persistência; conferência com corte explícito e regularização separada sobre saldo corrente; política diferenciada de saldo negativo; leitor físico como caminho inicial e câmara opcional; PDF/gráficos básicos no âmbito preliminar; preços/moeda e CSV adiados; backup/restauro local/offline com contrato detalhado antes da implementação.

**Continuam pendentes:** matriz operacional final de permissões; ciclo de fecho/reabertura da conferência; regras de divergências não resolvidas; produtos que exigem lote obrigatório e exceções de produto vencido; movimentos dependentes e autoridade de fecho da investigação; granularidade por setor/produto/lote; filtros/permissões/destino de relatórios; formato/proteção/destino/retenção do backup; exceções reais de precisão superior; e aprovação da arquitetura técnica.

**Estado:** requisitos ainda em consolidação preliminar; esta aceitação não significa implementação, teste, homologação ou autorização para criar modelo/base física ou código.
