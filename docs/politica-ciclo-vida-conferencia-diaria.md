# Política proposta — ciclo de vida da conferência diária

> **Enquadramento atualizado em 10-12-2026:** a conferência diária é uma capacidade integrada no módulo de Inventário, não um módulo independente. A matriz v1.0 aprova o fluxo-base de contagem, divergência, revisão, aprovação e ajuste separado. Os estados e detalhes operacionais deste documento permanecem referência de trabalho onde não contradizem a matriz; não são implementação nem esquema físico aprovado.

**Estado por assunto:** a direção geral do corte temporal, da separação entre contagem e ajuste, da revalidação do saldo corrente e do encerramento operacional como “Encerrada com pendências” foi aceite documentalmente. Os critérios operacionais aqui consolidados continuam sujeitos à aprovação do pacote arquitetural e das permissões por capacidade. Não implementada, testada ou homologada; não aprova esquema físico nem código.

## 1. Objetivo

Definir um ciclo simples e rastreável para conferência diária sem obrigar o armazém a parar todas as operações, e sem comparar uma contagem física com um saldo de um momento diferente.

## 2. Ciclo de vida recomendado

Estados propostos:
1. **Rascunho:** conferência criada, ainda sem submissão.
2. **Em contagem:** linhas/produtos estão a ser contados.
3. **Submetida:** contagens registadas; alterações passam a exigir correção rastreável.
4. **Em revisão:** existem diferenças, dados inválidos ou casos que exigem autorização.
5. **Encerrada:** revisão concluída; diferenças resolvidas ou formalmente deixadas pendentes conforme permissão/política aprovada.
6. **Reaberta:** estado excecional, com motivo, autor e instante; mantém o histórico anterior.
7. **Cancelada:** estado terminal proposto para uma conferência que não prossegue; exige motivo e responsável, não apaga a contagem nem os eventos já registados e não cria ajuste contabilístico.

A conferência pode terminar sem diferenças ou como **Encerrada com pendências**, conforme a direção funcional aceite documentalmente em 14 de outubro de 2026. Uma diferença não deve ser escondida para permitir o encerramento. Se faltarem verificações obrigatórias ou autorização explícita para encerrar com pendências, a conferência permanece **Em revisão**. Encerrar a conferência não encerra a investigação nem regulariza o saldo.

## 3. Corte temporal e movimentos durante a contagem

**Recomendação:** cada conferência deve ter um instante de corte explícito e inequívoco. O saldo esperado é calculado a partir dos movimentos válidos até esse corte. A contagem física deve referir-se à quantidade observada no instante registado para a linha.

Não bloquear globalmente o armazém como regra padrão. Se houver movimentos depois do corte ou durante a contagem:
- esses movimentos continuam registados normalmente;
- não alteram retroativamente o saldo esperado no corte;
- a diferença da contagem é calculada contra o esperado do corte;
- antes de confirmar um ajuste, o sistema revalida movimentos posteriores e aplica o delta validado ao saldo corrente, não substitui o saldo corrente pela quantidade contada;
- a interface deve avisar quando movimentos posteriores tornam a contagem desatualizada ou impedem calcular o ajuste com segurança.

Exemplo: saldo no corte 11, físico contado 13, diferença +2. Depois do corte ocorre uma saída real de 1; o saldo corrente passa a 10. Se o ajuste +2 for validado, o saldo corrente passa a 12 — não a 13 — porque a saída posterior continua válida. A transferência posterior deve ser validada contra o saldo corrente no momento da confirmação.

Se não for possível identificar de forma confiável o corte, a sequência de movimentos ou o delta aplicável, bloquear a regularização automática e encaminhar para revisão; não adivinhar nem substituir o saldo corrente.

## 4. Permissões — matriz candidata

Os nomes abaixo são funções propostas, não contas nem perfis já aprovados:
- **Operador:** iniciar/contar e submeter conferência; consultar resultado próprio conforme configuração.
- **Revisor:** analisar diferença, corrigir uma contagem submetida com trilho de auditoria e encaminhar casos.
- **Responsável autorizado:** confirmar ajuste de stock e encerrar/reabrir conferência conforme limites autorizados.
- **Administrador:** gerir utilizadores/configurações e executar operações administrativas explicitamente permitidas; não recebe automaticamente autorização para apagar histórico.

Para reduzir burocracia, a mesma pessoa poderá contar e rever divergências pequenas apenas se o proprietário aprovar essa regra. Como recomendação de controlo, ajustes devem sempre exigir permissão explícita; segunda aprovação por limite permanece pendente até se definir o limite e o risco operacional. A interface deve explicar o que o utilizador pode fazer a seguir quando não tem permissão.

## 5. Correções, encerramento e reabertura

- Antes da submissão, permitir editar ou cancelar o rascunho, registando o motivo quando aplicável; cancelar a conferência não cria movimento de estoque.
- Após início/submissão, eventual cancelamento deve seguir permissão e motivo explícitos, preservando o histórico e sem apagar movimentos ou ajustes já confirmados.
- Depois da submissão, preservar a versão submetida; correções devem registar valor anterior, valor novo, motivo, autor e instante.
- Encerrar só quando os campos obrigatórios e as verificações/autorização exigidas estiverem completos. Se ainda houver divergências em investigação, só pode encerrar no estado explícito **“Encerrada com pendências”**, nunca como conforme/resolvida.
- Para encerrar com pendências, exigir permissão explícita, motivo do encerramento, responsável e referência/histórico da conferência; cada divergência aberta deve continuar identificável e rastreável. Se faltar verificação ou autorização obrigatória, permanecer **Em revisão**.
- Reabrir exige permissão explícita e motivo obrigatório, registando autor e instante e preservando o encerramento anterior, o corte temporal e todo o histórico.
- Uma entrada posterior ou saldo positivo não encerra automaticamente uma divergência antiga.
- A conferência não cria ajuste automaticamente; o ajuste é um evento separado.
- Uma contagem repetida não deve apagar silenciosamente a contagem anterior.

## 6. Critérios candidatos

- **CONF-01:** cada conferência tem corte explícito e saldo esperado calculável nesse corte.
- **CONF-02:** movimentos após o corte não alteram retroativamente o esperado histórico.
- **CONF-03:** ajuste validado aplica o delta ao saldo corrente, considerando movimentos posteriores; nunca substitui o saldo corrente pelo físico contado no corte.
- **CONF-04:** se a sequência temporal ou o cálculo do delta não for confiável, não se confirma ajuste automático.
- **CONF-05:** submissão congela a versão submetida; correções posteriores são rastreáveis.
- **CONF-06:** reabertura exige permissão e motivo, sem apagar o encerramento anterior.
- **CONF-07:** utilizador sem permissão não consegue ajustar nem encerrar operação protegida.
- **CONF-08:** conferência e ajuste são eventos separados.
- **CONF-09:** diferenças pendentes permanecem visíveis e não são fechadas por entrada posterior.
- **CONF-10:** duas operações concorrentes não podem aplicar ajuste/transferência parcial nem usar saldo obsoleto sem revalidação.

Os critérios não foram executados nem homologados.

## 7. Decisões de negócio ainda pendentes

- Matriz final de permissões por ação, incluindo quem submete, revê, encerra com pendências e reabre.
- Critérios objetivos de elegibilidade e campos adicionais eventualmente obrigatórios por tipo de divergência; não há limite numérico universal definido.
- Condições e autoridade para resolver cada investigação, incluindo casos suspeitos/recorrentes e segunda aprovação baseada no risco.
- Granularidade definitiva por produto, setor e lote, e regras de relógio/fuso horário para casos offline.
- Prazo de reabertura, se vier a ser necessário; até lá, toda reabertura exige permissão e motivo, sem apagar o histórico.

## 8. Limites

Esta política é uma proposta de processo e não define tabelas, colunas, tipos SQL, Room/SQLite, migrações ou implementação. Deve ser reconciliada com as políticas de divergência, ajustes/reversões, saldo negativo, unidades e arquitetura técnica antes da aprovação.

## 9. Autoaprovação do ajuste pelo conferente — histórico reconciliado

Esta secção registava a recomendação antes da decisão posterior do proprietário. A direção atual consta das secções 13 e 14 e prevalece sobre a formulação histórica: **a autoaprovação limitada foi aceite como possibilidade condicionada**, não como direito automático de qualquer perfil. Exige permissão específica e condições/limites previamente definidos e aprovados; até esses detalhes serem fechados, não se presume que uma pessoa possa autoaprovar.

Casos suspeitos, recorrentes, acima dos limites ou sujeitos a segunda aprovação baseada no risco devem ser encaminhados para outra pessoa autorizada. A auditoria distingue quem contou e quem aprovou, mesmo quando for a mesma pessoa. Nenhum limite quantitativo ou monetário universal está definido. O ajuste permanece separado da contagem e aplica-se ao saldo corrente revalidado, considerando movimentos posteriores.


## 10. Aditamento — direção geral aceite (13 de outubro de 2026)

O proprietário aceitou a direção geral recomendada: corte temporal explícito; separação entre estados do ciclo de vida e resultados da comparação; contagem sem alteração automática do saldo; regularização separada, autorizada, justificada e auditável; revalidação dos movimentos posteriores e aplicação do delta ao saldo corrente, nunca substituição do saldo corrente por uma contagem antiga. Se a sequência temporal ou o delta não forem fiáveis, a regularização automática fica bloqueada e segue para revisão.

**Continuam pendentes antes de fechar esta capacidade:** matriz concreta de permissões; quem submete, revê, encerra e reabre; condições/limites da autoaprovação já aceite apenas de forma condicionada; critérios objetivos de segunda aprovação baseada no risco; granularidade por setor/produto/lote; e regras de relógio/fuso horário para casos operacionais concretos. A possibilidade de encerrar com divergências foi decidida posteriormente e está consolidada na secção 12.

**Estado atualizado:** direção geral aceite documentalmente; ciclo operacional completo ainda não aprovado como parte da arquitetura e não implementado/testado/homologado.

## 11. Aditamento — encerramento com pendências identificadas (14 de outubro de 2026)

O proprietário aprovou documentalmente a direção funcional de permitir encerrar operacionalmente uma conferência diária com divergências ainda abertas, **desde que o estado seja explicitamente “Encerrada com pendências”**, por utilizador com permissão, com motivo/responsável e histórico preservado.

Regras aceites:
- **Encerrada sem divergências:** a conferência terminou sem diferenças pendentes.
- **Encerrada com pendências:** o trabalho da conferência terminou, mas uma ou mais divergências continuam sob investigação; não equivale a “resolvida” ou “conforme”.
- **Em revisão:** a conferência ainda não pode ser encerrada porque faltam verificações ou autorizações necessárias.
- Cada divergência mantém o seu próprio estado e rastreabilidade. O encerramento da conferência não elimina, regulariza nem fecha automaticamente as pendências.
- A resolução posterior exige ação explícita e auditável; qualquer ajuste de estoque continua separado e sujeito às permissões próprias.
- Entrada posterior ou saldo positivo não fecha automaticamente uma divergência anterior.
- Reabertura exige permissão explícita e motivo, preservando o encerramento, o corte e o histórico anteriores.

**Detalhes ainda pendentes:** quem, na matriz final, pode encerrar com pendências; campos obrigatórios e critérios de elegibilidade; prazo/condições de reabertura; estados e responsáveis de cada investigação. A aceitação não aprova a arquitetura nem autoriza modelagem, implementação, testes ou homologação.


## 12. Consolidação operacional — encerramento e reabertura (14 de outubro de 2026)

Para eliminar ambiguidades entre os aditamentos anteriores, aplica-se a seguinte interpretação consolidada, sem substituir a aprovação do pacote arquitetural:

- **Encerrada sem divergências:** não existem divergências abertas associadas à conferência.
- **Encerrada com pendências:** a atividade de conferência terminou, mas uma ou mais divergências continuam abertas/em investigação. Este estado nunca significa “conforme” nem “resolvida”.
- **Em revisão:** faltam verificações ou autorizações necessárias para o encerramento pretendido.
- **Autorização:** pode encerrar com pendências apenas utilizador a quem tenha sido atribuída explicitamente essa permissão; o nome do perfil, inclusive Administrador, não concede esse poder automaticamente.
- **Dados mínimos:** motivo do encerramento, responsável, instante, referência e corte da conferência preservados. Cada divergência mantém a sua referência, diferença, motivo conhecido ou “motivo não identificado”, estado e histórico. Campos adicionais específicos podem ser exigidos pela natureza da ocorrência.
- **Sem encerramento enganador:** a falta de autorização ou de verificação obrigatória mantém a conferência em revisão. Não se exige resolver artificialmente a divergência para fechar o trabalho, mas ela não pode ser escondida nem marcada como resolvida.
- **Reabertura:** permissão explícita e motivo obrigatório; preservar versão, corte, encerramento e eventos anteriores. Se apenas a investigação de uma divergência continua, não reabrir a conferência inteira sem necessidade; manter a investigação separada.
- **Sem efeitos implícitos:** encerramento, reabertura ou entrada posterior não criam ajuste e não resolvem automaticamente uma divergência.

**Permanecem pendentes:** a matriz final por ação, os critérios de risco/segunda aprovação e a granularidade por produto/setor/lote. Esta consolidação não define tabelas, colunas ou implementação. Critérios CONF-* continuam propostos e não executados.
