# Auditoria cruzada de coerência documental — DABOA Kamba Estoques v1.0\n\n> **REGISTO HISTÓRICO — 13-10-2026.** Esta auditoria é uma fotografia documental da data indicada e foi parcialmente supersedida pelas decisões aprovadas em 10-12-2026. Não utilizar as pendências históricas aqui descritas como estado atual. A referência vigente é `docs/decisoes-operacionais-tecnicas-v1.0.md`, seguida de `docs/decisoes-pendentes.md` para o trabalho ainda aberto. O histórico é preservado para rastreabilidade.

**Data da inspeção:** 13 de outubro de 2026  
**Estado:** revisão documental preliminar concluída; não é aprovação da arquitetura nem homologação do produto.  
**Âmbito inspecionado:** README, visão geral, requisitos, módulos, proposta de banco de dados, arquitetura técnica, registo de decisões pendentes, roadmap e identidade institucional.  
**Método:** leitura dos conteúdos presentes na branch principal e confronto de decisões, invariantes, estados de aprovação, dependências e limites de autorização.

## 1. Resultado executivo

- **Contradições críticas confirmadas nesta leitura:** nenhuma identificada.
- **Pontos que exigem alinhamento antes de fechar a arquitetura:** identificados abaixo.
- **Decisões de produto ainda abertas:** continuam abertas; esta auditoria não as decide.
- **Implementação, base física e homologação:** não avaliadas nem autorizadas por este documento.

A ausência de contradições críticas nesta inspeção documental não significa que os requisitos estejam completos, que a arquitetura esteja aprovada ou que a aplicação exista/funcione.

## 2. Coerências confirmadas por inspeção documental

1. **Plataforma:** os documentos convergem em Android nativo, Kotlin e Jetpack Compose. Kotlin e Compose aparecem como decisões registadas; as restantes bibliotecas continuam propostas.
2. **Operação offline:** README, visão, requisitos e arquitetura afirmam que as funções essenciais não devem depender de internet, servidor ou nuvem.
3. **Armazenamento:** README, visão, arquitetura e proposta de banco de dados não apresentam SQLite/Room como aprovados definitivamente. A criação do esquema físico permanece bloqueada até às aprovações necessárias.
4. **Integridade do estoque:** a transferência é descrita como atómica; o inventário/conferência não pode alterar silenciosamente o estoque; os ajustes exigem autorização e rastreabilidade.
5. **Scanner:** os documentos tratam a leitura como captura sujeita a validação/confirmação, não como autorização para registar automaticamente uma movimentação.
6. **Preços e CSV:** ambos permanecem pendentes de confirmação do proprietário; não devem ser tratados como requisitos aprovados.
7. **Identidade visual:** logo, slogan, paleta, tipografia e mensagens institucionais permanecem sujeitos à revisão e aprovação do proprietário.
8. **Estado do produto:** os documentos distinguem planeamento documental de implementação, testes e homologação; não apresentam o conteúdo do roadmap como prova de execução.

## 3. Achados que precisam de tratamento

### A-01 — Política de saldo negativo com força normativa desigual — achado histórico parcialmente supersedido

**Severidade original:** alta. **Estado atual:** a política base já foi selecionada documentalmente sob delegação explícita do proprietário e a direção funcional do alerta foi aceite. O texto original abaixo regista o problema observado numa versão anterior e não deve ser lido como estado atual da decisão.

A inconsistência histórica dizia respeito a formulações que tratavam a regra como pendente em alguns documentos e selecionada noutros. A política vigente está descrita em `docs/politicas-estoque-negativo-e-reversoes.md`: operações reais de saída/perda/extravio/desperdício podem produzir saldo negativo com alerta e rastreabilidade; transferências normais exigem saldo suficiente; contagem não ajusta automaticamente o saldo; a pendência não desaparece por entrada posterior.

**Tratamento atual:** alinhar a linguagem residual e os critérios de teste à decisão registada, sem reabrir a política base. Permissões, detalhes de encerramento e testes continuam pendentes. A atualização de 14 de outubro de 2026 e o contrato `docs/contrato-alerta-saldo-negativo-e-reconciliacao.md` passam a ser as referências de acompanhamento para este ponto.

### A-02 — Conferência diária: direção geral aceite; detalhe operacional ainda pendente

**Severidade original:** alta. **Estado atual:** parcialmente tratado documentalmente, sem aprovação arquitetural nem implementação.

A direção geral foi aceite: corte temporal explícito e preservado; esperado histórico não é alterado por movimentos posteriores; contagem não ajusta saldo; delta validado é aplicado ao saldo corrente após revalidar movimentos posteriores; se a sequência temporal ou o delta não forem fiáveis, bloqueia-se a regularização automática; a conferência pode terminar como **Encerrada com pendências**, sem encerrar automaticamente a investigação.

**Questões ainda por resolver:** matriz final de permissões por ação; condições/limites da autoaprovação condicionada; segunda aprovação baseada no risco; granularidade por setor/produto/lote; reabertura detalhada; ordem de eventos e tratamento de relógio/fuso horário em operação offline; critérios de teste finais.

**Tratamento atual:** consultar `docs/politica-ciclo-vida-conferencia-diaria.md` e `docs/contrato-alerta-saldo-negativo-e-reconciliacao.md`. A modelagem continua bloqueada até ao gate arquitetural próprio.

### A-03 — Granularidade do saldo e dos lotes — direção geral aceite, detalhe pendente

**Severidade original:** alta. **Estado atual:** parcialmente tratado documentalmente; não há aprovação do modelo de dados nem implementação.

- A direção aceite é rastreabilidade configurável por produto; FEFO como sugestão, sem seleção silenciosa; bloqueio padrão de saída/venda normal de lote vencido.
- A lista de produtos sujeitos a lote obrigatório, a validade desconhecida, a antecedência/limiares de alerta, as exceções e a granularidade final de contagem por produto/setor/lote continuam pendentes.
- A proposta de banco de dados permanece conceptual e não aprova saldos/tabelas físicas por lote.

**Risco residual:** se a lista de produtos obrigados a lote e a regra de transição para produtos com histórico não forem definidas, movimentos, contagens e relatórios podem interpretar quantidades de forma incompatível.

**Tratamento atual:** preservar a direção já aceite; antes do gate arquitetural, definir os detalhes de produto que alteram os requisitos. A modelagem de dados deve continuar bloqueada até à aprovação arquitetural e à autorização própria.

### A-04 — Backup/restauro previsto cedo no roadmap, mas dependências ainda abertas

**Severidade:** média — alinhar planeamento antes da implementação da Fase 1.

- O roadmap inclui backup/restauro na Fase 1 — Fundação.
- Arquitetura e registo de decisões mantêm destino, proteção/cifragem, retenção, restauração de cópias antigas e recuperação de falhas como pendentes.
- O documento de banco de dados ainda não define tecnologia nem esquema definitivos.

**Risco:** implementar backup antes de estabilizar o formato persistido, as regras de integridade e a recuperação pode criar retrabalho ou uma falsa garantia de segurança.

**Tratamento recomendado:** manter a necessidade de backup no âmbito, mas tratar a implementação como dependente de contrato de dados, integridade, versionamento e política de restauração aprovados.

### A-05 — Critérios de aceitação ainda não são verificáveis o suficiente

**Severidade:** média — resolver antes da homologação de cada fluxo.

A arquitetura enumera categorias adequadas de testes, mas ambiente, dispositivos, valores-limite, evidências e responsáveis pela aceitação continuam pendentes.

**Tratamento recomendado:** para cada fluxo crítico, registar pré-condições, ação, resultado esperado, invariantes, cenário de falha e evidência verificável. Dar prioridade a transferência atómica, concorrência, persistência após reinício, conferência sem ajuste automático, permissões e restauração segura.

## 4. Decisões que não devem ser presumidas

Continuam dependentes de confirmação do proprietário, entre outras:

- preços no cadastro;
- leitores físicos prioritários e leitura por câmara;
- perfis e permissões;
- unidades e quantidades fracionárias;
- detalhes operacionais do alerta de saldo negativo, permissões e critérios de encerramento (a política base já está selecionada documentalmente);
- aplicabilidade de lotes e antecedência dos alertas;
- corte, fecho e reabertura da conferência diária;
- destino e proteção de backup/restauro;
- anulação/correção por reversão auditada;
- identidade visual e conteúdo institucional;
- versão mínima Android e canais de distribuição;
- inclusão de CSV.

A recomendação técnica não substitui a decisão do proprietário. O silêncio, a documentação ou um commit não equivalem a aprovação.

## 5. Sequência de trabalho recomendada

1. Obter as decisões prioritárias do proprietário sem inferir respostas.
2. Resolver A-01 e elaborar o fluxo da conferência diária (A-02).
3. Definir a regra funcional de lotes/saldos (A-03).
4. Ajustar o planeamento de backup às dependências reais (A-04).
5. Converter os testes críticos em critérios verificáveis (A-05).
6. Atualizar os documentos afetados e repetir a leitura cruzada.
7. Apresentar a arquitetura consolidada ao proprietário para aprovação explícita.
8. Só depois da aprovação, iniciar a modelagem documental de dados.
9. Manter base física e código sujeitos a autorização própria.

## 6. Limites desta auditoria

Esta auditoria é documental e estática. Não executou código, não compilou APK, não testou dispositivos, não validou desempenho ou persistência real e não homologa funcionalidades. Não autoriza código, esquema físico, telas finais ou alteração de decisões de produto.

**Conclusão da auditoria inicial (histórica):** a documentação estava relativamente coerente quanto ao âmbito e invariantes, mas apresentava achados A-01 a A-05. O estado desses achados foi atualizado em aditamentos posteriores; as conclusões antigas abaixo devem ser lidas como registo histórico, não como estado atual. A arquitetura permanece não aprovada.


## 7. Aditamento de acompanhamento — 13 de outubro de 2026

**Documentos adicionais inspecionados:** `docs/fluxos-e-criterios-propostos.md` e `docs/politicas-estoque-negativo-e-reversoes.md`, além da versão atualizada de `docs/requisitos.md`.

Este aditamento complementa a inspeção anterior; não substitui as conclusões nem transforma propostas em decisões aprovadas.

### Estado dos achados após a leitura adicional

- **A-01 — Saldo negativo e reversões: registo histórico supersedido.** A afirmação antiga de que não existia decisão do proprietário foi supersedida pela decisão documental da política base diferenciada por operação e pela aceitação da direção funcional do alerta em 14 de outubro de 2026. O achado está parcialmente tratado; permissões, regras completas de reversão e testes continuam pendentes.
- **A-02 — Conferência diária: registo histórico supersedido em parte.** A direção geral do corte temporal, preservação do esperado, revalidação de movimentos posteriores, aplicação do delta ao saldo corrente e possibilidade de encerramento com pendências foi aceite documentalmente. Permissões, reabertura detalhada, granularidade, relógio offline e testes continuam pendentes.
- **A-03 — Lotes e granularidade do saldo: direção geral aceite; detalhes abertos.** A direção aceite é rastreabilidade configurável por produto, FEFO como sugestão e bloqueio padrão de saída/venda normal de lote vencido. A lista de produtos obrigados a lote, limiares de alerta, validade desconhecida e critérios de exceção continuam pendentes.
- **A-04 — Backup/restauro: permanece aberto.** A leitura adicional não resolve destino, proteção, retenção, compatibilidade de versões ou política de recuperação. A implementação deve continuar dependente dos contratos de persistência e integridade aprovados.
- **A-05 — Critérios de aceitação: melhor estruturados, ainda não aprovados nem executados.** Os documentos agora incluem cenários propostos T-01 a T-09 e NEG/REV, com resultados esperados e evidências. Ainda é necessário aprovar as políticas subjacentes, fechar pré-condições e valores de teste e executar os testes numa fase autorizada.

### Conclusão atualizada

A documentação ganhou detalhe operacional para conferência diária, lotes, saldo negativo, cancelamentos/reversões e testes. **Não há base para fechar A-01 a A-05 neste momento.** A-01, A-02 e A-03 estão mais explícitos; A-04 continua dependente de decisões e contratos; A-05 tem modelos de teste, mas não evidência de execução. A arquitetura continua em elaboração e aguarda revisão/aprovação explícita do proprietário.

**Limites mantidos:** esta é uma atualização de auditoria documental estática. Não foram executados código ou testes, não foi criada base física nem APK, e não se autoriza implementação ou homologação.


## 8. Acompanhamento — aprofundamento do corte da conferência diária

**Documento revisto:** `docs/fluxos-e-criterios-propostos.md`.

Foi acrescentada uma comparação documental de três modelos possíveis para o corte temporal da conferência: corte na abertura, corte no início da contagem e corte escolhido explicitamente. Incluiu-se um exemplo numérico (saldo esperado de 100, saída de 5 durante a contagem e contagem física de 95) para demonstrar que diferentes políticas podem produzir resultados diferentes.

- **A-02 — estado histórico supersedido em parte:** a direção de corte explícito foi posteriormente aceite documentalmente. Permanecem por especificar movimentos retroativos/atrasados, rascunhos, permissões, reabertura e tratamento temporal offline; consultar os aditamentos de 14 de outubro de 2026.
- **Integridade:** o documento continua a afirmar que a conferência não altera automaticamente o estoque contabilístico. Qualquer ajuste futuro deverá ser um procedimento separado, formalmente definido, autorizado e auditável.
- **Validação:** inspeção documental apenas. Nenhum teste foi executado e não há evidência de implementação.

Este aprofundamento não altera o estado de aprovação da arquitetura nem autoriza modelagem física ou código.


## 9. Acompanhamento — ciclo de vida da conferência diária

Foi acrescentada em `docs/fluxos-e-criterios-propostos.md` uma tabela de estados candidatos (rascunho, em contagem, submetida, em revisão, encerrada e cancelada), transições possíveis, salvaguardas, invariantes e perguntas de permissão/duplicidade/retoma.

- **A-02 — estado histórico, parcialmente supersedido:** a direção do ciclo e a possibilidade de encerramento com pendências foram aceites documentalmente; a arquitetura global e as transições detalhadas ainda não foram aprovadas. Faltam perfis, revisão obrigatória, corte ao retomar rascunhos, devolução para correção, reabertura e conferências sobrepostas.
- **Integridade mantida:** contagem não é movimentação; divergência não altera automaticamente o saldo; correções devem preservar histórico; ajustes, se aprovados, serão operações separadas.
- **Evidência:** inspeção estática dos documentos e confirmação do commit. Não foram executados testes, código ou APK.

A modelagem de dados e a implementação continuam fora do escopo desta atualização e sujeitas às aprovações/autorização próprias.


## 10. Acompanhamento — fluxo candidato de lotes e validade

O documento `docs/fluxos-e-criterios-propostos.md` foi ampliado com um fluxo candidato para configuração de rastreabilidade, entrada, saldo por lote/local, saída, transferência, contagem, alertas, produto vencido e correções. Foram explicitadas perguntas de aceitação e seis testes candidatos LOT-01 a LOT-06.

- **A-03 — estado histórico, parcialmente supersedido:** a direção geral para lotes foi aceite documentalmente: configuração por produto, FEFO como sugestão e bloqueio padrão de saída/venda normal de lote vencido. Permanecem pendentes a lista de produtos sujeitos a lote, datas/validades desconhecidas, limiares de alerta e exceções.
- **Integridade mantida:** não inventar dados de lote/validade; não apagar histórico ao mudar configuração; transferências permanecem atómicas; alertas não alteram quantidades.
- **Validação:** atualização documental confirmada por leitura do ficheiro. Os testes LOT-* não foram executados; não existe evidência de implementação.

A secção é proposta de trabalho, não política aprovada nem autorização de modelagem física ou código.


## 11. Acompanhamento — contrato candidato de backup e restauro

Foi acrescentada em `docs/fluxos-e-criterios-propostos.md` uma proposta de fluxo de backup e restauro: pedido autorizado, captura consistente, metadados, verificação de integridade, confirmação explícita antes do restauro, prevenção de substituição parcial, verificação posterior e registo auditável. Foram registadas decisões ainda abertas e testes candidatos BACKUP-01 a BACKUP-07.

- **A-04 — estado:** melhor especificado documentalmente, ainda aberto. O contrato explicita salvaguardas e dependências, mas não escolhe destino, formato, cifragem, gestão de chaves, retenção, permissões, compatibilidade entre versões ou política de recuperação.
- **A-05 — estado:** ampliado com cenários de backup/restauro mais verificáveis, ainda sem aprovação nem execução. Os testes exigem ambiente identificado, cópias de teste e evidência dos dados antes/depois.
- **Integridade:** cópia incompleta não deve ser declarada bem-sucedida; restauro inválido não deve destruir os dados atuais; falha não deve deixar estado parcialmente restaurado. A estratégia concreta depende de arquitetura e persistência aprovadas.
- **Validação:** atualização documental apenas. Nenhum backup/restauro real, teste automatizado, base física ou APK foi executado/criado por esta alteração.

O contrato permanece proposta de trabalho, não política aprovada nem autorização de implementação.


## 12. Acompanhamento — critérios de aceitação mais reproduzíveis

O documento `docs/fluxos-e-criterios-propostos.md` recebeu uma tabela complementar com dados ilustrativos de teste, resultados observáveis e evidência mínima para T-01 a T-09. Foram explicitados, entre outros, os valores de exemplo para transferência (30 na origem, 4 no destino, transferência de 10), contagem física (esperado 40, contado 37) e concorrência (saldo 10, duas saídas concorrentes de 7). Estes valores são fixtures de teste, não políticas ou limites aprovados.

- **A-05 — estado:** melhor estruturado documentalmente, ainda aberto. Os critérios agora indicam o que observar e que evidência recolher, mas dependem de políticas de negócio aprovadas, ambiente identificado e execução autorizada.
- **Saldo negativo:** o resultado do cenário concorrente permanece condicionado à política que o proprietário aprovar; o exemplo não escolhe bloqueio ou exceção.
- **Evidência:** foi definido que cada execução deve ser registada como APROVADO, REPROVADO ou BLOQUEADO, com motivo; “não executado” não é aprovação. Em testes de atomicidade, concorrência e restauro, deve-se verificar o estado persistido e o histórico, não apenas a interface.
- **Validação:** leitura estática dos documentos e confirmação das alterações no GitHub. Não foram executados testes, compilação, APK ou validação em dispositivo.

A-05 permanece aberto até existirem critérios aprovados e resultados reais reproduzíveis. Esta atualização não aprova a arquitetura nem autoriza modelagem física ou código.


## 13. Revisão cruzada complementar — dependências, manutenção de produtos e próximo gate

**Âmbito desta passagem:** releitura estática dos requisitos, módulos, arquitetura técnica, proposta de banco de dados, roadmap, registo de decisões pendentes, fluxos/critérios e este relatório. O objetivo é verificar alinhamento e explicitar o que impede a aprovação; não é homologação técnica.

### Matriz de coerência e estado

| Tema | Coerência encontrada | Estado / ação necessária |
|---|---|---|
| Android nativo, Kotlin + Compose e operação essencial offline | README, requisitos e arquitetura apontam para o mesmo objetivo; armazenamento local ainda é proposta. | **Coerente no plano; persistência não aprovada nem implementada.** |
| Saldo e movimentações | Requisitos, módulos, arquitetura e proposta de dados preservam transferências atómicas e impedem ajuste automático por contagem. | **Invariantes documentados; políticas de saldo negativo, reversão e ajustes ainda abertas.** |
| Conferência diária | Requisitos, módulos, política específica e contrato de reconciliação descrevem corte explícito, esperado histórico preservado, delta aplicado ao saldo corrente após revalidação e encerramento com pendências. | **A-02 parcialmente tratado:** permanecem permissões, relógio offline, reabertura detalhada, granularidade e testes. |
| Lotes e validade | Requisitos, fluxos e pacote de arquitetura alinham a direção de rastreabilidade configurável por produto, FEFO como sugestão e bloqueio padrão de saída/venda normal de lote vencido. | **A-03 parcialmente tratado:** lista de produtos obrigados a lote, limiares, validade desconhecida e exceções continuam pendentes. |
| Backup e restauro | Requisitos exigem proteção de dados locais; arquitetura e fluxos propõem verificação, confirmação e recuperação segura. O formato de persistência e a política de cópia ainda não estão aprovados. | **A-04 aberto:** manter o requisito, mas não tratar a implementação de backup/restauro como pronta para a Fase 1 até fechar formato, versionamento, destino, proteção, permissões e recuperação. Rever a sequência do roadmap após essas decisões. |
| Critérios de teste | Fluxos e arquitetura distinguem cenários propostos de execução real e pedem evidência persistida. | **A-05 aberto:** políticas e critérios precisam de aprovação; execução e homologação continuam por fazer. |
| Correção de produto inserido com erro | A necessidade foi registada nos requisitos e no módulo de produtos; o fluxo candidato foi acrescentado aos fluxos. | **A-06 novo — detalhado, não aprovado:** definir campos editáveis, validação de duplicados, unidade de medida, permissões, desativação/eliminação e auditoria antes de fechar o modelo de dados. |
| Identidade e distribuição | Os documentos mantêm marca visual, preços/CSV, versão mínima e canal de distribuição como decisões pendentes quando aplicável. | **Pendente do proprietário:** não converter recomendações em escolhas finais. |

### A-06 — Correção de produtos cadastrados com erro

**Severidade:** média — resolver antes de fechar os requisitos do cadastro e o modelo de dados.

A lista de módulos incluía Produtos, mas não explicitava como corrigir um registo incorreto. Para reduzir ambiguidade, o documento de fluxos agora contém a secção 3.5 com um percurso candidato de edição, validação de identificadores, preservação do histórico, tratamento especial de unidade de medida, duplicados e eventual desativação. Os requisitos e a descrição do módulo foram alinhados com essa proposta.

**Salvaguarda central proposta:** a edição cadastral não altera automaticamente saldo nem movimentos. Um produto com referências históricas não deve ser apagado de modo destrutivo. Isso não define ainda uma política aprovada de eliminação ou de alteração de todos os campos.

**Critérios candidatos PROD-01 a PROD-06:** estão documentados, mas não aprovados nem executados. A-06 só pode ser fechado após decisão funcional, alinhamento dos documentos e critérios de aceitação aprovados.

### Conclusão desta passagem

A documentação está alinhada nos princípios gerais, mas **a arquitetura ainda não está pronta para aprovação final**. Os achados A-01 a A-06 permanecem abertos: há maior detalhe documental, não decisões tácitas nem evidência de implementação. As pendências de produto devem ser resolvidas ou explicitamente aceites pelo proprietário antes do gate de aprovação da arquitetura.

### Próxima sequência de trabalho

1. **Concluído documentalmente:** registar a proposta de correção de produtos nos fluxos, requisitos e módulos, e acrescentar as decisões correspondentes ao registo de pendências. PROD-* continuam não aprovados e não executados.
2. **Concluído documentalmente:** explicitar no roadmap e na arquitetura que a implementação de backup/restauro depende da aprovação de persistência, formato/versionamento, integridade/proteção, destino, permissões e recuperação.
3. **Concluído documentalmente:** agrupar as decisões pendentes em P0 — antes de fechar o modelo de dados — e P1 — antes de implementar as capacidades dependentes. A priorização organiza a revisão, mas não escolhe as respostas.
4. **Próxima ação:** rever com o proprietário as decisões P0 e atualizar os documentos apenas após respostas explícitas; itens sem resposta permanecem pendentes.
5. Repetir a leitura cruzada e apresentar a arquitetura consolidada para aprovação explícita. Só depois dessa aprovação se inicia o modelo de dados documental; banco físico e código continuam sujeitos a autorização própria.

**Limites:** inspeção documental estática. Não houve compilação, teste de aplicação, criação de banco físico/APK, teste de backup/restauro real ou homologação. Nenhum critério PROD-* ou BACKUP-* foi executado.


## 14. Acompanhamento — política de saldo negativo selecionada sob delegação explícita

Este aditamento atualiza o estado anterior de A-01 descrito nos registos históricos deste relatório. O proprietário delegou explicitamente ao assistente a análise e a seleção da política de saldo negativo mais coerente com o produto, pedindo explicação antes de a decisão ser registada. Após análise dos riscos e das operações, foi selecionada e documentada uma política diferenciada:

- saídas/vendas efetivamente ocorridas podem produzir saldo negativo, com alerta e rastreabilidade;
- perdas, extravios e desperdícios efetivamente identificados podem ser registados mesmo quando excedem o saldo registado, assinalando a divergência para investigação;
- transferências normais exigem saldo suficiente na origem e mantêm atomicidade;
- inventário/conferência não ajustam automaticamente o saldo;
- entradas posteriores não apagam o histórico nem encerram automaticamente a divergência.

**Estado de A-01:** a escolha funcional base foi registada documentalmente e deixou de estar pendente como escolha entre A/B/C. O achado não pode ser considerado totalmente fechado: continuam necessários alinhamento com a arquitetura consolidada, definição de permissões e políticas de reversão/ajuste, finalização dos critérios e execução de testes autorizados. A-01 passa a **parcialmente tratado — decisão documental registada; validação técnica/testes pendentes**.

**Coerência e limites:** requisitos, registo de decisões, documento de políticas, fluxos e auditoria foram alinhados para refletir a mesma regra. Isto é uma revisão documental estática. Não foram alterados código ou base física; não foram executados testes, compilação ou APK; nenhum critério NEG-* foi testado ou homologado. O saldo negativo não deve ser interpretado como prova de existência física negativa, mas como resultado do histórico registado que exige atenção operacional.

**Próxima ação:** reler os cinco documentos alterados, confirmar que a política aparece de forma coerente e continuar com a próxima decisão P0: unidades e precisão das quantidades. A implementação permanece sujeita a autorização própria.


## 15. Acompanhamento — resolução prática e de baixa burocracia das divergências de inventário

Após o cenário apresentado pelo proprietário (saldo no sistema 11, contagem física 13 e intenção de transferir 13), foi registada uma política candidata para tornar a resolução prática no local de trabalho sem permitir alteração silenciosa do saldo.

- O sistema apresenta esperado, contado e diferença (+2 no exemplo).
- A contagem não altera o saldo automaticamente.
- A regularização é uma ação separada, próxima da contagem no percurso de utilização, com motivo curto selecionável, responsável, instante e referência à conferência.
- Após ajuste autorizado +2, o saldo reconhecido é 13; a transferência de 13 é permitida apenas se o saldo continuar suficiente e a operação atómica for bem-sucedida.
- Sem ajuste válido, a transferência normal de 13 é rejeitada sem movimento parcial.
- O desenho procura evitar formulários longos e repetição de trabalho; utilizadores sem permissão podem encaminhar a divergência para revisão. Perfis, motivos finais, dupla aprovação, reversões e regras de reabertura continuam pendentes.

**Estado:** direção funcional documentada sob delegação técnica; não implementada, testada ou homologada. Critérios DIF-01 a DIF-08 foram propostos, não executados. A-02 continua aberto devido a decisões de corte temporal, movimentos durante a contagem, encerramento/reabertura e permissões; esta adição não o fecha.

**Próxima ação:** continuar a revisão P0, começando por unidades e precisão, e depois alinhar políticas de ajuste/reversão com a arquitetura consolidada. Nenhum esquema físico ou código foi criado ou autorizado por esta atualização.

## 16. Unidade de medida e precisão — inspeção documental

A política específica de unidades e precisão foi criada e lida de volta. Esta atualização alinha requisitos, decisões pendentes e critérios propostos: unidade-base explícita; inteiros para itens contáveis; até três casas decimais para unidades mensuráveis; rejeição de precisão excedente sem arredondamento silencioso; conversões somente se configuradas e validadas por produto. A regra continua proposta e sujeita à aprovação da arquitetura. Não foram aprovados tipo de coluna, SQLite/Room, esquema físico ou código. Não foram executados testes UM-01..UM-08. Permanecem por confirmar eventual necessidade de precisão superior e conversões específicas do negócio. Referência: [política de unidades e precisão](politica-unidades-e-precisao.md).

## 17. Ajustes, cancelamentos e reversões — coerência e pendências
Foi criada uma política proposta para distinguir cancelamento pré-confirmação, ajuste autorizado de divergência e reversão de movimento confirmado. A proposta mantém as invariantes de contagem sem ajuste automático, transferência atómica, trilho de auditoria e ausência de eliminação silenciosa. Reversões com movimentos dependentes exigem revisão controlada. Ainda faltam decisões de permissões, limites/dupla aprovação, encerramento de investigação, reversão parcial e efeitos em lotes/conferências. Os critérios AJR/CAN/REV não foram executados; nenhuma implementação ou base física foi autorizada por esta atualização. Referência: [política de ajustes, cancelamentos e reversões](politica-ajustes-cancelamentos-reversoes.md).

## 18. Conferência diária — corte temporal e ciclo de vida
Foi criada proposta específica com corte temporal, estados, regras de submissão/reabertura e tratamento de movimentos durante a contagem. O principal controlo é não substituir o saldo corrente pela quantidade física contada num corte anterior: o ajuste deve considerar movimentos posteriores e aplicar delta validado ao saldo corrente, ou ser bloqueado para revisão se a sequência temporal não for confiável. Perfis, encerramento com divergência, reabertura e granularidade por lote continuam pendentes. CONF-01..CONF-10 não foram executados. Nenhum esquema físico ou código foi criado/autorizado por esta atualização. Referência: [política de ciclo de vida da conferência diária](politica-ciclo-vida-conferencia-diaria.md).

## 19. Perfis e permissões — matriz candidata
Foi criada matriz documental de perfis e permissões com princípio do menor privilégio, validação no momento da confirmação e separação entre administração de utilizadores e permissões críticas de ajuste, reversão e restauro. Os perfis e permissões permanecem por aprovar pelo proprietário; PERM-01..PERM-06 não foram executados. A matriz não implementa autenticação nem autoriza esquema físico ou código. Referência: [matriz proposta de perfis e permissões](matriz-proposta-perfis-permissoes.md).

## 20. Revisão cruzada — autoaprovação, corte temporal e estado real do projeto

**Âmbito:** leitura documental estática das decisões pendentes, arquitetura técnica, política de ciclo de vida da conferência, matriz de perfis/permissões, política de ajustes/cancelamentos/reversões, política de unidades/precisão e proposta de banco de dados.

### Achados

- **A-02 — conferência diária:** a regra de corte temporal e de aplicar o delta validado ao saldo corrente está documentada de forma coerente na política específica. Movimentos posteriores continuam válidos; se a sequência temporal não for confiável, a regularização automática deve ser bloqueada e encaminhada para revisão. A-02 permanece aberto até decisões finais sobre perfis, reabertura, fecho com divergências, granularidade por lote e validação/testes.
- **A-07 — autoaprovação do conferente:** a possibilidade de autoaprovação limitada foi aceite apenas como modalidade condicional, não como permissão ativa. Faltam condições/limites verificáveis e casos que exigem segunda aprovação; nenhum limite numérico foi assumido.
- **Precisão de quantidades:** a política propõe inteiros para itens contáveis, até três casas decimais para unidades mensuráveis e rejeição sem arredondamento silencioso. O banco de dados apenas remete para representação decimal exata e não seleciona tipo SQL, tabelas ou tecnologia definitiva. A política continua sujeita à aprovação arquitetural.
- **Ajuste versus saldo atual:** a regra “ajustar o saldo corrente, não substituir pela contagem antiga” é compatível com o exemplo de saldo 11, contagem 13 e saída posterior de 1: após ajuste autorizado +2, saldo corrente 10 passa a 12. O exemplo em que o ajuste +2 leva o saldo a 13 pressupõe que não houve movimentos posteriores relevantes; os dois exemplos só são coerentes se o corte temporal e a sequência de movimentos forem explícitos.
- **Arquitetura e persistência:** Kotlin + Jetpack Compose estão registados como decisões. SQLite/Room, camadas detalhadas, StateFlow, Navigation Compose e parâmetros de SDK continuam propostas/recomendações, não aprovação final. Não há base física ou código criado por esta revisão.
- **Outras decisões de produto abertas:** preços/moeda e âmbito CSV; modelos de leitores e câmara; granularidade/obrigatoriedade de lotes, FEFO e limiares de validade; papéis e permissões finais; backup/restauro; compatibilidade e distribuição.
- **Validação:** esta passagem é inspeção documental. Não foram executados testes, compilação, testes em dispositivo, criação de base física/APK ou homologação.

### Estado e próxima ação

A documentação está mais consistente, mas a arquitetura ainda não deve ser declarada aprovada. Próximo passo: terminar a reconciliação documental dos requisitos, módulos, fluxos, arquitetura, decisões e políticas; depois apresentar uma arquitetura consolidada para aprovação explícita. Só após esse gate poderá começar a modelagem de dados documental. Base física, código e execução de testes continuam dependentes de autorizações próprias.

## 21. Revisão cruzada dos requisitos, módulos, fluxos, arquitetura e proposta de dados

**Âmbito:** inspeção estática de requisitos.md, modulos.md, fluxos-e-criterios-propostos.md, arquitetura-tecnica.md, banco-dados.md, decisoes-pendentes.md e das políticas específicas de conferência, divergências e permissões.

### Achados corrigidos nesta passagem

1. **Corte temporal duplicado como decisão ainda aberta:** os fluxos continham três modelos de corte apresentados como alternativas atuais, apesar da política específica mais recente já recomendar corte explícito, preservação do esperado histórico e aplicação do delta ao saldo corrente após revalidar movimentos posteriores. Os fluxos foram atualizados para indicar essa direção atual, mantendo claro que a aprovação arquitetural continua pendente.
2. **Estados da conferência contraditórios:** modulos.md misturava “pendente/conforme/falta/sobra/encerrada” como se fossem estados do ciclo de vida. Foi harmonizado para referenciar a lista proposta da política específica. Conforme/Falta/Sobra são resultados da comparação; Rascunho, Em contagem, Submetida, Em revisão, Encerrada, Reaberta e Cancelada são estados candidatos.
3. **Cancelamento da conferência:** o estado Cancelada constava dos fluxos, mas não da lista da política específica. Foi acrescentado à política com motivo, responsável, preservação do histórico e sem criar movimento de stock.
4. **Autoaprovação:** a possibilidade de o conferente aprovar o próprio ajuste continua registada como recomendação condicional, não decisão aprovada. A arquitetura e o registo de pendências não devem presumir qualquer limite.
5. **Proposta de dados:** a questão do corte foi reformulada para enfatizar a aplicação futura da política aprovada, o histórico submetido e o fecho/reabertura, sem escolher esquema físico ou tecnologia.
6. **Persistência e implementação:** SQLite/Room e outras bibliotecas continuam propostas; Kotlin + Jetpack Compose são as escolhas técnicas registadas. Não foi criada base física, código, APK ou executado qualquer teste por esta revisão.

### Pendências relevantes mantidas abertas

- Aprovação explícita da arquitetura consolidada.
- Permissões finais, condições/limites de autoaprovação e casos que exigem segunda aprovação.
- Granularidade obrigatória de lotes, FEFO, validade ausente/expirada e limiar dos alertas.
- Regras completas de cancelamento/reversão e movimentos dependentes.
- Preços/moeda e CSV.
- Equipamentos de scanner e âmbito da câmara.
- Formato/destino/proteção/retenção/recuperação de backup.
- Tratamento do relógio e fuso horário no uso offline.
- Critérios de aceitação aprovados e ambiente/evidências de teste.

### Resultado

As contradições documentais identificadas nesta passagem foram corrigidas nos documentos citados e confirmadas por leitura posterior. Isto fecha apenas as correções documentais listadas; não fecha a auditoria global, não aprova a arquitetura e não constitui teste ou homologação.

**Próximo passo:** rever a matriz consolidada da arquitetura com o proprietário; só após aprovação explícita avançar para o modelo de dados documental. Base física e código permanecem fora da autorização atual.


## 22. Pacote explícito de revisão e aprovação da arquitetura — 13 de outubro de 2026

**Documento atualizado:** `docs/decisoes-pendentes.md`, nova secção I.

Foi preparado um pacote de revisão com quatro partes: (1) direções técnicas que exigem confirmação explícita; (2) invariantes de domínio que devem permanecer protegidos; (3) decisões funcionais prioritárias que não podem ser inferidas da aprovação técnica; (4) campos para registar o resultado da revisão e a autorização — ou não — para iniciar a modelagem de dados documental.

O pacote torna explícito que Kotlin + Jetpack Compose estão registados como decisões, enquanto SQLite/Room, camadas detalhadas, Coroutines/StateFlow, Navigation Compose e parâmetros de SDK continuam sujeitos à confirmação indicada no documento. Também preserva as pendências de unidades/precisão, cancelamentos/reversões, lotes/validades, ciclo de vida da conferência, perfis e autoaprovação, preços/moeda, scanners, backup/restauro, PDF/CSV, relógio offline e compatibilidade.

### Resultado desta passagem

- **Concluído:** preparação documental do pacote de revisão/aprovação; alteração registada no GitHub.
- **Pendente:** leitura e decisão explícita do proprietário sobre os itens apresentados.
- **Não autorizado por esta passagem:** modelo de dados definitivo, base física, código, telas finais, execução de testes ou homologação.
- **Conclusão da auditoria:** a documentação foi organizada para permitir uma revisão estruturada, mas a arquitetura **não está aprovada** e a modelagem de dados ainda não deve começar até que as decisões necessárias sejam registadas.

Esta atualização é evidência de organização documental, não de validação técnica por compilação ou execução.


## 23. Parecer e alinhamento documental — alerta de saldo negativo

**Pedido do proprietário:** confirmar se a opção 2 — permitir que operações não relacionadas continuem e destacar o produto com saldo negativo no painel até a divergência ser analisada — é a melhor experiência para a V1.0, e continuar o trabalho após o parecer.

### Parecer
A opção 2 é a recomendação técnica mais equilibrada entre simplicidade operacional, visibilidade do problema e rastreabilidade. Evita transformar uma divergência num bloqueio global, mas não a oculta. Uma entrada posterior que torne o saldo positivo não deve encerrar automaticamente a pendência; os controlos próprios de cada operação continuam em vigor.

### Alterações documentais desta passagem
- A política de estoque negativo e reversões passou a descrever o comportamento proposto do alerta, sem declarar a sub-regra definitivamente aprovada.
- O registo de decisões pendentes passou a identificar a opção 2 como preferência a consolidar e listar os pontos que ainda precisam de definição.
- A matriz da arquitetura e os requisitos foram alinhados para não confundirem a regra base de saldo negativo com a aprovação final do ciclo de vida do alerta.

### Estado e limites
- **Concluído:** parecer técnico e alinhamento documental estático.
- **Pendente:** decisão formal sobre os dados do alerta, quem regista a análise, quando a pendência pode ser encerrada e casos de escalonamento.
- **Não realizado:** código, base de dados física, testes, compilação, execução em aparelho ou homologação.
- **Próximo passo:** continuar a reconciliação das políticas de unidades/precisão, ajustes/cancelamentos/reversões, permissões e conferência diária; depois fazer auditoria cruzada e apresentar o pacote consolidado de arquitetura para aprovação explícita.

A atualização não transforma a preferência em aprovação definitiva nem autoriza implementação.


## 24. Auditoria cruzada — unidades, conferência, permissões e relatórios/gráficos

### Verificações documentais realizadas
- **Unidades e precisão:** a política, os fluxos e a integração arquitetural convergem para unidade-base explícita, inteiros para produtos contáveis, até três casas decimais para unidades mensuráveis, rejeição de precisão excedente e conversões explícitas. Permanecem abertas precisão especial e requisitos reais por produto.
- **Conferência diária:** a política preserva o saldo esperado no corte, considera movimentos posteriores e exige revalidação antes do ajuste; contagem e ajuste permanecem eventos separados. Perfis, relógio offline e condições de encerramento continuam pendentes.
- **Ajustes e reversões:** os documentos mantêm o princípio de não apagar movimentos confirmados silenciosamente, separar ajuste de contagem e manter transferência/reversão de transferência atómica. Permissões, reversões parciais e movimentos dependentes ainda exigem decisão.
- **Permissões:** a matriz usa menor privilégio e não concede poderes críticos automaticamente ao administrador. Perfis finais, recuperação de acesso, autoaprovação e limites de segunda aprovação continuam sem decisão.
- **Relatórios e gráficos:** os requisitos e a lista de módulos já incluem relatórios PDF e gráficos, mas a matriz arquitetural e o registo de pendências resumiam o tema apenas como PDF/CSV. A inconsistência foi corrigida: PDF e gráficos são previstos no âmbito funcional preliminar; CSV continua separado e não confirmado. Conteúdo, filtros, permissões e destino permanecem por definir.

### Resultado
Esta passagem corrige uma omissão de rastreio documental sobre gráficos e confirma alinhamento conceptual das políticas examinadas. Não é aprovação funcional/arquitetural e não demonstra compilação, execução ou testes. A arquitetura permanece **EM ELABORAÇÃO**; modelo de dados, base física e código continuam dependentes dos gates e autorizações aplicáveis.

### Próximo passo
Continuar a análise das decisões funcionais remanescentes — especialmente lotes/validade/FEFO, preços/moeda, backup/restauro, scanner, relógio offline e compatibilidade — e preparar um quadro conciso das decisões que realmente exigem resposta do proprietário, sem reabrir regras já coerentes documentalmente.


## 25. Parecer consolidado — recomendações para decisões funcionais remanescentes

Foi acrescentado à secção K de `docs/decisoes-pendentes.md` um quadro de recomendações para lotes/validade, produtos vencidos, preços/moeda, backup/restauro, scanner, relatórios/gráficos, relógio offline e compatibilidade.

O quadro prioriza configurações por produto onde isso evita burocracia, bloqueios claros para riscos relevantes, leitor físico por entrada de teclado como caminho inicial, câmara opcional, PDF/gráficos básicos e operações essenciais offline. Também explicita que não se deve confiar cegamente no relógio do aparelho nem executar ajustes automáticos quando a ordem temporal é incerta.

**Estado:** parecer proposto para revisão, não aprovação de negócio. As decisões sobre lotes/validade, permissões, cancelamentos/reversões, backup, preços e restantes temas continuam a depender do gate de arquitetura. Não houve implementação, compilação, execução ou homologação.

**Próximo passo:** usar este quadro para revisão focada das decisões P0 e depois apresentar ao proprietário uma lista curta de aprovações necessárias, distinguindo escolhas recomendadas de questões que podem ser adiadas sem comprometer a integridade do estoque.


## 26. Lista curta de aprovações — priorização e limites

A secção L de `docs/decisoes-pendentes.md` foi preparada para separar decisões que exigem resposta de negócio das escolhas técnicas que podem permanecer provisórias.

### Decisões que exigem confirmação explícita
- Perfis reais e permissões para ajustar, reverter, restaurar e encerrar conferências; autoaprovação do conferente e casos de segunda aprovação.
- Tratamento de lote obrigatório, produto vencido e eventuais exceções operacionais.
- Cancelamento pré-confirmação versus reversão compensatória, reversão parcial e tratamento de movimentos dependentes.
- Ciclo de vida da conferência diária: quem submete/revê/encerra/reabre, fecho com divergências e granularidade.
- Exceções reais de unidades/precisão, se existirem, e requisitos temporais especiais para operação offline.

### Decisões tecnicamente adiáveis, com limites
Preços/moeda, CSV, câmara, identidade visual e detalhes finais de compatibilidade podem ser adiados. O contrato de backup/restauro e os filtros/permissões de relatórios devem, contudo, estar fechados antes de implementar essas capacidades; compatibilidade só poderá ser declarada após evidência em aparelhos-alvo.

### Estado
A lista reduz a carga de revisão e não muda qualquer regra por inferência. A arquitetura permanece **EM ELABORAÇÃO** até aprovação explícita. Nenhum modelo de dados foi iniciado nesta passagem; não houve alterações de código/base física, testes, compilação, APK ou homologação.


## 27. Registo de aceitação das recomendações e parecer crítico — 13 de outubro de 2026

O proprietário aceitou explicitamente as recomendações de engenharia e pediu que riscos ou decisões potencialmente prejudiciais fossem apontados sem hesitação.

### Aceitação registada

A direção geral foi aceite para: precisão explícita sem arredondamento silencioso; lotes configuráveis por produto e FEFO apenas como sugestão; bloqueio padrão de saídas/vendas normais de lotes vencidos; menor privilégio sem poderes críticos automáticos para administradores; cancelamento pré-confirmação e reversão compensatória após persistência; transferências e reversões atómicas; conferência com corte explícito e regularização separada sobre o saldo corrente; deteção de incerteza temporal offline; alertas persistentes para divergências de saldo negativo; leitor físico como caminho inicial; câmara opcional; PDF e gráficos básicos como âmbito preliminar; CSV e preços/moeda adiados; backup/restauro local e offline, cujo contrato detalhado deve ser fechado antes da implementação.

### Limites preservados

A aceitação das recomendações gerais não define por si só a matriz operacional final. Continuam por decidir antes das capacidades correspondentes: permissões específicas e responsáveis por submeter/rever/encerrar/reabrir conferências; autoaprovação (não autorizada por omissão); encerramento com divergências abertas; produtos que exigem lote obrigatório e prazos de alerta; exceções para produtos vencidos; tratamento de movimentos dependentes e reversões parciais; granularidade por setor/produto/lote; filtros, permissões e destino de relatórios; formato, destino, proteção e retenção do backup; e casos reais que necessitem de mais de três casas decimais.

### Parecer de engenharia — riscos a manter visíveis

1. **Precisão:** três casas decimais são uma base razoável, não uma verdade universal; qualquer produto que exija mais precisão deve ser identificado antes da modelagem, sem arredondamento silencioso.
2. **Produtos vencidos:** o bloqueio padrão reduz risco operacional; qualquer exceção deve ser deliberada, autorizada e auditada, não um atalho automático.
3. **Permissões:** conceder ao administrador todos os poderes críticos ou permitir autoaprovação por conveniência criaria risco de fraude/erro; a separação de aprovação mantém-se como padrão até decisão explícita.
4. **Conferência:** substituir o saldo corrente pela contagem de um corte anterior poderia apagar o efeito de movimentos legítimos posteriores; o delta deve ser revalidado sobre o saldo corrente.
5. **Saldo negativo:** uma entrada posterior não prova que a causa da divergência foi investigada; o alerta/pêndencia não deve encerrar automaticamente.
6. **Backup/restauro:** um ficheiro válido não basta; integridade, versão, autorização e prevenção de restauro parcial precisam de critérios antes de implementar.

### Resultado e próximo gate

A aceitação foi registada nos documentos de decisões pendentes e nesta auditoria. O alinhamento final dos documentos específicos com este registo continua a ser trabalho documental a realizar; esta entrada não afirma que essa reconciliação já esteja concluída. A arquitetura permanece **EM ELABORAÇÃO** até a consolidação e aprovação explícita. Nenhum modelo de dados, base física, código, APK, teste, compilação ou homologação é autorizado por esta aceitação.


## 28. Auditoria cruzada após aceitação explícita — 13 de outubro de 2026

### Âmbito
Leitura estática e reconciliação de `politica-unidades-e-precisao.md`, `politica-ajustes-cancelamentos-reversoes.md`, `politica-ciclo-vida-conferencia-diaria.md`, `matriz-proposta-perfis-permissoes.md`, `arquitetura-tecnica.md`, `fluxos-e-criterios-propostos.md` e `requisitos.md`, após a aceitação explícita das recomendações gerais pelo proprietário.

### Divergências de estado identificadas e tratadas
1. Alguns documentos específicos ainda apresentavam a direção geral como mera recomendação sem resposta, embora o proprietário já a tivesse aceite. Foram acrescentados aditamentos explícitos para registar a aceitação e esclarecer que ela não equivale à aprovação final da arquitetura.
2. A política de reversões não refletia de forma suficientemente destacada a recomendação aceite de não permitir reversão parcial por omissão. Foi acrescentado esse padrão, mantendo exceções futuras sujeitas a definição própria.
3. A matriz de permissões mantinha a autoaprovação como pergunta aberta sem indicar o padrão seguro provisório. Foi esclarecido que a autoaprovação não está autorizada por omissão e que, até decisão explícita, se deve separar contagem e aprovação.
4. Os fluxos funcionais ainda continham perguntas genéricas sobre FEFO, tratamento de produto vencido, unidades e corte temporal que podiam ser lidas como se a direção geral ainda não tivesse sido escolhida. O aditamento identifica a direção aceite e separa-a das decisões operacionais concretas que continuam abertas.
5. Os requisitos e a arquitetura precisavam de distinguir melhor a aceitação das recomendações gerais da aprovação do pacote técnico. Foram atualizados para preservar esse gate.

### Parecer de engenharia
A direção agora registada é coerente, desde que os limites sejam respeitados. Os riscos ainda mais relevantes são: exigir precisão superior à prevista sem identificar o caso antes da modelagem; permitir exceções não auditadas para produtos vencidos; atribuir poderes críticos em excesso ou autoaprovação sem condições; ajustar a partir de contagem antiga sem revalidar movimentos posteriores; fechar automaticamente divergências após entrada posterior; e implementar backup sem contrato de integridade/recuperação.

### Pendências reais que permanecem
- Matriz operacional de perfis/permissões e responsáveis por submeter, rever, encerrar e reabrir conferências.
- Política de encerramento com divergências abertas e critérios de reabertura.
- Produtos com lote obrigatório, prazos de alerta e exceções para produtos vencidos.
- Tratamento de movimentos dependentes, reversões excecionais e autoridade para fechar investigação.
- Granularidade de conferência por setor/produto/lote.
- Filtros, conteúdo, permissões e destino de relatórios.
- Formato, destino, proteção, retenção e recuperação de backup/restauro.
- Exceções reais de precisão superior a três casas decimais.
- Aprovação explícita da arquitetura técnica, incluindo as propostas de persistência e bibliotecas.

### Resultado e limites
Foram registadas reconciliações nos sete documentos enumerados. A confirmação por leitura posterior é o próximo controlo de qualidade desta passagem. Esta auditoria é documental: não houve compilação, execução de testes, criação de base física, código, APK ou homologação. A arquitetura continua **EM ELABORAÇÃO**; o modelo de dados documental só pode começar após a aprovação explícita do pacote arquitetural.


## 29. Propostas concretas para as decisões operacionais restantes — 13 de outubro de 2026

Para tornar a próxima revisão útil, a secção N de `docs/decisoes-pendentes.md` apresenta propostas concretas — ainda não aprovadas — sobre matriz de permissões, autoaprovação, conferências com divergências, granularidade, lotes/validades, movimentos dependentes, relatórios e backup/restauro.

### Riscos prevenidos pelas propostas
- Evitar que um administrador obtenha automaticamente todos os poderes críticos.
- Evitar que uma divergência não investigada seja apresentada como resolvida só para encerrar o processo.
- Preservar rastreabilidade por lote quando o produto assim o exigir, sem impor essa burocracia a todos os produtos.
- Impedir reversões em cascata que alterem silenciosamente movimentos posteriores.
- Evitar que permissões de consulta concedam automaticamente exportação de dados.
- Impedir restauro parcial ou substituição da base atual por uma cópia incompatível/inválida.

**Estado:** parecer do engenheiro registado para revisão; nenhuma destas propostas operacionais é considerada aprovada por silêncio. O pacote arquitetural ainda exige aprovação explícita; modelo de dados, base física, código e testes não estão autorizados por este aditamento.


## 30. Auditoria de continuidade e estado documental — 14 de outubro de 2026

### Âmbito
Leitura estática da branch `docs/reconciliacao-identidade-e-sequencia`, com foco na identidade institucional, sequência de trabalho e estado das decisões aceites.

### Resultado da inspeção
1. **Identidade existente:** o proprietário informou que o logótipo e o slogan já estão preparados e serão enviados quando necessários. A identidade institucional e a visão geral foram corrigidas nesta branch para não os classificar como elementos que precisam de ser criados. Os ficheiros/texto exatos ainda não estão incorporados; cores, tipografia, ícones e restante conteúdo institucional continuam por validar.
2. **Sequência:** o roadmap e a visão geral foram alinhados com a sequência acordada: consolidação documental → arquitetura e decisões → fluxos/maquetes → aprovação explícita → modelo de dados documental → estrutura técnica → implementação autorizada → testes e homologação.
3. **Aceitação não é aprovação arquitetural:** os aditamentos das secções M e 27–28 registam a aceitação das recomendações gerais. Isso não aprova o pacote arquitetural nem resolve automaticamente decisões operacionais específicas.
4. **Detalhes ainda pendentes:** permissões por operação; responsáveis por submeter/rever/encerrar/reabrir conferências; encerramento com divergências; regras para lotes e validade desconhecida/vencida; movimentos dependentes e reversões parciais; exceções reais de precisão; contrato de backup/restauro; campos, filtros, permissões e destino dos relatórios.
5. **Registos históricos:** secções anteriores desta auditoria descrevem o estado no momento em que foram escritas. Devem ser lidas em conjunto com os aditamentos posteriores, não como substitutos do estado atual.

### Parecer do engenheiro
A documentação tem uma base funcional significativa, mas ainda não está pronta para iniciar o modelo de dados: a arquitetura não foi aprovada e algumas decisões pendentes podem alterar permissões, granularidade dos lotes, ciclo de conferência e recuperação de dados. Avançar antes de resolver ou delimitar essas escolhas criaria risco de retrabalho.

### Estado e limites
- **Concluído nesta branch:** correção documental da identidade e da sequência; registo desta passagem de auditoria.
- **Ainda por fazer:** reconciliação detalhada dos estados de aprovação entre documentos e revisão final do pacote arquitetural.
- **Não realizado:** merge na `main`, modelo/base física, código, compilação, testes executados, APK ou homologação.


## 31. Auditoria cruzada de estado e decisões — 14 de outubro de 2026

### Documentos revistos nesta passagem
Foram inspecionados o README, requisitos, módulos, proposta de banco de dados, arquitetura técnica, decisões pendentes, fluxos e critérios, matriz de perfis/permissões e políticas de unidades/precisão, divergências, conferência diária, ajustes/reversões e saldo negativo.

### Correções efetuadas nesta passagem
1. **Separação entre decisão e proposta:** em `docs/politicas-estoque-negativo-e-reversoes.md`, o estado inicial podia ser interpretado como se a seleção da política de saldo negativo também tivesse aprovado cancelamentos e reversões. O texto foi corrigido para distinguir: (a) política base de saldo negativo selecionada documentalmente; (b) tratamento operacional do alerta ainda a consolidar; (c) cancelamentos/reversões ainda em proposta.
2. **Lotes e validades:** a matriz da arquitetura foi alinhada com a aceitação geral já registada: rastreio configurável por produto, FEFO como sugestão, bloqueio padrão de saída/venda normal de lote vencido e alertas configuráveis. Permanecem pendentes os detalhes operacionais, incluindo produtos com lote obrigatório, prazos, validade desconhecida e exceções autorizadas.

### Estado cruzado confirmado
- **Coerente:** Android nativo/Kotlin/Compose e operação offline são direções registadas; SQLite/Room e as bibliotecas específicas continuam propostas até aprovação arquitetural.
- **Coerente:** a contagem não altera o saldo automaticamente; regularização é separada, autorizada e auditável; transferências normais exigem saldo suficiente na origem e são atómicas.
- **Coerente:** unidade-base explícita, precisão inicial e conversões configuradas foram aceites como direção funcional, sem aprovação do esquema físico e com exceções de precisão ainda por verificar.
- **Coerente com ressalva:** conferência com corte temporal explícito, preservação de movimentos posteriores e ajuste por delta ao saldo corrente constituem a direção aceite; ciclo completo, permissões, fecho com divergência e reabertura continuam por fechar.
- **Coerente com ressalva:** reversão compensatória após persistência e proibição de reversão parcial por omissão são direções aceites; efeitos sobre movimentos dependentes e permissões continuam pendentes.
- **Sem prova de execução:** os critérios NEG-*, REV-*, DIF-* e UM-* são critérios documentais candidatos; não foram executados nem homologados nesta auditoria.

### Pendências que ainda bloqueiam o próximo gate
1. Consolidar a matriz operacional de permissões e a separação entre contar, submeter, aprovar ajustes, encerrar e reabrir conferências.
2. Fechar o tratamento de conferências com divergências abertas e as condições de reabertura.
3. Definir produtos que exigem lote obrigatório, prazos de alerta, validade desconhecida e exceções a produto vencido.
4. Definir o tratamento de movimentos dependentes e a autoridade para concluir investigações de saldo negativo.
5. Consolidar filtros, campos, permissões e destino dos relatórios.
6. Fechar o contrato de backup/restauro: formato, proteção, destino, retenção, validação de versão/integridade e recuperação segura.
7. Rever as exceções reais de unidade/precisão e confirmar o alcance da leitura física/câmara.
8. Submeter o pacote de arquitetura consolidado a aprovação explícita. Só depois poderá começar o modelo de dados documental.

### Estado e limites
Esta passagem alterou apenas documentação na branch `docs/reconciliacao-identidade-e-sequencia`. Não houve merge na `main`, modelo de dados, base física, código, compilação, testes executados, APK ou homologação. A arquitetura permanece **EM ELABORAÇÃO** e o gate do modelo de dados permanece fechado.


## 32. Reconciliação de estado — permissões e conferência diária — 14 de outubro de 2026

### Correções efetuadas
1. A introdução de `docs/matriz-proposta-perfis-permissoes.md` distingue agora o princípio de menor privilégio — aceite como direção geral — da matriz concreta, ainda por aprovar. Também explicita que a autoaprovação do conferente não está autorizada por omissão.
2. A introdução de `docs/politica-ciclo-vida-conferencia-diaria.md` distingue a direção geral aceite (corte temporal, contagem separada do ajuste e revalidação do saldo corrente) do ciclo operacional completo, ainda pendente de aprovação.

### Resultado da reconciliação
A aceitação geral não elimina decisões específicas. O pacote continua a exigir definição explícita de quem submete, revê, aprova ajustes, encerra e reabre; se é permitido encerrar com divergência não resolvida; a granularidade por produto/setor/lote; e as condições temporais para casos offline. Não foi introduzido qualquer perfil, limite ou exceção por suposição.

### Limites
Alterações exclusivamente documentais nesta branch. Não houve merge, modelagem de dados, criação de base física, código, compilação, execução de testes, APK ou homologação. O gate do modelo de dados permanece fechado até aprovação explícita da arquitetura consolidada.


## 33. Reconciliação de cancelamentos e reversões — 14 de outubro de 2026

A política de ajustes/cancelamentos/reversões e a política de saldo negativo foram atualizadas para separar direções gerais aceites dos detalhes ainda pendentes. A direção geral registada é: cancelar antes da confirmação sem criar movimento; depois da persistência, corrigir por evento compensatório auditável; manter transferências e reversões de transferência atómicas; não permitir reversão parcial por omissão.

Continuam pendentes as permissões de aprovação, o tratamento de movimentos posteriores/dependentes, os efeitos sobre conferências, lotes e relatórios, a prevenção de repetição e a autoridade que encerra uma investigação. Qualquer exceção à regra de reversão parcial exigirá decisão explícita e critérios próprios.

Apenas documentação foi alterada nesta branch. Não houve merge, modelo de dados, base física, código, compilação, testes executados, APK ou homologação. Próxima auditoria: contrato de backup/restauro e relatórios.


## 34. Auditoria de backup/restauro e relatórios — 14 de outubro de 2026

A revisão da arquitetura, dos requisitos, das decisões pendentes e dos fluxos confirma coerência na direção geral: backup/restauro deve ser local/offline, iniciado por pessoa autorizada, com versão e integridade verificáveis e sem deixar restauro parcial; PDF e gráficos básicos estão no âmbito preliminar, enquanto CSV e preços/moeda permanecem fora até confirmação.

Foram alinhadas as matrizes de estado em `docs/arquitetura-tecnica.md` e a pendência de cancelamentos/reversões em `docs/decisoes-pendentes.md`. Permanecem por definir o formato e versão da cópia, destino, proteção/cifragem, permissões, retenção e recuperação após falha; para relatórios, campos, filtros, permissões de exportação, proteção e destino dos ficheiros. Nenhum destes detalhes foi presumido.

Estado: alterações exclusivamente documentais na branch de trabalho. Não houve merge, modelo de dados, base física, código, compilação, testes executados, APK ou homologação. O próximo passo é consolidar o pacote arquitetural e preparar a revisão formal do proprietário, sem iniciar ainda o modelo de dados.



## 35. Distinção entre gate arquitetural global e pendências por capacidade — 14 de outubro de 2026

Na preparação do pacote de aprovação foi identificada uma ambiguidade entre o gate da matriz arquitetural e a regra do pacote: a formulação anterior podia ser lida como se todas as decisões operacionais pendentes bloqueassem necessariamente a aprovação da arquitetura inteira, embora o pacote admita adiá-las quando a capacidade dependente fique explicitamente fora da modelagem e implementação.

A secção 13 de `docs/arquitetura-tecnica.md` foi corrigida para distinguir:
- **Bloqueios globais:** contradições sobre princípios fundamentais, integridade, operação offline, persistência, fronteiras de camadas ou comportamento essencial; impedem a aprovação arquitetural.
- **Bloqueios por capacidade:** permissões detalhadas, exceções de lotes/vencidos, ciclo operacional completo da conferência, filtros de relatórios e contrato de backup/restauro; impedem modelar ou implementar a capacidade correspondente enquanto a decisão não estiver fechada, mas não necessariamente toda a arquitetura, se a exclusão temporária ficar explícita.

Esta correção não resolve nenhuma das decisões operacionais pendentes, não presume consentimento e não autoriza modelo de dados, base física, código, testes, APK ou homologação. O pacote de aprovação permanece **NÃO APROVADO** até revisão e decisão explícita do proprietário.

A revisão é documental e estática. Nenhum merge foi realizado; as alterações permanecem na branch `docs/reconciliacao-identidade-e-sequencia`.


## 36. Consolidação da conferência diária com pendências — 14 de outubro de 2026

### Trabalho realizado
Foi feita reconciliação documental entre `docs/politica-ciclo-vida-conferencia-diaria.md`, `docs/politica-resolucao-divergencias-inventario.md`, `docs/matriz-proposta-perfis-permissoes.md` e `docs/decisoes-pendentes.md`.

### Regra consolidada
- A conferência sem divergências pode encerrar como **Encerrada sem divergências**.
- A conferência cujo trabalho terminou mas mantém divergências abertas pode encerrar como **Encerrada com pendências**, mediante permissão explícita, motivo, responsável e histórico/corte preservados.
- Se faltar verificação ou autorização necessária, mantém-se **Em revisão**.
- Cada divergência conserva estado e histórico próprios; encerramento, reabertura, entrada posterior e saldo positivo não a resolvem nem ajustam stock automaticamente.
- Reabertura exige permissão e motivo e preserva o encerramento/corte anteriores. A investigação isolada não exige reabrir a conferência inteira quando não há necessidade de corrigir o registo histórico.

### Pendências residuais
Não foram inventados limites numéricos nem atribuídas permissões automaticamente a perfis. Continuam por definir a matriz final por ação, os critérios objetivos de risco/segunda aprovação, estados finais de investigação e granularidade por produto/setor/lote. Os critérios CONF-* e DIF-* continuam propostas não executadas.

### Limites e estado
Esta foi uma alteração exclusivamente documental na branch `docs/reconciliacao-identidade-e-sequencia`. Não houve merge, modelagem/base física, código, compilação, testes executados, APK ou homologação. A arquitetura continua **EM ELABORAÇÃO / NÃO APROVADA**; o gate do modelo de dados permanece fechado.



## 37. Auditoria cruzada de decisões de conferência — 14 de outubro de 2026

### Inconsistência identificada
A política específica e o registo mais recente do proprietário já aceitam documentalmente a possibilidade de encerrar uma conferência como **Encerrada com pendências**, sem resolver divergências abertas. Contudo, alguns documentos de síntese ainda apresentavam essa possibilidade como pergunta por decidir ou descreviam todo o ciclo como não aceite. A documentação também continha formulações antigas sobre autoaprovação que podiam ser lidas como decisão final de nunca a permitir, em vez da direção aceite apenas sob condições futuras.

### Correções realizadas nesta passagem
- `docs/pacote-aprovacao-arquitetura.md`: separa a direção já aceite das permissões e salvaguardas ainda pendentes.
- `docs/modulos.md`: atualiza o estado documental do ciclo de vida sem o apresentar como implementação nem aprovação global.
- `docs/fluxos-e-criterios-propostos.md`: atualiza as perguntas de encerramento e autoaprovação, preservando critérios como propostas não executadas.
- `docs/decisoes-pendentes.md`: harmoniza o quadro P0, os pontos de revisão e o texto antigo sobre autoaprovação com as decisões mais recentes.
- `docs/arquitetura-tecnica.md`: distingue a decisão documental de encerramento com pendências dos detalhes de autorização ainda abertos.

### Estado cruzado após as correções
- A possibilidade de **Encerrada com pendências** está aceite documentalmente, mas só com permissão explícita, motivo, responsável e preservação do corte/histórico; as divergências continuam abertas até resolução explícita.
- A autoaprovação limitada é apenas uma possibilidade condicionada. Não fica ativa por omissão; condições/limites e critérios de segunda aprovação ainda precisam de definição.
- A arquitetura global permanece **EM ELABORAÇÃO / NÃO APROVADA**. SQLite/Room e bibliotecas específicas continuam propostas, e o gate do modelo de dados permanece fechado.
- A revisão foi estática e documental; não equivale a revisão independente do GitHub Copilot nem a teste executado.

### Próxima sequência
1. Fazer uma verificação final de coerência e links entre os documentos de arquitetura e as políticas normativas.
2. Solicitar ao GitHub Copilot uma revisão independente, somente leitura, sem edição, commits ou implementação.
3. Analisar criticamente o parecer do Copilot e corrigir apenas problemas comprovados.
4. Preparar o pacote para decisão explícita do proprietário. Não abrir merge para `main`, não iniciar modelo de dados e não implementar sem os respetivos gates.

### Limites
Alterações exclusivamente documentais na branch `docs/reconciliacao-identidade-e-sequencia`. Não houve merge, modelo de dados, base física, código, compilação, testes executados, APK ou homologação.


## 8. Acompanhamento da consolidação documental — 14 de outubro de 2026

**Branch de trabalho:** `docs/consolidacao-regras-criticas-2026-10-14`, criada a partir de `docs/reconciliacao-identidade-e-sequencia`. Nenhuma alteração foi feita em `main`; não foi aberto PR nem executada implementação.

### Alterações efetuadas nesta branch

1. **`docs/requisitos.md`** — alinhada a linguagem sobre a política base de saldo negativo, a direção funcional do alerta e a política de corte/delta da conferência. As formulações anteriores que tratavam a direção do alerta como ainda sem aceitação funcional foram substituídas por linguagem que preserva o estado real: direção aceite documentalmente; permissões e detalhes operacionais pendentes.
2. **`docs/politica-ciclo-vida-conferencia-diaria.md`** — eliminada uma formulação residual que dava a entender que o encerramento com divergência dependia de uma futura decisão de negócio. Agora a regra diz que pode terminar como **Encerrada com pendências**, desde que exista autorização explícita e estejam cumpridas as verificações obrigatórias.
3. **`docs/contrato-alerta-saldo-negativo-e-reconciliacao.md`** — criado contrato funcional mínimo que separa alerta/investigação, conferência e ajuste; descreve informação funcional do alerta, algoritmo lógico de delta, condições para bloquear regularização automática, separação de permissões e critérios candidatos de teste. Não define campos físicos nem estados finais de implementação.
4. **`docs/matriz-proposta-perfis-permissoes.md`** — alinhada a introdução e as perguntas pendentes com a aceitação documental dos três perfis iniciais (Operador, Supervisor/Responsável e Administrador) e da autoaprovação limitada apenas como possibilidade condicionada. A matriz por ação continua proposta; a aceitação não ativa permissões.
5. **`docs/fluxos-e-criterios-propostos.md`** — alinhada a secção de lotes com a direção aceite: rastreabilidade configurável por produto, FEFO como sugestão sem seleção silenciosa e bloqueio padrão da saída/venda normal de lote vencido. Permanecem pendentes a lista de produtos sujeitos a lote obrigatório, os limiares de alerta e critérios de exceção. Também foram corrigidas formulações residuais que tratavam a direção de corte temporal como ainda não aceite.

### Regras preservadas

- A política diferenciada de saldo negativo mantém-se selecionada; não foi reaberta.
- Operações não relacionadas continuam sujeitas aos seus controlos próprios; a pendência não é bloqueio global.
- Entrada posterior ou saldo positivo não encerra automaticamente a pendência.
- Contagem não altera saldo; regularização é evento separado e aplica o delta ao saldo corrente após revalidar movimentos posteriores.
- Se a ordem temporal, o histórico ou o delta não forem fiáveis, a regularização automática fica bloqueada e segue para revisão.
- **Encerrada com pendências** encerra a atividade de conferência, não a investigação nem a divergência.
- A autoaprovação do conferente não está ativa por defeito; só poderá existir sob permissão e condições/limites explicitamente aprovados.
- A matriz final de permissões, granularidade por produto/setor/lote, critérios de risco/segunda aprovação e detalhes de relógio offline continuam pendentes.

### Limites e validação

Esta atualização é uma consolidação documental, não uma auditoria independente de todos os documentos nem uma aprovação arquitetural. Não houve código, esquema físico, telas finais, compilação, APK, execução de testes ou homologação. Os critérios candidatos permanecem **não executados**.

### Próximas verificações

1. Repetir a leitura cruzada dos requisitos, política de saldo negativo, política de conferência, política de divergências, ajustes/reversões, matriz de permissões, proposta de dados e pacote arquitetural.
2. Fazer leitura cruzada final da recomendação de lotes configuráveis por produto e FEFO como sugestão, distinguindo-a da lista de produtos obrigatoriamente controlados e dos limiares de alerta ainda pendentes.
3. Revalidar a matriz de permissões já alinhada, conferindo que distingue submeter, rever, aprovar/executar regularização e encerrar/reabrir conferência ou investigação.
4. Apresentar ao proprietário apenas as decisões operacionais que continuam realmente necessárias antes do gate de aprovação arquitetural.


## 9. Revisão cruzada de coerência — atualização de 14 de outubro de 2026

**Âmbito:** leitura cruzada de `docs/pacote-aprovacao-arquitetura.md`, `docs/arquitetura-tecnica.md`, `docs/decisoes-pendentes.md`, `docs/modulos.md`, `docs/banco-dados.md`, `docs/politica-resolucao-divergencias-inventario.md`, `docs/politica-ajustes-cancelamentos-reversoes.md`, `docs/politicas-estoque-negativo-e-reversoes.md`, `docs/politica-unidades-e-precisao.md`, `docs/politica-ciclo-vida-conferencia-diaria.md`, `docs/fluxos-e-criterios-propostos.md` e `docs/matriz-proposta-perfis-permissoes.md`.

### Inconsistências residuais corrigidas nesta passagem

1. **Achados históricos A-01/A-02/A-03:** alguns parágrafos antigos ainda diziam que a política de saldo negativo não tinha decisão, que o corte da conferência não fora escolhido e que nenhuma direção de lotes fora aceite. Foram explicitamente marcados como históricos/supersedidos em parte, preservando o seu valor como registo da auditoria original.
2. **Decisões pendentes:** alinhada a linguagem sobre a autoaprovação limitada e a segunda aprovação proporcional ao risco com as direções aceites em 14 de outubro. A possibilidade de encerrar com divergências como **Encerrada com pendências** deixou de aparecer como uma escolha de negócio ainda por decidir; permanecem pendentes permissões e regras detalhadas.
3. **Matriz de permissões:** o aditamento de 13 de outubro foi identificado como histórico onde dizia que a autoaprovação ainda aguardava decisão. Os aditamentos de 14 de outubro continuam a ser a referência atual: autoaprovação apenas condicional, não ativa por omissão.
4. **Arquitetura técnica:** a matriz consolidada foi alinhada com a direção aceite para o alerta de saldo negativo, corte/delta da conferência, estados de conferência e autoaprovação/segunda aprovação.
5. **Proposta de banco de dados:** a lista de questões a decidir deixou de tratar a política base de saldo negativo como escolha inteiramente aberta; preserva como pendentes os detalhes de permissões, reversões, ajustes e implementação.

### Estado resultante

- **A-01 — saldo negativo:** parcialmente tratado documentalmente; política base e direção do alerta registadas. Permissões, encerramento da investigação, alinhamento de reversões e testes continuam pendentes.
- **A-02 — conferência diária:** direção funcional do corte, delta e encerramento com pendências registada. Regras temporais offline, permissões, reabertura detalhada, granularidade e testes continuam pendentes.
- **A-03 — lotes/validades:** direção geral registada: configuração por produto, FEFO como sugestão e bloqueio padrão da saída/venda normal de lote vencido. Lista de produtos obrigados a lote, limiares, validade desconhecida e exceções continuam pendentes.
- **A-04 — backup/restauro:** permanece aberto; formato, destino, proteção, retenção, compatibilidade, permissões e recuperação segura precisam de contrato suficientemente definido.
- **A-05 — critérios de aceitação:** continuam não aprovados como conjunto final e não executados. Não se declara teste aprovado por inspeção documental.
- **A-06 — correção de produtos:** fluxo documental candidato existente; campos editáveis, duplicados, unidade, permissões, desativação e auditoria ainda precisam de consolidação.
- **A-07 — autoaprovação:** modalidade limitada aceite apenas condicionalmente; critérios objetivos, limites e segunda aprovação baseada no risco continuam por definir.

### Limites e próximo gate

A auditoria é documental/estática. Não foram executados testes, criada base física, escrito código de aplicação, compilado APK ou feita homologação. A arquitetura global continua **EM ELABORAÇÃO / NÃO APROVADA**. Antes do gate de aprovação, o pacote arquitetural deve receber uma revisão final do proprietário; só depois poderá começar o modelo de dados documental, sem criar ainda a base física.


## 10. Auditoria final de consolidação para revisão independente — 15 de outubro de 2026

**Âmbito e método:** inspeção estática cruzada do pacote de aprovação, arquitetura técnica, requisitos, proposta conceptual de dados, decisões pendentes, matriz de perfis, fluxos de aceitação e políticas de conferência, alerta e reversões. Não constitui teste de execução nem auditoria independente do Copilot. As secções históricas anteriores conservam o estado da data em que foram escritas; esta secção regista o resultado mais recente.

### Correções documentais nesta passagem

1. `docs/arquitetura-tecnica.md`: corrigido o estado dos três perfis iniciais, já aceites como nomes, sem aprovar a matriz de permissões; clarificado que a direção geral de cancelamento/reversão já foi aceite, mas o procedimento completo continua pendente.
2. `docs/requisitos.md`: substituída formulação residual que apresentava toda a política de reversão como ainda não aprovada, distinguindo a direção aceite dos detalhes operacionais ainda abertos.
3. A passagem anterior reconciliou `docs/decisoes-pendentes.md` (alerta, lotes e reversões) e o achado A-03 deste relatório. Nenhuma regra de negócio nova foi aprovada por estas correções.

### Resultado por eixo

| Eixo | Conclusão da auditoria estática | Gate residual |
| --- | --- | --- |
| Saldo negativo e alerta | Política diferenciada e direção do alerta alinhadas; pendência não fecha por saldo positivo e não bloqueia operações não relacionadas. | Permissões, critérios de encerramento/reabertura e escalonamento. |
| Conferência e ajustes | Corte histórico preservado; contagem separada do ajuste; delta revalidado aplicado ao saldo corrente; encerramento com pendências não encerra investigação. | Ordem temporal offline, concorrência, granularidade, reabertura e aprovações por risco. |
| Reversões | Direção compensatória, integral por omissão, atómica para transferência; dependências posteriores e conferência encerrada exigem revisão controlada. | Procedimento de dependências, lotes, autoridade, efeitos de reversão que produza saldo negativo. |
| Perfis | Três perfis iniciais aceites; menor privilégio; administrador sem poderes críticos implícitos; autoaprovação apenas condicional. | Matriz por ação, recuperação de acesso, limites de autoaprovação e segunda aprovação. |
| Backup/restauro | Requisito local/offline, validação de integridade, compatibilidade e não-restauro parcial constam do pacote, arquitetura e fluxos candidatos BACKUP-01 a BACKUP-07. | Contrato de formato/versionamento, destino, proteção, retenção, permissões, cópia anterior e recuperação. Não implementar só por estar na Fase 1 do roadmap. |
| Dados e aceitação | Proposta de dados continua conceptual; critérios de aceitação são candidatos não executados. | Aprovação arquitetural, autorização própria de modelagem e evidência futura de testes. |

### Riscos que exigem revisão independente antes de aprovar a arquitetura

- Restauro de cópia antiga: definir como preservar integridade do conjunto restaurado, evitar mistura/duplicação de históricos e impedir substituição parcial. A política de preservação de estado anterior e de trilho de auditoria de restauro ainda não está fechada.
- Identidade/segurança offline: criação do primeiro administrador, recuperação de acesso, revogação de permissões e separação de funções críticas precisam de contrato verificável.
- Concorrência e relógio offline: a revalidação do delta exige ordem confiável dos movimentos; quando não for demonstrável, não regularizar automaticamente.
- Correção de produto com histórico: campos sensíveis, unidade de medida, duplicados, desativação e preservação de referências ainda requerem decisão.
- O pacote de aprovação não deve declarar resolvidas capacidades que dependem de decisões adiadas. Adiar é possível somente com bloqueio explícito da respetiva implementação.

**Conclusão:** a consolidação documental está pronta para uma segunda leitura independente, **não** para homologação nem aprovação automática da arquitetura. A arquitetura global permanece **EM ELABORAÇÃO / NÃO APROVADA**. Esta inspeção não verificou código executável, base física, APK, testes ou funcionamento do produto. Nenhuma alteração à `main`, merge ou PR foi autorizada por este relatório.
