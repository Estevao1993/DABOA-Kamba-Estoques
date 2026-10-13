# Auditoria cruzada de coerência documental — DABOA Kamba Estoques v1.0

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

### A-01 — Política de saldo negativo com força normativa desigual

**Severidade:** alta — resolver antes de aprovar os fluxos de movimentação e o modelo de dados.

- docs/requisitos.md diz que a transferência deve ser atómica e “não permitir saldo negativo na origem, conforme política a aprovar”.
- docs/arquitetura-tecnica.md condiciona o teste de bloqueio de estoque negativo à confirmação dessa regra.
- docs/decisoes-pendentes.md pede ao proprietário que confirme se todas as saídas acima do saldo devem ser bloqueadas e se haverá exceções.

**Problema:** os textos não deixam inteiramente claro se o bloqueio de saldo negativo já é uma regra aprovada ou ainda uma decisão de produto. A ressalva “conforme política a aprovar” não elimina totalmente a diferença de força normativa entre os documentos.

**Tratamento recomendado:** manter a política como pendente até decisão explícita do proprietário; depois atualizar requisitos, arquitetura, fluxos de entrada/saída/transferência e critérios de teste com a mesma formulação. Esta auditoria não escolhe a política.

### A-02 — Conferência diária: corte temporal e ciclo de vida ainda insuficientemente definidos

**Severidade:** alta — resolver antes da aprovação do modelo de dados.

- docs/modulos.md lista saldo de abertura/corte, esperado, físico, diferença e estados propostos, mas afirma que os estados e transições não estão aprovados.
- docs/requisitos.md usa um período e corte temporal definidos como pressuposto da fórmula.
- docs/arquitetura-tecnica.md remete os detalhes da conferência para contratos e modelo de dados.

**Questões por resolver:** instante de corte; inclusão/exclusão de movimentos ocorridos durante a contagem; abertura e fecho; tratamento de operações atrasadas; reabertura/correção; responsável e permissões; efeito de diferenças; auditoria.

**Tratamento recomendado:** elaborar um fluxo funcional com exemplos cronológicos e resultados esperados, revisto pelo proprietário, antes de modelar tabelas e relações.

### A-03 — Granularidade do saldo e dos lotes

**Severidade:** alta — resolver antes de fechar o modelo de dados.

- A fórmula e a consulta de estoque trabalham por produto e setor/local.
- A proposta de banco de dados mantém em aberto os saldos por setor e por lote, bem como critérios FEFO/expiração.
- Requisitos incluem lotes, fabricação, validade e alertas.

**Risco:** sem decidir se a rastreabilidade por lote é obrigatória para todos os produtos ou apenas para produtos configurados para lote, podem surgir saldos, transferências e contagens incompatíveis.

**Tratamento recomendado:** definir a regra funcional de aplicabilidade dos lotes e como entradas, saídas, transferências e inventário identificam o lote, sem assumir agora um esquema físico.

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
- política de saldo negativo;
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

**Conclusão:** a documentação está relativamente coerente quanto ao âmbito, às tecnologias já escolhidas e aos invariantes centrais, mas a arquitetura ainda não está pronta para aprovação final. Os achados A-01 a A-05 devem ser tratados ou explicitamente aceites como pendências pelo proprietário antes da transição para a modelagem de dados.


## 7. Aditamento de acompanhamento — 13 de outubro de 2026

**Documentos adicionais inspecionados:** `docs/fluxos-e-criterios-propostos.md` e `docs/politicas-estoque-negativo-e-reversoes.md`, além da versão atualizada de `docs/requisitos.md`.

Este aditamento complementa a inspeção anterior; não substitui as conclusões nem transforma propostas em decisões aprovadas.

### Estado dos achados após a leitura adicional

- **A-01 — Saldo negativo e reversões: parcialmente tratado documentalmente.** A versão atualizada dos requisitos declara explicitamente que a política continua pendente. O documento de políticas apresenta alternativas, riscos e critérios NEG/REV. Não existe decisão do proprietário nem teste executado; portanto, o achado permanece aberto para decisão.
- **A-02 — Conferência diária: detalhado, mas não resolvido.** O documento de fluxos descreve etapas candidatas e um exemplo cronológico com movimento durante a contagem. Corte temporal, tratamento de movimentos durante a contagem, fecho, reabertura e permissões continuam pendentes.
- **A-03 — Lotes e granularidade do saldo: alternativas documentadas.** Foram registadas três alternativas de aplicabilidade dos lotes e perguntas complementares sobre transferências, contagens, validade e FEFO. Nenhuma alternativa foi aprovada; o achado permanece aberto.
- **A-04 — Backup/restauro: permanece aberto.** A leitura adicional não resolve destino, proteção, retenção, compatibilidade de versões ou política de recuperação. A implementação deve continuar dependente dos contratos de persistência e integridade aprovados.
- **A-05 — Critérios de aceitação: melhor estruturados, ainda não aprovados nem executados.** Os documentos agora incluem cenários propostos T-01 a T-09 e NEG/REV, com resultados esperados e evidências. Ainda é necessário aprovar as políticas subjacentes, fechar pré-condições e valores de teste e executar os testes numa fase autorizada.

### Conclusão atualizada

A documentação ganhou detalhe operacional para conferência diária, lotes, saldo negativo, cancelamentos/reversões e testes. **Não há base para fechar A-01 a A-05 neste momento.** A-01, A-02 e A-03 estão mais explícitos; A-04 continua dependente de decisões e contratos; A-05 tem modelos de teste, mas não evidência de execução. A arquitetura continua em elaboração e aguarda revisão/aprovação explícita do proprietário.

**Limites mantidos:** esta é uma atualização de auditoria documental estática. Não foram executados código ou testes, não foi criada base física nem APK, e não se autoriza implementação ou homologação.


## 8. Acompanhamento — aprofundamento do corte da conferência diária

**Documento revisto:** `docs/fluxos-e-criterios-propostos.md`.

Foi acrescentada uma comparação documental de três modelos possíveis para o corte temporal da conferência: corte na abertura, corte no início da contagem e corte escolhido explicitamente. Incluiu-se um exemplo numérico (saldo esperado de 100, saída de 5 durante a contagem e contagem física de 95) para demonstrar que diferentes políticas podem produzir resultados diferentes.

- **A-02 — estado:** mais bem especificado, ainda aberto. A comparação torna consequências e perguntas explícitas, mas não escolhe o modelo, não resolve movimentos retroativos/atrasados, rascunhos, permissões, encerramento ou reabertura. É necessária decisão explícita do proprietário e posterior atualização coerente dos documentos afetados.
- **Integridade:** o documento continua a afirmar que a conferência não altera automaticamente o estoque contabilístico. Qualquer ajuste futuro deverá ser um procedimento separado, formalmente definido, autorizado e auditável.
- **Validação:** inspeção documental apenas. Nenhum teste foi executado e não há evidência de implementação.

Este aprofundamento não altera o estado de aprovação da arquitetura nem autoriza modelagem física ou código.


## 9. Acompanhamento — ciclo de vida da conferência diária

Foi acrescentada em `docs/fluxos-e-criterios-propostos.md` uma tabela de estados candidatos (rascunho, em contagem, submetida, em revisão, encerrada e cancelada), transições possíveis, salvaguardas, invariantes e perguntas de permissão/duplicidade/retoma.

- **A-02 — estado:** mais detalhado documentalmente, ainda aberto. O ciclo de vida é uma proposta e não uma máquina de estados aprovada. Faltam decisões sobre perfis, revisão obrigatória, corte ao retomar rascunhos, devolução para correção, reabertura e conferências sobrepostas.
- **Integridade mantida:** contagem não é movimentação; divergência não altera automaticamente o saldo; correções devem preservar histórico; ajustes, se aprovados, serão operações separadas.
- **Evidência:** inspeção estática dos documentos e confirmação do commit. Não foram executados testes, código ou APK.

A modelagem de dados e a implementação continuam fora do escopo desta atualização e sujeitas às aprovações/autorização próprias.


## 10. Acompanhamento — fluxo candidato de lotes e validade

O documento `docs/fluxos-e-criterios-propostos.md` foi ampliado com um fluxo candidato para configuração de rastreabilidade, entrada, saldo por lote/local, saída, transferência, contagem, alertas, produto vencido e correções. Foram explicitadas perguntas de aceitação e seis testes candidatos LOT-01 a LOT-06.

- **A-03 — estado:** mais detalhado, ainda aberto. A obrigatoriedade e granularidade dos lotes, FEFO, datas obrigatórias, limiar dos alertas e comportamento de operações sobre lotes expirados continuam sem decisão do proprietário.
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
