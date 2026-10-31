# Política proposta — ciclo de vida da conferência diária

**Estado documental atualizado (2026-10-31):** a arquitetura-base Android/Kotlin/Jetpack Compose com Room/SQLite foi aprovada em 25 de outubro de 2026. A direção funcional geral desta política foi aceite documentalmente, mas os detalhes operacionais explicitamente pendentes continuam por fechar. Não implementada, testada ou homologada; não aprova esquema físico nem código.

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

A conferência pode terminar sem diferenças. Uma diferença não deve ser escondida para permitir o encerramento. Conforme a direção decidida documentalmente em A–D, uma conferência com divergência não resolvida só pode ser encerrada como **“Encerrada com pendências”**, mediante permissão específica, motivo e responsável; esse encerramento não resolve a investigação. Se o sistema não puder representar esse estado distinto, a conferência permanece em revisão.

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

## 4. Permissões e autorização

Aplicam-se os perfis-base **Operador, Supervisor/Responsável e Administrador**, conforme a matriz mínima decidida documentalmente nas decisões A–D e na [matriz de perfis e permissões](matriz-proposta-perfis-permissoes.md). As designações antigas “Revisor” e “Responsável autorizado” não constituem perfis adicionais.

- **Operador:** pode contar e submeter conferências no âmbito atribuído; pode rever/encaminhar uma divergência sem que isso lhe conceda autorização para ajustar.
- **Supervisor/Responsável:** pode rever e executar apenas as ações para as quais tenha permissão explícita, incluindo eventual confirmação de ajuste e encerramento com pendências.
- **Administrador:** gere utilizadores/configurações atribuídas; não recebe automaticamente poderes de ajuste, reversão, encerramento com pendências ou restauro.

A contagem e o ajuste são eventos separados. A autorização é validada no ponto de confirmação. A autoaprovação pelo próprio conferente permanece desativada por omissão. Quando a política de risco exigir segunda aprovação, esta deve ser feita por pessoa diferente do solicitante. Configuração por conta/âmbito, limites objetivos e critérios de segunda aprovação continuam por especificar.

## 5. Correções, encerramento e reabertura

- Antes da submissão, permitir editar ou cancelar o rascunho, registando o motivo quando aplicável; cancelar a conferência não cria movimento de estoque.
- Após início/submissão, eventual cancelamento deve seguir permissão e motivo explícitos, preservando o histórico e sem apagar movimentos ou ajustes já confirmados.
- Depois da submissão, preservar a versão submetida; correções devem registar valor anterior, valor novo, motivo, autor e instante.
- Encerrar só quando os campos obrigatórios e a revisão definida estiverem completos. Uma conferência com divergência não resolvida só pode ser encerrada como **“Encerrada com pendências”** mediante permissão específica, motivo e responsável; o encerramento não resolve nem apaga a investigação. Se esse estado distinto não puder ser representado, manter a conferência em revisão.
- Reabrir exige permissão e motivo, preservando encerramento e histórico anteriores.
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

## 7. Parâmetros operacionais ainda pendentes

As decisões A–D já estabeleceram os perfis-base, a autorização explícita para operações críticas e a possibilidade de encerramento **com pendências**, desde que exista permissão específica e a pendência permaneça visível e rastreável. Portanto, estes princípios não estão globalmente em aberto.

Continuam por definir:
- Configuração concreta das permissões por conta/âmbito e responsáveis por cada etapa do fluxo.
- Condições e limites objetivos para eventual segunda aprovação; autoaprovação continua desativada por omissão.
- Prazo, condições e autoridade para reabertura, preservando o corte e o histórico anterior.
- Granularidade da conferência por produto, setor e, quando aplicável, lote.
- Tratamento de produtos/unidades e movimentos sem instante confiável.
- Fuso horário, relógio do dispositivo e correção temporal em operação offline.

## 8. Limites

Esta política é uma proposta de processo e não define tabelas, colunas, tipos SQL, Room/SQLite, migrações ou implementação. Deve ser reconciliada com as políticas de divergência, ajustes/reversões, saldo negativo, unidades e arquitetura técnica antes da aprovação.

## 9. Autoaprovação do ajuste pelo conferente — proposta pendente

Para reduzir interrupções no trabalho diário, recomenda-se permitir que a mesma pessoa conte e aprove uma divergência simples **apenas se** o proprietário autorizar expressamente essa modalidade e forem definidos limites/condições. Esta recomendação não está aprovada nem ativa.

Até essa decisão, o sistema futuro não deve inferir autorização a partir do papel de conferente. Quando a autoaprovação não for permitida ou a divergência exceder as condições autorizadas, o conferente pode encaminhar o caso para revisão sem repetir a contagem. Casos suspeitos, recorrentes ou de risco elevado devem seguir para outra pessoa autorizada conforme a política final.

O registo de auditoria deve identificar a contagem e a aprovação, mesmo quando realizadas pela mesma pessoa, e a autorização deve ser verificada novamente no momento da confirmação. Nenhum limite quantitativo ou monetário fica definido nesta proposta. O ajuste continua separado da contagem e aplica-se ao saldo corrente revalidado, considerando movimentos posteriores.


## 10. Aditamento — direção geral aceite (13 de outubro de 2026)

O proprietário aceitou a direção geral recomendada: corte temporal explícito; separação entre estados do ciclo de vida e resultados da comparação; contagem sem alteração automática do saldo; regularização separada, autorizada, justificada e auditável; revalidação dos movimentos posteriores e aplicação do delta ao saldo corrente, nunca substituição do saldo corrente por uma contagem antiga. Se a sequência temporal ou o delta não forem fiáveis, a regularização automática fica bloqueada e segue para revisão.

**Continuam pendentes antes de fechar esta capacidade:** configuração por conta/âmbito; limites e critérios de segunda aprovação; autoridade e condições de reabertura; granularidade por setor/produto/lote; e regras de relógio/fuso horário. A matriz-base, a separação entre contagem e ajuste e o encerramento com pendências mediante permissão específica já estão decididos documentalmente.

**Estado atualizado em 2026-10-31:** direção geral aceite documentalmente; o ciclo operacional completo e os parâmetros ainda pendentes não estão integralmente aprovados. A arquitetura-base aprovada não fecha automaticamente corte temporal, granularidade, permissões ou encerramento com divergências. Não implementado, testado ou homologado.
