# Política proposta — ciclo de vida da conferência diária

**Estado:** proposta para consolidação da arquitetura; não implementada, testada ou homologada. Não aprova esquema físico nem código.

## 1. Objetivo

Definir um ciclo simples e rastreável para conferência diária sem obrigar o armazém a parar todas as operações, e sem comparar uma contagem física com um saldo de um momento diferente.

## 2. Ciclo de vida recomendado

Estados operacionais apresentados ao utilizador (com separação entre estado persistido e estado derivado):
1. **Rascunho:** corresponde ao estado persistido `aberta`; sessão criada, ainda sem contagem iniciada/submetida.
2. **Em contagem:** corresponde ao estado persistido `em_contagem`; linhas estão a ser registadas.
3. **Submetida:** estado de apresentação derivado quando o conjunto de contagens foi submetido/congelado para revisão; não é, nesta versão documental, um valor autónomo de `inventario_sessao.estado`.
4. **Em revisão:** estado de apresentação derivado quando existem divergências abertas/em revisão ou validações pendentes; os estados das linhas e divergências são persistidos nas respectivas tabelas.
5. **Encerrada:** corresponde ao estado persistido `fechada`, depois de satisfeitas as condições de fecho.
6. **Cancelada:** corresponde ao estado persistido `cancelada`; exige motivo e responsável, preserva contagens/eventos já registados e não cria ajuste contabilístico.

**Regra V1.0:** uma sessão fechada é imutável e não pode ser reaberta. Uma nova verificação exige nova sessão, mantendo a referência à anterior quando aplicável. O valor legado `reaberta` pode permanecer no CHECK por compatibilidade documental/migratória, mas fica reservado e não pode ser produzido por novos fluxos V1.0.

A conferência pode terminar sem diferenças. Uma diferença não deve ser escondida para permitir o encerramento. Se a política de negócio não permitir encerrar com divergência pendente, a conferência fica em revisão.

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

## 5. Correções, cancelamento e encerramento

- Antes da submissão, permitir editar ou cancelar o rascunho, registando o motivo quando aplicável; cancelar a conferência não cria movimento de estoque.
- Após início/submissão, eventual cancelamento deve seguir permissão e motivo explícitos, preservando o histórico e sem apagar movimentos ou ajustes já confirmados.
- Depois da submissão, preservar a versão submetida; correções devem registar valor anterior, valor novo, motivo, autor e instante.
- Encerrar só quando os campos obrigatórios e a revisão definida estiverem completos. Divergências podem ficar pendentes se a política aprovada permitir; devem permanecer visíveis e rastreáveis.
- Sessão encerrada não pode ser reaberta na V1.0; qualquer nova verificação cria nova sessão. A sessão anterior e o seu histórico permanecem imutáveis.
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

- Aprovação dos perfis e permissões concretos.
- Se a mesma pessoa pode contar e autorizar um ajuste simples.
- Se há limites de quantidade/valor que exigem segunda aprovação.
- Se conferências podem ser encerradas com divergências não resolvidas.
- Prazo/condição para reabertura e retenção do histórico.
- Se a V1.0 exige contagem por produto, setor, lote ou combinação destes.
- Tratamento específico de produtos/unidades e movimentos sem instante confiável.
- Fuso horário, relógio do dispositivo e política de correção temporal em operação offline.

## 8. Limites

Esta política é uma proposta de processo e não define tabelas, colunas, tipos SQL, Room/SQLite, migrações ou implementação. Deve ser reconciliada com as políticas de divergência, ajustes/reversões, saldo negativo, unidades e arquitetura técnica antes da aprovação.

## 9. Autoaprovação do ajuste pelo conferente — proposta pendente

Para reduzir interrupções no trabalho diário, recomenda-se permitir que a mesma pessoa conte e aprove uma divergência simples **apenas se** o proprietário autorizar expressamente essa modalidade e forem definidos limites/condições. Esta recomendação não está aprovada nem ativa.

Até essa decisão, o sistema futuro não deve inferir autorização a partir do papel de conferente. Quando a autoaprovação não for permitida ou a divergência exceder as condições autorizadas, o conferente pode encaminhar o caso para revisão sem repetir a contagem. Casos suspeitos, recorrentes ou de risco elevado devem seguir para outra pessoa autorizada conforme a política final.

O registo de auditoria deve identificar a contagem e a aprovação, mesmo quando realizadas pela mesma pessoa, e a autorização deve ser verificada novamente no momento da confirmação. Nenhum limite quantitativo ou monetário fica definido nesta proposta. O ajuste continua separado da contagem e aplica-se ao saldo corrente revalidado, considerando movimentos posteriores.


## 10. Aditamento — direção geral aceite (13 de outubro de 2026)

O proprietário aceitou a direção geral recomendada: corte temporal explícito; separação entre estados do ciclo de vida e resultados da comparação; contagem sem alteração automática do saldo; regularização separada, autorizada, justificada e auditável; revalidação dos movimentos posteriores e aplicação do delta ao saldo corrente, nunca substituição do saldo corrente por uma contagem antiga. Se a sequência temporal ou o delta não forem fiáveis, a regularização automática fica bloqueada e segue para revisão.

**Continuam pendentes antes de fechar esta capacidade:** matriz concreta de permissões; quem submete, revê e encerra; se é permitido encerrar com divergência não resolvida; granularidade por setor/produto/lote; política de autoaprovação (não autorizada por omissão); e regras de relógio/fuso horário para casos operacionais concretos.

**Estado atualizado:** direção geral aceite documentalmente; ciclo operacional completo ainda não aprovado como parte da arquitetura e não implementado/testado/homologado.


## Reconciliação normativa — 2026-11-01

A direcção geral desta política foi aceite documentalmente e consolidada no fecho A–D: cada conferência tem corte temporal explícito; estado do ciclo de vida é distinto do resultado da contagem; a contagem não altera saldo; qualquer regularização é separada, autorizada, justificada e auditável; movimentos posteriores são revalidados e o delta é aplicado ao saldo corrente, nunca substituindo-o por uma contagem antiga. Se a ordem temporal relevante não for fiável, a regularização automática fica bloqueada e segue para revisão.

**Não confundir direcção aceite com ciclo operacional integralmente fechado.** Permanecem pendentes: perfis e autoridades para abrir/submeter/rever/encerrar; possibilidade de encerrar com divergência não resolvida e estado correspondente; granularidade por produto/setor/lote; retoma de rascunho e prevenção de conferências sobrepostas; regras detalhadas de relógio/fuso horário offline. Autoaprovação pelo próprio conferente não fica activa por omissão. Critérios CONF-* são candidatos até aprovação e execução. Não há implementação nem homologação demonstrada.
