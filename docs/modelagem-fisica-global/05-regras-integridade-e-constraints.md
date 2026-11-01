# 05. Regras de integridade e constraints

## 5.1 Princípio geral

A base deve garantir que qualquer operação de negócio seja consistente, auditável e reversível. O sistema deve rejeitar operações que violam regras de domínio e preservar o histórico do que já foi confirmado.

## 5.2 Regras de integridade por domínio

### Quantidades e precisão

- nenhuma quantidade em stock deve ser armazenada em `FLOAT`, `DOUBLE` ou `REAL`
- a partir da V1.0, o valor decimal exacto deve ser representado em `INTEGER` escalado por `1000`, permitindo no máximo 3 casas decimais na unidade-base
- a quantidade original deve ser interpretada sem perda e convertida para inteiro escalado antes de qualquer cálculo
- caso uma conversão não produza um quociente inteiro exacto na escala permitida, a operação falha sem arredondamento ou truncamento
- os cálculos intermediários devem usar `BigInteger`; antes de persistir, validar que cada resultado cabe no intervalo SQLite `INTEGER` assinado de 64 bits (`-9223372036854775808` a `9223372036854775807`)
- o saldo nunca deve ser calculado fora do contexto do histórico de movimentos

### Conversões

- `conversoes_produto` guarda o factor directo e positivo de unidades-base por unidade de apresentação como fracção `fator_numerador / fator_denominador`
- cada conversão deve referenciar uma apresentação do mesmo produto; esta regra é garantida por FK composta `(produto_id, apresentacao_id)` para `(produto_id, id)` em `apresentacoes_produto`
- em `movimento_linhas`, apresentação e conversão são opcionais apenas em conjunto: ambas NULL para operação directa na unidade-base, ou ambas preenchidas; nunca aceitar apenas uma delas
- quando preenchidas, as FKs compostas `(produto_id, apresentacao_id)` e `(produto_id, apresentacao_id, conversao_id)` garantem a propriedade da apresentação e da conversão pelo mesmo produto da linha
- as colunas referenciadas no lado pai devem possuir chaves UNIQUE compostas na mesma ordem das colunas da FK; não basta que os IDs isolados existam
- numerador e denominador devem ser inteiros positivos e a fracção deve estar reduzida (máximo divisor comum igual a 1); a aplicação valida esta condição antes da gravação
- fórmula: `quantidade_base_escala = (quantidade_apresentacao_escala * fator_numerador) / fator_denominador`; a divisão deve ser exacta e o resultado inteiro
- exemplo: 1 caixa = 12 unidades-base corresponde a `12/1`; 1 apresentação = meia unidade-base corresponde a `1/2`
- conversões entre dimensões incompatíveis devem ser rejeitadas sem regra específica validada
- quando `conversao_id` está preenchido, o snapshot deve guardar numerador e denominador positivos e iguais ao factor efectivamente aplicado; quando `conversao_id` é NULL, ambos os campos de snapshot devem ser NULL
- a versão, o factor e os campos do snapshot usados no movimento confirmado são imutáveis

### Movimentos

- `movimentos_estoque` é a fonte principal do livro de stock
- todo cabeçalho é criado em `rascunho`; a confirmação só ocorre depois de existir pelo menos uma linha válida em `movimento_linhas`
- `movimento_linhas` detalha a parcela do movimento, mas não substitui a entidade mãe
- cabeçalhos sem linhas podem permanecer em `rascunho` ou ser cancelados, mas nunca podem ser confirmados nem participar no saldo
- linhas só podem ser inseridas, alteradas ou removidas enquanto o movimento pai estiver em `rascunho`; após sair desse estado, o detalhe é imutável e correcções são registadas por evento compensatório
- `quantidade_escala`, `fator_snapshot_numerador` e `fator_snapshot_denominador` não devem mudar após confirmação
- idempotência deve ser protegida por `external_id` e `referencia_externa`
- `entrada`, `transferencia_entrada`, `ajuste_pos` e `saldo_inicial` exigem destino preenchido e origem NULL
- `saida`, `transferencia_saida`, `perda`, `desperdicio` e `ajuste_neg` exigem origem preenchida e destino NULL
- `inventario` fica reservado para compatibilidade histórica; novas contagens usam `inventario_sessao`/`inventario_contagem`, e só uma divergência aprovada gera movimento `ajuste_pos` ou `ajuste_neg`
- `reversao` exige movimento original confirmado e reversão total por omissão; cada linha compensatória deve manter produto, lote, quantidade, apresentação/conversão e inverter exactamente origem/destino da linha original

### Transferências

- a operação de transferência deve ser atómica entre origem e destino
- `transferencias_estoque` define o agrupamento lógico da operação
- o “trânsito” é um estado da transferência e não um saldo paralelo
- origem e destino devem manter ligação explícita ao mesmo `transferencia_id`
- o cabeçalho de saída deve ser exactamente `movimento_saida_id` e ter tipo `transferencia_saida`; o cabeçalho de entrada deve ser exactamente `movimento_entrada_id` e ter tipo `transferencia_entrada`
- a recepção só pode ser confirmada se a saída correspondente estiver confirmada e as linhas coincidirem por produto, lote (incluindo NULL), quantidade-base e apresentação/conversão; a localização de destino da entrada não pode ser a mesma localização de origem da saída
- a soma das quantidades expedidas e recebidas por produto/lote deve coincidir; não permitir recepção superior nem inferior sem processo explícito de divergência e ajuste

### Inventário

- contagem, divergência e ajuste são eventos distintos
- a contagem não deve reescrever o saldo histórico nem ser lançada como movimento `inventario` com impacto directo no saldo
- o ajuste deve preservar o corte da sessão e revalidar movimentos posteriores
- diferenças positivas aprovadas geram `ajuste_pos` com destino; diferenças negativas aprovadas geram `ajuste_neg` com origem

### Localizações por tipo de movimento

- A regra depende de `movimentos_estoque.tipo_movimento`, embora as localizações estejam em `movimento_linhas`; por isso, não pode ser garantida por `CHECK` simples na tabela filha.
- Para `entrada`, `transferencia_entrada`, `ajuste_pos` e `saldo_inicial`, exigir origem NULL e destino não-NULL.
- Para `saida`, `transferencia_saida`, `perda`, `desperdicio` e `ajuste_neg`, exigir origem não-NULL e destino NULL.
- Para `reversao`, validar por linha a inversão exacta das localizações da linha original vinculada em `revertes_movimento`; não aceitar localização arbitrária.
- Rejeitar localizações inactivas no momento da confirmação e validar que produto, armazém e localização pertencem ao mesmo estabelecimento/escopo operacional.
- `inventario` não é um movimento de stock confirmado em novos registos; a contagem fica nas tabelas de inventário e o ajuste aprovado usa `ajuste_pos`/`ajuste_neg`.

### Lotes e validade

- lote deve ser opcional por produto, mas obrigatório quando a regra assim exigir
- lote vencido deve bloquear saída normal por defeito
- saída de lotes diferentes não deve ser agregada sem clareza explícita de regra de negócio

### Usuários e permissões

- `admin` não concede poderes críticos por omissão
- validação da permissão deve ser feita no ponto de confirmação
- auditoria deve guardar actor, ação e contexto

## 5.3 Constraints recomendadas

### Quantidades

- `CHECK(quantidade_escala >= 0)` para valores de stock em movimento normal, salvo casos explícitos de diferença positiva/negativa
- `CHECK(precisao_decimal BETWEEN 0 AND 3)`
- `CHECK(fator_numerador > 0)`
- `CHECK(fator_denominador > 0)`
- `CHECK(fator_snapshot_numerador IS NULL OR fator_snapshot_numerador > 0)`
- `CHECK(fator_snapshot_denominador IS NULL OR fator_snapshot_denominador > 0)`
- em `movimento_linhas`, exigir o par de snapshot completo: `CHECK((conversao_id IS NULL AND fator_snapshot_numerador IS NULL AND fator_snapshot_denominador IS NULL) OR (conversao_id IS NOT NULL AND fator_snapshot_numerador IS NOT NULL AND fator_snapshot_denominador IS NOT NULL))`

### Estados

- `CHECK(estado IN ('rascunho','confirmado','cancelado','pendente_revisao','revertido'))` em `movimentos_estoque`
- `movimentos_estoque.estado` deve ter `DEFAULT 'rascunho'`; rejeitar INSERT com `estado = 'confirmado'` por trigger `BEFORE INSERT`
- trigger `BEFORE UPDATE OF estado` deve rejeitar a transição para `confirmado` quando não existir qualquer linha em `movimento_linhas` com `movimento_id = OLD.id`; abortar com `RAISE(ABORT, 'movimento_sem_linhas')`
- permitir cabeçalhos sem linhas apenas enquanto `rascunho` ou quando cancelados; nenhum cabeçalho sem linhas pode chegar a `confirmado`
- triggers `BEFORE INSERT`, `BEFORE UPDATE` e `BEFORE DELETE` em `movimento_linhas` devem rejeitar a escrita quando o movimento pai não estiver em `rascunho`, usando `RAISE(ABORT, 'movimento_fechado')`; no UPDATE, verificar tanto o movimento pai antigo como o novo
- a confirmação e a gravação de todas as linhas devem ocorrer na mesma transacção de escrita; a transição final do cabeçalho para `confirmado` é o último passo dessa transacção
- `CHECK(estado IN ('agendada','expedida','em_transito','recebida','cancelada','rejeitada'))` em `transferencias_estoque`
- `CHECK(estado IN ('aberta','em_contagem','fechada','reaberta','cancelada'))` em `inventario_sessao`

### Relacionamentos

- `CHECK((apresentacao_id IS NULL AND conversao_id IS NULL) OR (apresentacao_id IS NOT NULL AND conversao_id IS NOT NULL))` em `movimento_linhas`
- A identidade lógica única de `movimento_linhas` é `(movimento_id, produto_id, lote_id, localizacao_origem_id, localizacao_destino_id, apresentacao_id, conversao_id)`; todos os componentes são comparados também quando NULL.
- Não usar `UNIQUE` simples sobre esta combinação para garantir unicidade NULL-safe: no SQLite, NULLs são considerados distintos em constraints e índices UNIQUE.
- Criar trigger `BEFORE INSERT` e trigger `BEFORE UPDATE OF movimento_id, produto_id, lote_id, localizacao_origem_id, localizacao_destino_id, apresentacao_id, conversao_id`; ambos procuram outra linha com igualdade NULL-safe (`coluna_existente IS NEW.coluna`) em todos os sete componentes e abortam com `RAISE(ABORT, 'movimento_linha_duplicada')` se houver correspondência.
- No trigger de UPDATE, excluir a própria linha usando `id <> NEW.id`; a verificação deve abranger qualquer outra linha, independentemente do seu estado, para não permitir duplicação por alteração posterior.
- `UNIQUE(produto_id, id)` em `apresentacoes_produto`, para suportar a FK composta de propriedade do produto
- `UNIQUE(produto_id, apresentacao_id, id)` em `conversoes_produto`, para suportar a FK composta de propriedade do produto
- FK composta `conversoes_produto(produto_id, apresentacao_id) -> apresentacoes_produto(produto_id, id)`
- FK composta `movimento_linhas(produto_id, apresentacao_id) -> apresentacoes_produto(produto_id, id)`
- FK composta `movimento_linhas(produto_id, apresentacao_id, conversao_id) -> conversoes_produto(produto_id, apresentacao_id, id)`
- as FKs compostas devem usar a mesma ordem de colunas das chaves UNIQUE referenciadas; manter índices nas colunas filhas para suportar verificações e joins
- Triggers `BEFORE INSERT` e `BEFORE UPDATE` em `movimento_linhas` devem consultar o cabeçalho pai e rejeitar combinações de origem/destino incompatíveis com `tipo_movimento`; aplicar a matriz descrita na secção 5.2 e abortar com `RAISE(ABORT, 'localizacoes_incompativeis_com_movimento')`.
- A confirmação de cabeçalho `inventario` deve ser rejeitada para novos movimentos; contagem e divergência permanecem no domínio de inventário.
- A confirmação de `transferencia_entrada` deve validar a relação `transferencias_estoque`: `NEW.id = movimento_entrada_id`, o movimento de saída indicado tem tipo `transferencia_saida`, ambos pertencem ao mesmo `transferencia_id`, e a saída está confirmada.
- Antes de confirmar a entrada de transferência, comparar todas as linhas de saída e entrada por produto, lote NULL-safe, quantidade-base, apresentação/conversão; exigir igualdade de quantidades agregadas e destino diferente da origem. Qualquer diferença deve suspender recepção e seguir para divergência/ajuste autorizado, nunca ser aceite silenciosamente.
- A confirmação de `reversao` deve exigir relação em `revertes_movimento` para movimento original confirmado; comparar cada linha com a linha original por produto, lote NULL-safe, quantidade, apresentação/conversão e localizações invertidas. Reversão parcial permanece rejeitada por omissão. Como o modelo actual só relaciona cabeçalhos em `revertes_movimento`, se não for possível provar correspondência inequívoca das linhas, bloquear a confirmação e abrir decisão de modelagem para uma tabela de correspondência por linha.
- `CHECK(movimento_saida_id <> movimento_entrada_id)` em `transferencias_estoque`
- `CHECK(movimento_original_id <> movimento_reversao_id)` em `revertes_movimento`
- `CHECK((estado = 'confirmado' AND usuario_id IS NOT NULL) OR estado <> 'confirmado')` em movimentos e sessões críticas

## 5.4 Índices críticos

- `(produto_id, data_operacao)` em `movimentos_estoque`
- `(transferencia_id)` em `movimentos_estoque`
- `(lote_id)` em `movimentos_estoque`
- `(estado)` em `transferencias_estoque`
- `(sessao_id, produto_id)` em `inventario_contagem`
- `(entidade, entidade_id, data_evento)` em `auditoria_eventos`
- `(status)` em `offline_eventos`

## 5.5 Regras de unicidade e idempotência

- `external_id` deve ser único em entidades integradas ou offline
- `referencia_externa` deve ser única para a mesma operação de negócio quando aplicada
- operações repetidas devem ser tratadas pela lógica de idempotência e nunca gerar stock duplicado

## 5.6 Regra de preservação histórica

Nenhuma linha de histórico comprovado deve ser alterada em operação normal. A correção passa pela criação de um novo evento associado ao original ou pela compensação explícita.

## 5.7 Risco principal de integridade

O principal risco é ausência de ligação clara entre cabeçalho e detalhe, ou entre movimento e reversão. Isso cria cópias de realidade em tabelas diferentes. A proposta mitiga isso garantindo:

- um livro central em `movimentos_estoque`
- detalhe em `movimento_linhas`
- contexto adicional em `transferencias_estoque`, `revertes_movimento`, `ajustes_estoque`, `movimento_dependencias`
- histórico imutável e ações compensatórias com vínculo explícito
