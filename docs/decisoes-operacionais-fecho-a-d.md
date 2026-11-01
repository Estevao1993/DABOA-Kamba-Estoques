# Fecho documental das decisões operacionais A–D — DABOA Kamba Estoques v1.0

**Registo:** 2026-10-26  
**Branch de trabalho:** `docs/fecho-decisoes-operacionais-a-d`  
**Base:** `fc107b9527a85ef9068fd6e3df24d719afc11b39`  
**Âmbito:** fechar, por delegação explícita do proprietário nesta conversa, as quatro decisões operacionais prioritárias: (A) estoque inicial; (B) matriz mínima de permissões; (C) ciclo de vida dos movimentos confirmados; (D) consolidação do modelo de dados conceptual.

**Estado:** decisões documentais registadas; ainda não implementadas, executadas, testadas ou homologadas. Este documento não altera código, esquema físico, migrações nem dados operacionais. Em caso de conflito com formulações antigas marcadas como proposta/pendente, este aditamento é a decisão documental mais recente para os assuntos A–D; os registos históricos permanecem preservados.

## A. Contrato do estoque inicial — DECIDIDO

### A.1. Conceito e âmbito
1. O estoque inicial é uma operação de **abertura controlada**, distinta de uma entrada normal.
2. A abertura é organizada numa **sessão de carga inicial** que pode conter várias linhas de produto e localização; cada linha positiva identifica produto, localização física, unidade-base, quantidade e, quando o produto exigir rastreio, lote. O sector é um agrupamento opcional da sessão/localização e não substitui a localização física.
3. Uma sessão tem os estados conceptuais **Rascunho**, **Confirmada** ou **Cancelada**. Linhas de rascunho podem ser revistas ou removidas antes da confirmação. Cancelar um rascunho não cria movimentos contabilísticos.
4. A confirmação da sessão valida e aplica todas as linhas numa única operação atómica. Ou todas as linhas válidas são confirmadas, ou nenhuma é aplicada. Uma sessão confirmada não pode ser confirmada novamente.
5. A quantidade inicial deve ser estritamente positiva em cada linha contabilística. Linhas com quantidade zero são rejeitadas e devem ser omitidas; não criam movimento. Quantidades negativas não são uma forma válida de abertura.
6. O registo exige responsável, instante, referência identificável da sessão e origem/motivo da carga. A quantidade é expressa na unidade-base do produto.
7. É proibida a duplicação silenciosa de abertura para o mesmo âmbito: produto + setor e, quando aplicável, lote. O sistema deve bloquear duplicação e indicar a abertura existente. A identidade técnica final da restrição será definida na modelagem física.
8. Se a abertura já foi confirmada e faltar stock ou existir erro, não se reabre nem se repete a abertura para corrigir o saldo. Regista-se uma entrada, ajuste autorizado ou evento compensatório apropriado, com motivo e referência à abertura original.
9. Qualquer reposição posterior, mesmo que seja a primeira entrega física após a instalação, é uma **entrada normal**, não uma nova abertura inicial.
10. Uma carga inicial dividida por etapas continua a ser uma única sessão de rascunho até estar completa e confirmada. Não se aplicam etapas parciais confirmadas; se a operação real já começou e é necessário acrescentar stock, usa-se entrada normal rastreável.

### A.2. Regras de integridade
- A confirmação revalida produto activo e pertencente ao estabelecimento, localização activa pertencente ao armazém da sessão (e ao sector da sessão, quando definido), unidade-base, regras de lote/validade aplicáveis, quantidades positivas e duplicações.
- A abertura e os seus movimentos contabilísticos são confirmados na mesma transação local.
- Não se escreve um saldo manualmente no cadastro do produto. O saldo decorre dos eventos válidos confirmados; qualquer projeção/cache futura terá de ser reconciliável com o histórico.
- A abertura não autoriza saldo negativo, nem substitui contagem, conferência ou ajuste.

## B. Matriz mínima de permissões — DECIDIDA COMO PADRÃO SEGURO DA V1.0

### B.1. Princípios vinculativos
- Perfis iniciais: **Operador**, **Supervisor/Responsável** e **Administrador**.
- Aplicar menor privilégio e verificar autorização no momento da confirmação, não apenas esconder controlos na interface.
- O perfil Administrador gere utilizadores e configurações administrativas atribuídas, mas **não ganha automaticamente** permissão para movimentar stock, ajustar, reverter ou restaurar cópias.
- As permissões são capacidades explícitas atribuídas a uma conta/perfil; o nome do perfil, isoladamente, não substitui a validação da permissão.
- A segunda aprovação é proporcional ao risco, não obrigatória para toda a operação. Quando exigida, deve ser feita por pessoa diferente do solicitante.

### B.2. Matriz padrão
| Ação | Operador | Supervisor/Responsável | Administrador |
|---|---|---|---|
| Consultar produtos, setores e saldo | Sim, no âmbito atribuído | Sim | Sim |
| Criar/editar produto em campos não sensíveis | Se explicitamente atribuído | Sim, conforme política de cadastro | Sim, conforme atribuição |
| Alterar código/unidade-base ou desativar produto com histórico | Não por omissão | Fluxo controlado e permissão explícita | Fluxo controlado e permissão explícita |
| Registar entrada/saída real | Sim, no âmbito atribuído | Sim | Apenas se também autorizado |
| Registar transferência normal | Sim, com validação de saldo | Sim | Apenas se também autorizado |
| Criar e confirmar sessão de estoque inicial | Pode preparar rascunho se atribuído; não confirmar por omissão | Pode confirmar com permissão explícita | Apenas se também autorizado |
| Contar e submeter conferência | Sim, no âmbito atribuído | Sim | Apenas se também autorizado |
| Rever/encaminhar divergência | Sim | Sim | Se autorizado |
| Confirmar ajuste de stock | Não por omissão | Sim, com permissão explícita | Só com permissão explícita |
| Autoaprovar ajuste que a própria pessoa contou | Desativado por omissão | Desativado por omissão | Desativado por omissão |
| Segunda aprovação baseada no risco | Não pode aprovar o próprio pedido | Se autorizado e diferente do solicitante | Se autorizado e diferente do solicitante |
| Reverter movimento confirmado sem dependências | Não por omissão | Permissão específica | Permissão específica |
| Resolver reversão com movimentos dependentes | Não | Revisão reforçada e autorização explícita | Revisão reforçada e autorização explícita |
| Encerrar conferência com pendências | Não por omissão | Permissão específica | Permissão específica |
| Reabrir conferência | Não por omissão | Permissão específica e motivo | Permissão específica e motivo |
| Exportar relatórios | Se atribuído | Se atribuído | Se atribuído |
| Gerir utilizadores/perfis | Não | Só se atribuído | Sim, dentro da política administrativa |
| Restaurar backup | Não | Não por omissão | Permissão específica e confirmação reforçada |
| Apagar histórico confirmado | Nunca como operação normal | Nunca como operação normal | Nunca como operação normal |

### B.3. Segunda aprovação e autoaprovação
1. **Autoaprovação limitada não fica ativa na V1.0 por omissão.** Embora a possibilidade condicionada tenha sido aceite anteriormente, os limites e critérios verificáveis não foram definidos; por segurança, a funcionalidade permanece desativada até existir uma política específica aprovada.
2. Exigir segunda pessoa autorizada para: divergência suspeita ou recorrente; ajuste acima de um limite operacional configurado; ajuste que afete conferência encerrada; reversão com movimentos posteriores dependentes; reversão que possa produzir saldo negativo; e qualquer caso marcado para revisão reforçada.
3. Não inventar um limite numérico universal sem dados de operação. Os limites configuráveis, a autoridade para os alterar e os critérios objetivos de suspeita/recorrência ficam explicitamente como parâmetros de política a definir antes de ativar a respetiva automação.
4. Enquanto a aprovação exigida estiver pendente, não alterar o saldo. Guardar pedido, solicitante, motivo, instante e estado para retomar sem repetir o trabalho.
5. A recuperação da conta administrativa exige fluxo separado e auditável; não se presume que restaurar backup seja equivalente a recuperar credenciais.

## C. Ciclo de vida de movimentos, cancelamentos e reversões — DECIDIDO

### C.1. Antes e depois da confirmação
1. **Rascunho:** pode ser editado ou cancelado por utilizador autorizado. Cancelar não cria evento contabilístico.
2. **Confirmação:** revalidar permissão, produto/setor/lote, unidade e quantidade; revalidar saldo quando a operação o exigir; gravar o evento e respetiva auditoria de forma atómica.
3. **Confirmado:** o evento é imutável para a operação normal. Não pode ser apagado, ter quantidade alterada ou desaparecer silenciosamente.
4. **Erro num movimento confirmado:** criar reversão compensatória integral ligada ao original e, se necessário, registar o movimento correto como novo evento. Guardar motivo, autor, instante e referências aos eventos relacionados.
5. Repetir um pedido de reversão não pode duplicar a compensação. Reversão parcial não está permitida por omissão na V1.0.

### C.2. Dependências e casos especiais
- Se não houver movimentos posteriores relevantes e a reversão for autorizada, pode ser feita reversão integral, com validação do efeito no saldo.
- Se houver movimentos posteriores dependentes, impacto em lote ou conferência encerrada, não executar reversão automática simples. Abrir revisão controlada; preservar todos os eventos e cortes históricos.
- Se a reversão puder produzir saldo negativo, bloquear a execução. Na V1.0 nenhum débito pode deixar saldo negativo, incluindo saída, perda, extravio, desperdício, transferência, ajuste negativo ou reversão. Uma ocorrência física superior ao saldo contabilístico é registada como incidente/auditoria sem efeito no livro até investigação e reconciliação.
- Transferência e reversão de transferência são atómicas: origem e destino são tratados juntos; nunca confirmar uma só perna.
- Transferências normais exigem saldo suficiente na origem no momento da confirmação.
- Nenhuma operação pode usar saldo negativo como excepção. A regularização deve respeitar o saldo contabilístico demonstrado, a autorização e a auditoria; não fabricar saldo nem permitir que uma ocorrência excedente crie um débito negativo.
- Ajuste de inventário é evento próprio, autorizado, motivado e auditável; contagem não altera o saldo.
- Antes de executar reversão ou ajuste corretivo, avaliar ajustes, reversões e outros eventos conhecidos potencialmente relacionados com a mesma causa. Coincidência de produto, quantidade ou data, isoladamente, não prova duplicação.
- Se evidência suficiente demonstrar que a mesma causa já foi integralmente regularizada, impedir nova operação que duplique o efeito contabilístico. Perante sobreposição parcial ou relação indeterminada, suspender a execução automática até análise.
- Qualquer correção adicional deve respeitar autorização, imutabilidade, atomicidade e auditoria. Não criar ajuste artificial para contornar bloqueios nem introduzir reversão parcial não permitida pela política.
- Imediatamente antes da execução, revalidar eventos e condições relevantes. Alteração material que afete a análise ou autorização devolve o pedido à análise e exige nova aprovação quando aplicável. Preservar referências entre movimento original, ajustes, reversões e investigação.
- Conferência mantém o corte temporal original. Antes de ajustar, revalidar movimentos posteriores e aplicar o delta ao saldo corrente; nunca substituir o saldo atual por uma contagem antiga.
- Encerrar como **Encerrada com pendências** não significa resolver divergências. A investigação e o ajuste mantêm referências e estados próprios.

### C.3. Auditoria mínima
Para confirmar, cancelar, ajustar, reverter, aprovar ou rejeitar operação protegida, conservar, conforme aplicável: ator, instante UTC, ação, resultado, motivo, entidade/referência, valores relevantes anteriores e posteriores, referência ao original e aprovação associada. Falhas não podem deixar transferência, abertura, ajuste ou reversão parcialmente aplicada.

## D. Consolidação do modelo de dados conceptual — FECHADA COMO MODELO CONCEPTUAL; ESQUEMA FÍSICO CONTINUA SUJEITO A GATE PRÓPRIO

### D.1. Princípios de modelagem
- Room sobre SQLite é a tecnologia-base aprovada.
- O cadastro mestre de produto não guarda um saldo editável.
- A fonte contabilística do saldo são movimentos confirmados e válidos. Uma projeção/cache de saldo, se necessária por desempenho, não é fonte independente e deve poder ser reconciliada com o livro de movimentos.
- Quantidades sempre têm produto, unidade-base e setor; lote é obrigatório quando a política do produto exigir rastreio.
- Cabeçalho e linhas separam metadados comuns das quantidades e âmbitos específicos.
- Confirmar operações compostas (sessão inicial, transferência, ajuste/reversão composta) atomicamente.
- Conferência/contagem, investigação de divergência e ajuste são conceitos separados.
- Registos confirmados e auditoria são append-only no fluxo normal; correções usam eventos compensatórios ligados ao original.

### D.2. Conjunto conceptual de entidades
| Entidade conceptual | Responsabilidade e ligações principais |
|---|---|
| `usuarios` | Identidade local, estado e dados de autenticação; sem credenciais embutidas no APK. |
| `permissoes`, `papeis`, atribuições | Capacidades atribuídas explicitamente a utilizadores; perfis não concedem poderes críticos implícitos. |
| `categorias`, `setores`, `produtos` | Cadastro mestre já parcialmente implementado; produto referencia categoria, unidade-base e tipo de quantidade. |
| `lotes` | Lote, fabricação/validade e identificação do produto; usado quando o rastreio por lote estiver ativado/obrigatório. |
| `movimentacoes` | Livro de eventos confirmados: tipo, instante, ator, motivo, estado válido e referências a correções/originais. |
| `movimentacao_itens` | Linhas com produto, setor, lote quando aplicável, unidade-base e quantidade; permite movimentos compostos. |
| `sessoes_abertura_stock` | Cabeçalho da carga inicial, identificador, estado, responsável, instante e origem/motivo. |
| `sessoes_abertura_itens` | Linhas da carga inicial e ligação aos eventos de abertura gerados na confirmação atómica. |
| `transferencias` (ou tipo composto equivalente) | Liga origem/destino e as duas pernas do mesmo movimento atómico. A escolha de entidade separada versus subtipo é decisão física posterior. |
| `conferencias` | Âmbito, corte temporal, estado do ciclo de vida, responsáveis e versão submetida/encerrada. |
| `conferencia_itens` | Esperado no corte, físico contado, diferença, unidade/setor/lote aplicável e referência à contagem. |
| `divergencias` / investigações | Estado e histórico de cada diferença, motivo conhecido ou desconhecido, responsáveis e decisões de revisão. |
| `ajustes` | Ajuste autorizado ligado à conferência/divergência, saldo/diferença de referência, motivo, autor e evento contabilístico correspondente. |
| `auditoria` | Ator, ação, instante UTC, resultado, motivo e referências, incluindo aprovações e eventos compensatórios. |
| `configuracoes`, metadados de versão e backup | Política/configuração versionada e suporte a integridade/restauro; contrato detalhado antes da implementação correspondente. |

Os nomes são identificadores conceptuais, não nomes finais obrigatórios de tabelas Room. Não se aprova ainda esquema SQL, tipos de coluna, índices, constraints, migrações nem implementação física.

### D.3. Invariantes que o modelo deve suportar
1. Saldo esperado = abertura inicial confirmada + entradas + transferências recebidas − saídas − transferências enviadas − perdas/desperdício/quebra, com eventos de ajuste e compensação explicitamente incluídos uma única vez.
2. Cada evento contabilístico confirmado é aplicado uma vez; sessões confirmadas e reversões são idempotentes contra repetição.
3. A abertura inicial não pode duplicar o mesmo produto/setor/lote; carga posterior é entrada normal.
4. Transferência e reversão são transações atómicas; validação do saldo ocorre no momento da confirmação.
5. Contagem não muda saldo; ajuste autorizado aplica delta ao saldo corrente depois de revalidar movimentos posteriores ao corte.
6. Nenhum evento confirmado desaparece; evento compensatório referencia o original.
7. A autorização é validada na confirmação; segunda aprovação, quando obrigatória, vem de pessoa diferente do solicitante.
8. Precisão funcional: inteiros para itens contáveis; até três casas decimais para mensuráveis; rejeitar precisão excedente sem arredondamento silencioso; aritmética decimal exata. Precisão superior a três casas fica bloqueada até surgir necessidade real documentada e decisão específica.
9. Não misturar unidades; conversões apenas se configuradas e validadas para o produto.
10. Conferências preservam corte e histórico; encerramento com pendências não fecha automaticamente investigações.
11. Integridade referencial e transacional é obrigatória; falha de uma operação composta não pode deixar efeitos parciais.
12. Não incluir base de dados operacional real no repositório.

### D.4. Decisões deliberadamente fora deste fecho
Para não fingir uma precisão que ainda não existe, continuam fora do fecho A–D: âmbito de preços/custos e CSV; lista final de produtos com lote obrigatório, FEFO e antecedência de validade; contrato detalhado de backup/restauro; requisitos de leitor/câmara; política de relógio/fuso horário e reconciliação temporal offline; limites numéricos concretos para segunda aprovação; e esquema físico, índices, tipos, constraints e migrações Room. Estes pontos não impedem o fecho documental conceptual A–D, mas devem ser resolvidos antes de implementar as capacidades que dependem deles.

## Critérios de fecho documental A–D
- **A — Fechado:** contrato de abertura inicial, carga em etapas, duplicação e correções definido.
- **B — Fechado como padrão seguro:** matriz inicial definida; autoaprovação permanece desativada até limites aprovados; permissões são verificadas no ponto de confirmação.
- **C — Fechado:** rascunho/cancelamento, imutabilidade, compensação, transferências atómicas e revisão de dependências definidos.
- **D — Fechado ao nível conceptual:** entidades, relações e invariantes consolidados; o esquema físico continua a exigir modelagem e gate próprios.
- **Implementação/testes/homologação:** não executados nem declarados por este documento.


### B.4. Escopo e precedência das permissões — PO-04

- Cada atribuição de permissão tem escopo explícito de estabelecimento e, quando aplicável, de armazém e/ou sector.
- Uma operação só é autorizada quando o actor activo tem a capacidade necessária e o escopo da atribuição cobre integralmente o recurso-alvo.
- Concessões directas e por perfil podem somar capacidades; uma negação explícita aplicável prevalece sempre sobre qualquer concessão positiva.
- A ausência de atribuição específica nunca alarga o escopo. Não existe acesso global implícito nem poderes críticos automáticos para Administrador.
- A autorização é reavaliada dentro da transacção imediatamente antes da confirmação. Falta de prova do escopo ou conflito não resolvido implica negação.
- Alterações de permissões são auditadas com actor, alvo, escopo, capacidade, valor anterior/novo, motivo e instante.

### B.5. Critérios de segunda aprovação — PO-05

- Autoaprovação permanece desactivada; solicitante e aprovador são sempre pessoas distintas nos pedidos protegidos.
- Segunda aprovação é exigida para divergência suspeita/recorrente, ajuste acima de limite operacional configurado, ajuste que afecte conferência encerrada, reversão com dependências ou risco de saldo negativo, operação marcada para revisão reforçada, alteração de permissões privilegiadas e restauro de backup.
- Não se fixa limite numérico universal. Enquanto o parâmetro ou critério não estiver definido e validado, a automação dependente permanece desactivada e o caso é encaminhado para revisão.
- O pedido congela o payload relevante; qualquer alteração material invalida a aprovação. Pedido pendente não altera stock nem permissões.
- Não existe bypass de emergência ou autoaprovação administrativa na V1.0.


### C.4. Contenção de saldo negativo — baseline V1.0

Qualquer débito que produza saldo inferior a zero é rejeitado integralmente na transacção, incluindo saídas, perdas, extravios, desperdícios, transferências, ajustes negativos e reversões. A ocorrência física que exceda o saldo registado é documentada como incidente/auditoria sem efeito contabilístico até investigação; a regularização posterior nunca ultrapassa o saldo contabilístico demonstrado. Esta regra prevalece sobre formulações anteriores que admitiam excepções para perdas/desperdício.
