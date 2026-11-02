# 03. Dicionário de dados

## 3.1 Convenções do dicionário

- todas as quantidades em stock mantêm-se em `INTEGER` escalado na unidade-base, com factor de escala `1000` em todas as quantidades, incluindo contáveis, mensuráveis e de lote
- `NULL` significa “sem valor” e não “zero”
- `DEFAULT` assume valor de caso normal
- cada tabela deve ter índices em campos de pesquisa e filtros comuns
- todas as FK devem ser validadas por integridade referencial
- a precisão decimal máxima é `3`, sem arredondamento silencioso em qualquer cálculo
- qualquer operação que exceda a precisão permitida ou o intervalo seguro do `INTEGER` falha explicitamente antes de gravar
- todos os cálculos de stock usam escala `1000`, sem `Float` nem `Double`, com resultados inteiros e exactos
- conversões representam unidades-base por unidade de apresentação como fracção positiva reduzida (`fator_numerador / fator_denominador`)
- a aplicação usa `BigInteger` nos cálculos intermediários e só grava em SQLite `INTEGER` após validar o intervalo assinado de 64 bits

## 3.2 Entidade: `estabelecimentos`

- Finalidade: registrar um ou mais estabelecimentos
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `external_id TEXT UNIQUE NOT NULL`
  - `codigo TEXT NOT NULL UNIQUE`
  - `nome TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
  - `created_at TEXT NOT NULL`
  - `created_by TEXT NULL`
  - `updated_at TEXT NULL`
- FK: `created_by -> auth_users.id`
- CHECK: `estado IN ('ativo','inativo','em_analise')`
- Índices: `(codigo)`, `(estado)`

## 3.3 Entidade: `armazens`

- Finalidade: armazéns do estabelecimento
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `estabelecimento_id TEXT NOT NULL`
  - `codigo TEXT NOT NULL`
  - `nome TEXT NOT NULL`
  - `tipo_armazem TEXT NOT NULL DEFAULT 'fisico'`
  - `is_system_managed INTEGER NOT NULL DEFAULT 0`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
  - `created_at TEXT NOT NULL`
- FK: `estabelecimento_id -> estabelecimentos.id`
- UNIQUE: `(estabelecimento_id, codigo)`, `(estabelecimento_id, id)` (chave candidata para validar o estabelecimento proprietário)
- CHECK: `estado IN ('ativo','inativo')`; `tipo_armazem IN ('fisico','transito_sistema')`; `is_system_managed IN (0,1)`; `tipo_armazem='transito_sistema'` exige `is_system_managed=1`
- Índice único parcial: um único armazém `transito_sistema` por estabelecimento; o registo deve ter `is_system_managed=1`
- Índices: `(estabelecimento_id, codigo)`, `(estado)`

## 3.4 Entidade: `sectores`

- Finalidade: divisões internas do armazém
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `armazem_id TEXT NOT NULL`
  - `codigo TEXT NOT NULL`
  - `nome TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
- FK: `armazem_id -> armazens.id`
- UNIQUE: `(armazem_id, codigo)`, `(armazem_id, id)` (chave candidata para referências compostas)
- CHECK: `estado IN ('ativo','inativo')`
- Índices: `(armazem_id, codigo)`

## 3.5 Entidade: `localizacoes`

- Finalidade: posições internas no armazém/setor
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `armazem_id TEXT NOT NULL`
  - `sector_id TEXT NULL`
  - `codigo TEXT NOT NULL`
  - `nome TEXT NOT NULL`
  - `tipo_localizacao TEXT NOT NULL DEFAULT 'geral'`
  - `is_system_managed INTEGER NOT NULL DEFAULT 0`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
- FKs: `armazem_id -> armazens.id`, `(armazem_id, sector_id) -> sectores(armazem_id, id)` quando `sector_id` não é NULL
- UNIQUE: `(armazem_id, sector_id, codigo)`, `(armazem_id, id)`; a primeira também exige triggers NULL-safe porque sector_id é anulável
- CHECK: `tipo_localizacao IN ('geral','prateleira','balcao','zona','outro','transito_transferencia')`; `tipo_localizacao='transito_transferencia'` exige `is_system_managed=1`
- CHECK: `is_system_managed IN (0,1)`; `estado IN ('ativo','inativo')`
- Regra: `transito_transferencia` exige armazém do tipo `transito_sistema`, is_system_managed=1, sector NULL e ligação única a uma transferência; não pode ser usada em movimentos normais nem contagens.
- Índices: `(armazem_id, sector_id, codigo)`

## 3.6 Entidade: `categorias`

- Finalidade: classificação de produtos
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `estabelecimento_id TEXT NOT NULL`
  - `codigo TEXT NOT NULL`
  - `nome TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
- FK: `estabelecimento_id -> estabelecimentos.id`
- UNIQUE: `(estabelecimento_id, codigo)`, `(estabelecimento_id, nome)`, `(estabelecimento_id, id)` (chave candidata para categoria do produto no mesmo estabelecimento)
- CHECK: `estado IN ('ativo','inativo')`
- Índices: `(estabelecimento_id, codigo)`

## 3.7 Entidade: `dimensoes`

- Finalidade: classe dimensional da unidade (massa, volume, contagem, etc.)
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `codigo TEXT NOT NULL UNIQUE`
  - `nome TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
- CHECK: `estado IN ('ativo','inativo')`

## 3.8 Entidade: `unidades_medida`

- Finalidade: unidades de medida suportadas
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `dimensao_id TEXT NOT NULL`
  - `codigo TEXT NOT NULL`
  - `nome TEXT NOT NULL`
  - `simbolo TEXT NOT NULL`
  - `escala INTEGER NOT NULL DEFAULT 1000`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
- FK: `dimensao_id -> dimensoes.id`
- UNIQUE: `(dimensao_id, codigo)`
- CHECK: `escala > 0`
- CHECK: `estado IN ('ativo','inativo')`

## 3.9 Entidade: `produtos`

- Finalidade: catálogo principal de produtos
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `estabelecimento_id TEXT NOT NULL`
  - `categoria_id TEXT NULL`
  - `unidade_base_id TEXT NOT NULL`
  - `codigo_interno TEXT NOT NULL`
  - `codigo_barras TEXT NULL`
  - `nome TEXT NOT NULL`
  - `descricao TEXT NULL`
  - `tipo_quantidade TEXT NOT NULL`
  - `precisao_decimal INTEGER NOT NULL DEFAULT 0`
  - `exige_lote INTEGER NOT NULL DEFAULT 0`
  - `status TEXT NOT NULL DEFAULT 'ativo'`
  - `created_at TEXT NOT NULL`
  - `created_by TEXT NULL`
  - `updated_at TEXT NULL`
- FKs: `estabelecimento_id -> estabelecimentos.id`, `(estabelecimento_id, categoria_id) -> categorias(estabelecimento_id, id)` quando categoria_id não é NULL, `unidade_base_id -> unidades_medida.id`, `created_by -> auth_users.id`
- UNIQUE: `(estabelecimento_id, codigo_interno)`, `(estabelecimento_id, codigo_barras)` where not null, `(estabelecimento_id, id)`
- CHECK: `tipo_quantidade IN ('contavel','mensuravel')`
- CHECK: `precisao_decimal BETWEEN 0 AND 3`
- CHECK: `status IN ('ativo','inativo','corrigido','pendente_revisao')`
- CHECK: `exige_lote IN (0,1)`
- Índices: `(estabelecimento_id, codigo_interno)`, `(estabelecimento_id, codigo_barras)`, `(unidade_base_id)`

## 3.10 Entidade: `apresentacoes_produto`

- Finalidade: embalagens e apresentações específicas do produto
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `produto_id TEXT NOT NULL`
  - `codigo TEXT NOT NULL`
  - `nome TEXT NOT NULL`
  - `tipo_apresentacao TEXT NOT NULL DEFAULT 'outro'`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
  - `created_at TEXT NOT NULL`
  - `created_by TEXT NULL`
- FKs: `produto_id -> produtos.id`, `created_by -> auth_users.id`
- UNIQUE: `(produto_id, codigo)`, `(produto_id, id)` (chave candidata composta para referências que validam a propriedade do produto)
- CHECK: `tipo_apresentacao IN ('embalagem','dose','caixa','unidade','outro')`
- CHECK: `estado IN ('ativo','inativo','historico')`
- Índices: `(produto_id, estado)`

## 3.11 Entidade: `conversoes_produto`

- Finalidade: factor directo e versionado de unidades-base por unidade de apresentação
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `produto_id TEXT NOT NULL`
  - `apresentacao_id TEXT NOT NULL`
  - `versao INTEGER NOT NULL`
  - `fator_numerador INTEGER NOT NULL`
  - `fator_denominador INTEGER NOT NULL`
  - `vigente_desde TEXT NOT NULL`
  - `vigente_ate TEXT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
  - `created_by TEXT NULL`
- Semântica: uma unidade da apresentação equivale a `fator_numerador / fator_denominador` unidades-base; exemplo: 1 caixa = 12 unidades-base usa `12/1`.
- FKs: `produto_id -> produtos.id`, `(produto_id, apresentacao_id) -> apresentacoes_produto(produto_id, id)`, `created_by -> auth_users.id`
- UNIQUE: `(apresentacao_id, versao)`, `(produto_id, apresentacao_id, id)` (chave candidata composta para referências que validam a propriedade do produto)
- Regra: a apresentação referenciada tem de pertencer ao mesmo `produto_id` da conversão; a FK composta torna esta condição obrigatória no SQLite.
- CHECK: `fator_numerador > 0`
- CHECK: `fator_denominador > 0`
- Regra: a fracção deve estar reduzida (máximo divisor comum igual a 1), validada pela aplicação antes da gravação.
- CHECK: `estado IN ('ativo','inativo','historico')`
- Índices: `(apresentacao_id, estado)`, `(produto_id, vigente_desde)`, `(produto_id, apresentacao_id)`

## 3.12 Entidade: `lotes_produto`

- Finalidade: rastreabilidade por lote/validade
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `produto_id TEXT NOT NULL`
  - `codigo_lote TEXT NOT NULL`
  - `data_fabricacao TEXT NULL`
  - `data_validade TEXT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
  - `quantidade_ativa_escala INTEGER NOT NULL DEFAULT 0`
  - `created_at TEXT NOT NULL`
- FK: `produto_id -> produtos.id`
- UNIQUE: `(produto_id, codigo_lote)`, `(produto_id, id)`
- CHECK: `estado IN ('ativo','vencido','bloqueado','fechado')`
- CHECK: `data_fabricacao IS NULL OR data_validade IS NULL OR data_fabricacao <= data_validade` (datas ISO `YYYY-MM-DD`).
- Regra: `quantidade_ativa_escala` é projecção/cache derivada do livro, actualizada na mesma transacção dos movimentos e sempre reconciliável; nunca é fonte de verdade.
- Regra: `estado='vencido'` é estado operacional/projecção; a validação de validade consulta sempre `data_validade` no instante de confirmação, mesmo que o estado ainda esteja `ativo`.
- Índices: `(produto_id, estado)`, `(data_validade)`

## 3.13 Entidade física: `auth_users` (conceito lógico: utilizadores)

- Finalidade: identidade e autenticação local; preserva a tabela já existente no Room v4.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY` (UUID canónico)
  - `display_name TEXT NOT NULL`
  - `login_normalized TEXT NOT NULL`
  - `password_hash BLOB NOT NULL`
  - `password_salt BLOB NOT NULL`
  - `password_scheme TEXT NOT NULL`
  - `password_cost INTEGER NOT NULL`
  - `is_active INTEGER NOT NULL`
  - `is_initial_admin INTEGER NOT NULL`
  - `created_at_utc_millis INTEGER NOT NULL`
  - `updated_at_utc_millis INTEGER NOT NULL`
- UNIQUE: `login_normalized`.
- CHECK: `is_active IN (0,1)`; `is_initial_admin IN (0,1)`; `password_cost > 0`.
- Índices: `(login_normalized)`, `(is_active)`.
- Compatibilidade: a tabela auth_users e os IDs TEXT existentes são preservados na migração. Perfil e permissões são entidades separadas; is_initial_admin não concede permissões críticas implicitamente.

## 3.14 Entidade: `perfis`

- Finalidade: perfis de autorização
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `codigo TEXT NOT NULL UNIQUE`
  - `nome TEXT NOT NULL`
  - `descricao TEXT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
- CHECK: `estado IN ('ativo','inativo')`

## 3.15 Entidade: `permissoes`

- Finalidade: catálog de permissões por operação
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `codigo TEXT NOT NULL UNIQUE`
  - `nome TEXT NOT NULL`
  - `descricao TEXT NULL`
  - `categoria TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
- CHECK: `estado IN ('ativo','inativo')`
- Índices: `(categoria)`

## 3.16 Entidade: `usuario_permissoes`

- Finalidade: associação entre utilizadores, perfis e permissões; perfil_id NULL representa atribuição directa e perfil_id preenchido representa concessão associada ao perfil ao utilizador indicado; perfil_id NULL representa atribuição directa e perfil_id preenchido representa concessão associada ao perfil ao utilizador indicado
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `usuario_id TEXT NOT NULL`
  - `perfil_id TEXT NULL`
  - `permissao_id TEXT NOT NULL`
  - `estabelecimento_id TEXT NOT NULL`
  - `armazem_id TEXT NULL`
  - `sector_id TEXT NULL`
  - `valor INTEGER NOT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `usuario_id -> auth_users.id`, `perfil_id -> perfis.id`, `permissao_id -> permissoes.id`, `estabelecimento_id -> estabelecimentos.id`, `(estabelecimento_id, armazem_id) -> armazens(estabelecimento_id, id)` quando armazem_id não é NULL, `(armazem_id, sector_id) -> sectores(armazem_id, id)` quando sector_id não é NULL
- CHECK: `valor IN (0,1)` (0 = negação explícita; 1 = concessão); `sector_id IS NULL OR armazem_id IS NOT NULL`
- UNIQUE lógico NULL-safe: `(usuario_id, perfil_id, permissao_id, estabelecimento_id, armazem_id, sector_id)`, implementado com triggers porque perfil_id/armazem_id/sector_id podem ser NULL
- Sem escopo global implícito: estabelecimento_id é obrigatório; armazem_id/sector_id restringem progressivamente o alcance
- Índices: `(usuario_id, estabelecimento_id)`, `(permissao_id, estabelecimento_id)`, `(armazem_id, sector_id)`

## 3.17 Entidade: `estoque_inicial_sessao`

- Finalidade: sessão de abertura de stock
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `estabelecimento_id TEXT NOT NULL`
  - `armazem_id TEXT NOT NULL`
  - `sector_id TEXT NULL`
  - `usuario_id TEXT NOT NULL`
  - `movimento_id TEXT NULL` (vínculo único para o cabeçalho saldo_inicial, preenchido na confirmação)
  - `observacao TEXT NULL`
  - `estado TEXT NOT NULL DEFAULT 'rascunho'`
  - `data_operacao TEXT NOT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `estabelecimento_id -> estabelecimentos.id`, `(estabelecimento_id, armazem_id) -> armazens(estabelecimento_id, id)`, `(armazem_id, sector_id) -> sectores(armazem_id, id)` quando sector_id não é NULL, `usuario_id -> auth_users.id`, `movimento_id -> movimentos_estoque.id`
- CHECK: `estado IN ('rascunho','confirmado','cancelado')`; estado `confirmado` exige movimento_id NOT NULL
- UNIQUE: `movimento_id` quando NOT NULL (um cabeçalho saldo_inicial por sessão)
- Índices: `(armazem_id, data_operacao)`, `(usuario_id)`

## 3.18 Entidade: `estoque_inicial_item`

- Finalidade: cada linha de abertura de stock
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `sessao_id TEXT NOT NULL`
  - `produto_id TEXT NOT NULL`
  - `lote_id TEXT NULL`
  - `localizacao_id TEXT NOT NULL`
  - `movimento_linha_id TEXT NULL` (vínculo único para a linha saldo_inicial, preenchido na confirmação)
  - `quantidade_escala INTEGER NOT NULL`
  - `quantidade_original TEXT NOT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `sessao_id -> estoque_inicial_sessao.id`, `produto_id -> produtos.id`, `(produto_id, lote_id) -> lotes_produto(produto_id, id)`, `localizacao_id -> localizacoes.id`, `movimento_linha_id -> movimento_linhas.id`; compatibilidade de estabelecimento/armazém/sector e estado activo validada por trigger
- UNIQUE lógico NULL-safe: `(sessao_id, produto_id, lote_id, localizacao_id)`; triggers com comparação `IS` para lote_id anulável (localizacao_id é NOT NULL)
- CHECK: `quantidade_escala > 0`; sessão confirmada exige movimento_linha_id NOT NULL
- UNIQUE: `movimento_linha_id` quando NOT NULL (uma linha de livro por item de abertura)
- Índices: `(sessao_id)`, `(produto_id)`

## 3.19 Entidade: `movimentos_estoque`

- Finalidade: livro de movimentos de stock, contendo apenas o cabeçalho do evento
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `external_id TEXT UNIQUE NOT NULL`
  - `transferencia_id TEXT NULL`
  - `tipo_movimento TEXT NOT NULL`
  - `operacao TEXT NULL`
  - `motivo TEXT NULL`
  - `referencia_externa TEXT NULL`
  - `usuario_id TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'rascunho'`
  - `data_operacao TEXT NOT NULL`
  - `created_at TEXT NOT NULL`
  - `sequencia_livro INTEGER NULL` (NULL enquanto rascunho; atribuído na confirmação)
  - `observacao TEXT NULL`
- FKs: `transferencia_id -> transferencias_estoque.id`, `usuario_id -> auth_users.id`
- UNIQUE: `external_id`
- CHECK: `tipo_movimento IN ('entrada','saida','transferencia_saida','transferencia_entrada','perda','desperdicio','ajuste_pos','ajuste_neg','inventario','reversao','saldo_inicial')` (`inventario` fica reservado para compatibilidade histórica e não deve ser usado em novos movimentos confirmados com impacto no saldo; a contagem pertence a `inventario_sessao`/`inventario_contagem`, e a diferença aprovada gera `ajuste_pos` ou `ajuste_neg`).
- CHECK: `estado IN ('rascunho','confirmado','cancelado','pendente_revisao','revertido')`
- Regra de ciclo de vida: o cabeçalho nasce em `rascunho`; não pode ser inserido directamente em `confirmado`.
- Regra de confirmação: a transição para `confirmado` só é permitida quando existe pelo menos uma linha em `movimento_linhas` associada ao cabeçalho.
- Regra de edição: linhas só podem ser inseridas, alteradas ou removidas enquanto o movimento associado estiver em `rascunho`; depois de sair desse estado, o detalhe fica imutável e qualquer correcção exige novo evento compensatório.
- Um movimento sem linhas pode permanecer em `rascunho` ou ser cancelado; nunca pode ser confirmado nem afectar o saldo.
- Matriz obrigatória de localização por tipo: `entrada`, `transferencia_entrada`, `ajuste_pos` e `saldo_inicial` exigem `localizacao_origem_id IS NULL` e `localizacao_destino_id IS NOT NULL`; `saida`, `transferencia_saida`, `perda`, `desperdicio` e `ajuste_neg` exigem `localizacao_origem_id IS NOT NULL` e `localizacao_destino_id IS NULL`.
- `inventario` não pode ser usado para novos movimentos confirmados que alterem stock; contagens são registadas em `inventario_contagem` e diferenças aprovadas geram movimentos `ajuste_pos`/`ajuste_neg`.
- `reversao` exige vínculo 1:1 a um movimento original confirmado e correspondência completa em `reversao_linhas`; V1.0 só permite reversão integral, com produto, lote, quantidade, apresentação/conversão e snapshots preservados e origem/destino invertidos.
- Para `transferencia_saida`, a origem é obrigatória e o destino é NULL; para `transferencia_entrada`, a origem é NULL e o destino é obrigatório. A recepção deve corresponder à expedição do mesmo `transferencia_id`, com produto, lote e quantidade-base correspondentes e localizações distintas.
- UNIQUE parcial: `sequencia_livro` quando NOT NULL; cada movimento confirmado recebe uma sequência local única.
- Regra: `sequencia_livro` é atribuída na mesma transacção que confirma o movimento, é imutável e ordena apenas o livro desta base SQLite local. Não comparar sequências de instalações diferentes; sincronização multi-dispositivo futura exige ordenação/aceitação no servidor.
- Índices: `(usuario_id, data_operacao)`, `(transferencia_id)`, `(estado)`, `(sequencia_livro)`

Observação: os dados de produto, lote, localização e quantidade de stock ficam em `movimento_linhas`; o cabeçalho não repete os dados operacionais do detalhe. Em todas as linhas de stock a quantidade e as conversões são tratadas em escala `INTEGER × 1000`, nunca em `FLOAT`.

## 3.20 Entidade: `movimento_linhas`

- Finalidade: detalhar um movimento por linha de produto/localização/lote
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `movimento_id TEXT NOT NULL`
  - `produto_id TEXT NOT NULL`
  - `lote_id TEXT NULL`
  - `localizacao_origem_id TEXT NULL`
  - `localizacao_destino_id TEXT NULL`
  - `quantidade_escala INTEGER NOT NULL`
  - `quantidade_original TEXT NOT NULL`
  - `apresentacao_id TEXT NULL`
  - `conversao_id TEXT NULL`
  - `fator_snapshot_numerador INTEGER NULL`
  - `fator_snapshot_denominador INTEGER NULL`
  - `observacao TEXT NULL`
- FKs: `movimento_id -> movimentos_estoque.id`, `produto_id -> produtos.id`, `(produto_id, lote_id) -> lotes_produto(produto_id, id)`, `localizacao_origem_id -> localizacoes.id`, `localizacao_destino_id -> localizacoes.id`, `(produto_id, apresentacao_id) -> apresentacoes_produto(produto_id, id)`, `(produto_id, apresentacao_id, conversao_id) -> conversoes_produto(produto_id, apresentacao_id, id)`
- CHECK: apresentação e conversão devem estar ambas NULL ou ambas preenchidas: `CHECK((apresentacao_id IS NULL AND conversao_id IS NULL) OR (apresentacao_id IS NOT NULL AND conversao_id IS NOT NULL))`
- Regra: quando preenchidas, as FKs compostas garantem que apresentação e conversão pertencem ao mesmo produto indicado na linha.
- Identidade lógica da linha: `(movimento_id, produto_id, lote_id, localizacao_origem_id, localizacao_destino_id, apresentacao_id, conversao_id)`; cada componente participa na comparação, incluindo valores NULL.
- Unicidade desta identidade garantida por triggers SQLite `BEFORE INSERT` e `BEFORE UPDATE` com comparação NULL-safe (`IS`) de cada coluna; em UPDATE, excluir a própria linha (`id <> NEW.id`). Não confiar num índice `UNIQUE` simples sobre colunas anuláveis, porque SQLite considera NULL distinto de NULL em constraints UNIQUE.
- CHECK: `quantidade_escala > 0`
- Regra de domínio: a combinação de `localizacao_origem_id` e `localizacao_destino_id` é validada contra `movimentos_estoque.tipo_movimento` por triggers SQLite, porque o tipo reside no cabeçalho.
- Índices: `(movimento_id)`, `(produto_id, localizacao_origem_id)`, `(produto_id, localizacao_destino_id)`, `(lote_id)`, `(produto_id, apresentacao_id)`, `(produto_id, apresentacao_id, conversao_id)`

## 3.21 Entidade: `transferencias_estoque`

- Finalidade: agregador lógico de uma transferência
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `external_id TEXT UNIQUE NOT NULL`
  - `produto_id TEXT NOT NULL`
  - `estabelecimento_id TEXT NOT NULL`
  - `armazem_origem_id TEXT NOT NULL`
  - `armazem_destino_id TEXT NOT NULL`
  - `armazem_transito_id TEXT NOT NULL`
  - `localizacao_transito_id TEXT NULL` (preenchida antes da expedição)
  - `movimento_saida_id TEXT NULL` (preenchido após criação do cabeçalho de saída)
  - `movimento_entrada_id TEXT NULL` (preenchido após criação do cabeçalho de entrada)
  - `movimento_devolucao_id TEXT NULL` (reversão integral da perna de saída, usada quando a transferência expedida é rejeitada e devolvida à origem)
  - `usuario_solicitante_id TEXT NOT NULL`
  - `usuario_confirmou_id TEXT NULL`
  - `estado TEXT NOT NULL DEFAULT 'agendada'`
  - `quantidade_planeada_escala INTEGER NOT NULL`
  - `observacao TEXT NULL`
  - `data_operacao TEXT NOT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `produto_id -> produtos.id`, `estabelecimento_id -> estabelecimentos.id`, `(estabelecimento_id, armazem_origem_id) -> armazens(estabelecimento_id, id)`, `(estabelecimento_id, armazem_destino_id) -> armazens(estabelecimento_id, id)`, `(estabelecimento_id, armazem_transito_id) -> armazens(estabelecimento_id, id)`, `(armazem_transito_id, localizacao_transito_id) -> localizacoes(armazem_id, id)`, `movimento_saida_id -> movimentos_estoque.id`, `movimento_entrada_id -> movimentos_estoque.id`, `movimento_devolucao_id -> movimentos_estoque.id`, `usuario_solicitante_id -> auth_users.id`, `usuario_confirmou_id -> auth_users.id`
- UNIQUE: `external_id`
- CHECK: `estado IN ('agendada','expedida','em_transito','em_divergencia','devolucao_pendente','recebida','cancelada','rejeitada','revertida')`
- CHECK: `movimento_saida_id IS NULL OR movimento_entrada_id IS NULL OR movimento_saida_id <> movimento_entrada_id`; `movimento_devolucao_id IS NULL OR movimento_devolucao_id <> movimento_saida_id`; `armazem_origem_id <> armazem_destino_id`; `armazem_transito_id NOT IN (armazem_origem_id, armazem_destino_id)`; `quantidade_planeada_escala > 0`
- CHECK de estado: `agendada` e `cancelada` exigem localizacao_transito_id/movimento_saida_id/movimento_entrada_id/movimento_devolucao_id NULL; `expedida`/`em_transito` exigem localização e saída confirmada, sem entrada/devolução; `em_divergencia` exige localização/saída confirmada e divergência aberta, sem entrada/devolução; `devolucao_pendente` exige localização/saída confirmada e aguarda devolução, sem entrada/devolução; `recebida` exige localização/saída/entrada confirmadas, sem devolução; `rejeitada` exige localização/saída/devolução confirmada e entrada NULL; `revertida` exige saída/entrada confirmadas e reversões totais das duas pernas.
- UNIQUE: `localizacao_transito_id` (uma localização de custódia por transferência, quando NOT NULL); `movimento_saida_id`, `movimento_entrada_id` e `movimento_devolucao_id` também únicos quando NOT NULL.
- Regra de rejeição/devolução: após expedição, rejeição não cancela nem apaga o débito. A transferência passa a `devolucao_pendente`; a confirmação da devolução cria `movimento_devolucao_id` do tipo `reversao`, que compensa integralmente `movimento_saida_id` (trânsito → origem), ligado por `revertes_movimento`, com o mesmo `transferencia_id`. Só então passa a `rejeitada`.
- Regra de reversão pós-recepção: `revertida` só é permitido quando existem duas relações totais aprovadas, uma para cada perna original, com cabeçalhos compensatórios confirmados e mapas completos; ambos os cabeçalhos compensatórios usam o mesmo `transferencia_id`.
- Regra de saldo: a reversão da perna de saída só entra no saldo quando a devolução integral está confirmada e o agregado passa a `rejeitada`; as duas reversões pós-recepção só entram quando o agregado passa a `revertida`. Enquanto a operação compensatória não estiver completa, nenhuma das suas pernas altera o saldo.
- Índices: `(estado)`, `(produto_id, data_operacao)`, `(usuario_solicitante_id)`

## 3.22 Entidade: `transferencia_etapas`

- Finalidade: histórico de etapas da transferência
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `transferencia_id TEXT NOT NULL`
  - `tipo_etapa TEXT NOT NULL`
  - `divergencia_id TEXT NULL`
  - `armazem_id TEXT NULL`
  - `sector_id TEXT NULL`
  - `localizacao_id TEXT NULL`
  - `usuario_id TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'registrado'`
  - `observacao TEXT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `transferencia_id -> transferencias_estoque.id`, `divergencia_id -> transferencia_divergencias.id`, `armazem_id -> armazens.id`, `(armazem_id, sector_id) -> sectores(armazem_id, id)` quando sector_id não é NULL, `(armazem_id, localizacao_id) -> localizacoes(armazem_id, id)`, `usuario_id -> auth_users.id`
- CHECK: `tipo_etapa IN ('solicitacao','expedicao','transito','recepcao','divergencia','recontagem','resolucao_divergencia','pedido_devolucao','devolucao','rejeicao')`; `divergencia_id` só é permitido nas etapas divergencia/recontagem/resolucao_divergencia/pedido_devolucao/devolucao/rejeicao.
- CHECK: `estado IN ('registrado','concluido','cancelado')`
- Imutabilidade: etapas são append-only; UPDATE/DELETE são rejeitados por trigger. Cada transição acrescenta nova etapa com actor, instante, escopo e motivo/observação.
- Índices: `(transferencia_id, tipo_etapa)`, `(divergencia_id)`, `(usuario_id)`

## 3.23 Entidade: `movimento_dependencias`

- Finalidade: anexar relacionamentos entre movimentos e eventos dependentes
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `movimento_origem_id TEXT NOT NULL`
  - `movimento_dependente_id TEXT NOT NULL`
  - `tipo_relacao TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'ativa'`
  - `created_at TEXT NOT NULL`
- FKs: `movimento_origem_id -> movimentos_estoque.id`, `movimento_dependente_id -> movimentos_estoque.id`
- UNIQUE: `(movimento_origem_id, movimento_dependente_id, tipo_relacao)`
- CHECK: `tipo_relacao IN ('reversao','ajuste','inventario','transferencia','consumo','saldo')`
- CHECK: `estado IN ('ativa','resolvida','bloqueada')`
- Regra `saldo`: ao confirmar movimento normal, criar uma aresta para cada movimento anteriormente confirmado que partilhe pelo menos um balde `(produto_id, lote_id NULL-safe, localizacao_id)`; uma aresta por par de cabeçalhos é suficiente. A aresta bloqueia a reversão do movimento anterior enquanto estiver activa.
- Índices: `(movimento_origem_id)`, `(movimento_dependente_id)`

## 3.24 Entidade: `inventario_sessao`

- Finalidade: sessão de conferência/inventário
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `estabelecimento_id TEXT NOT NULL`
  - `armazem_id TEXT NOT NULL`
  - `usuario_id TEXT NOT NULL`
  - `corte_inicial TEXT NOT NULL`
  - `corte_final TEXT NULL`
  - `corte_inicial_sequencia INTEGER NOT NULL`
  - `corte_final_sequencia INTEGER NULL`
  - `estado TEXT NOT NULL DEFAULT 'aberta'`
  - `observacao TEXT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `estabelecimento_id -> estabelecimentos.id`, `(estabelecimento_id, armazem_id) -> armazens(estabelecimento_id, id)`, `usuario_id -> auth_users.id`
- CHECK: `estado IN ('aberta','em_contagem','fechada','reaberta','cancelada')`; `reaberta` fica reservado para compatibilidade e não pode ser produzido em novos fluxos V1.0.
- Semântica: `aberta` representa rascunho; `em_contagem` representa recolha activa; `fechada` representa sessão encerrada e imutável; `cancelada` é terminal. Os rótulos operacionais `submetida` e `em_revisao` são derivados do estado das contagens/divergências e não valores persistidos nesta coluna.
- Regra: sessão `fechada` não pode voltar a `aberta`, `em_contagem` ou `reaberta`; nova conferência exige nova sessão.
- Regra: `corte_inicial_sequencia` captura o maior `sequencia_livro` confirmado no início da sessão; `corte_final_sequencia` captura o watermark no fecho. Ambos são imutáveis depois de registados, salvo o preenchimento único do corte final.
- Índices: `(armazem_id, corte_inicial)`, `(estado)`

## 3.25 Entidade: `inventario_contagem`

- Finalidade: contagem física por linha
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `sessao_id TEXT NOT NULL`
  - `produto_id TEXT NOT NULL`
  - `lote_id TEXT NULL`
  - `localizacao_id TEXT NOT NULL`
  - `quantidade_esperada_escala INTEGER NOT NULL`
  - `quantidade_contada_escala INTEGER NOT NULL`
  - `diferenca_escala INTEGER NOT NULL`
  - `sequencia_contagem INTEGER NOT NULL`
  - `contado_em TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'pendente'`
  - `usuario_id TEXT NOT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `sessao_id -> inventario_sessao.id`, `produto_id -> produtos.id`, `(produto_id, lote_id) -> lotes_produto(produto_id, id)`, `localizacao_id -> localizacoes.id`, `usuario_id -> auth_users.id`; compatibilidade com estabelecimento/armazém da sessão validada por trigger
- UNIQUE: `(sessao_id, produto_id, lote_id, localizacao_id)`; complementar com triggers NULL-safe porque lote_id é anulável
- CHECK: `estado IN ('pendente','valida','rejeitada')`
- CHECK: `quantidade_contada_escala >= 0`
- Regra: `diferenca_escala = quantidade_contada_escala - quantidade_esperada_escala`; `sequencia_contagem` é capturada no mesmo acto transaccional em que se calcula/fixa o esperado e deve ficar entre os cortes da sessão. Ao validar, todos os valores e a sequência ficam imutáveis.
- Índices: `(sessao_id, produto_id)`, `(produto_id, localizacao_id)`, `(sequencia_contagem)`

## 3.26 Entidade: `inventario_divergencia`

- Finalidade: detalhar divergência e revisão
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `sessao_id TEXT NOT NULL`
  - `contagem_id TEXT NOT NULL`
  - `quantidade_diferenca_escala INTEGER NOT NULL`
  - `motivo TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'aberta'`
  - `responsavel_id TEXT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `sessao_id -> inventario_sessao.id`, `contagem_id -> inventario_contagem.id`, `responsavel_id -> auth_users.id`
- UNIQUE: `(contagem_id)`; no máximo uma divergência por contagem.
- CHECK: `quantidade_diferenca_escala <> 0`
- CHECK: `estado IN ('aberta','em_revisao','resolvida','rejeitada')`
- Regra: `sessao_id` tem de ser a sessão da contagem e `quantidade_diferenca_escala` tem de ser exactamente `inventario_contagem.diferenca_escala`. Diferença zero não cria divergência.
- Índices: `(sessao_id)`, `(contagem_id)`, `(responsavel_id)`

## 3.27 Entidade: `ajustes_estoque`

- Finalidade: registrar ajuste autorizado associado a um movimento de stock
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `movimento_id TEXT NOT NULL`
  - `movimento_linha_id TEXT NOT NULL`
  - `divergencia_id TEXT NULL`
  - `tipo_ajuste TEXT NOT NULL`
  - `motivo TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'pendente'`
  - `usuario_id TEXT NOT NULL`
  - `aprovado_por TEXT NULL`
  - `aprovado_em TEXT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `movimento_id -> movimentos_estoque.id`, `(movimento_id, movimento_linha_id) -> movimento_linhas(movimento_id, id)`, `divergencia_id -> inventario_divergencia.id`, `usuario_id -> auth_users.id`, `aprovado_por -> auth_users.id`
- CHECK: `tipo_ajuste IN ('correcao','ajuste_inventario','reclassificacao')`
- CHECK: `estado IN ('pendente','aprovado','rejeitado','cancelado')`
- UNIQUE: `(movimento_id)`, `(movimento_linha_id)` e UNIQUE parcial `(divergencia_id)` quando NOT NULL; um movimento, uma linha e uma divergência não podem ser aplicados por dois registos de ajuste.
- Regra: `usuario_id` identifica quem criou/solicitou o ajuste; ajuste de inventário referencia divergência não-zero; `tipo_ajuste='ajuste_inventario'`; `movimento_id` aponta para movimento `ajuste_pos` se delta > 0 ou `ajuste_neg` se delta < 0, com exactamente uma linha operacional (`movimento_linha_id`) correspondente ao mesmo produto/lote/localização da contagem e quantidade absoluta igual a `ABS(diferenca_escala)`. `aprovado_por` e `aprovado_em` são preenchidos apenas na aprovação; a aprovação é obrigatória nos casos críticos definidos em PO-05 e exige aprovador distinto do solicitante; o pedido aprovado é vinculado ao payload imutável.
- Índices: `(movimento_id)`, `(usuario_id)`, `(divergencia_id)`

## 3.28 Entidade: `revertes_movimento`

- Finalidade: registrar a reversão de um movimento original
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `movimento_original_id TEXT NOT NULL`
  - `movimento_reversao_id TEXT NOT NULL`
  - `tipo_reversao TEXT NOT NULL`
  - `motivo TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'pendente'`
  - `usuario_id TEXT NOT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `movimento_original_id -> movimentos_estoque.id`, `movimento_reversao_id -> movimentos_estoque.id`, `usuario_id -> auth_users.id`
- UNIQUE: `(movimento_original_id, movimento_reversao_id)`, `(movimento_original_id)`, `(movimento_reversao_id)`, `(id, movimento_original_id, movimento_reversao_id)`
- CHECK: `tipo_reversao = 'total'` (V1.0; parcial e compensatória avulsa não são permitidas por esta entidade)
- CHECK: `estado IN ('pendente','aprovada','rejeitada','cancelada')`
- Regra: original e reversão são cabeçalhos distintos; o original permanece `confirmado` no livro, e a relação aprovada indica que foi integralmente compensado. O estado `revertido` do cabeçalho não deve ser usado para retirar o original do cálculo do saldo.
- Índices: `(movimento_original_id)`, `(movimento_reversao_id)`

## 3.29 Entidade: `auditoria_eventos`

- Finalidade: trilha append-only de acções de segurança, negócio e administração.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `event_uuid TEXT NOT NULL UNIQUE`
  - `actor_type TEXT NOT NULL`
  - `usuario_id TEXT NULL`
  - `origem_tecnica TEXT NULL`
  - `tipo_evento TEXT NOT NULL`
  - `acao TEXT NOT NULL`
  - `resultado TEXT NOT NULL`
  - `entidade TEXT NOT NULL`
  - `entidade_id TEXT NULL`
  - `estabelecimento_id TEXT NULL`
  - `armazem_id TEXT NULL`
  - `sector_id TEXT NULL`
  - `motivo TEXT NULL`
  - `correlation_id TEXT NOT NULL`
  - `operacao_id TEXT NULL`
  - `aprovacao_id TEXT NULL`
  - `before_json TEXT NULL`
  - `after_json TEXT NULL`
  - `payload_sha256 TEXT NULL`
  - `data_evento TEXT NOT NULL` (instante UTC ISO-8601)
- FKs: `usuario_id -> auth_users.id`, `estabelecimento_id -> estabelecimentos.id`, `(estabelecimento_id, armazem_id) -> armazens(estabelecimento_id, id)` quando armazem_id não é NULL, `(armazem_id, sector_id) -> sectores(armazem_id, id)` quando sector_id não é NULL, `aprovacao_id -> aprovacoes_operacao.id`.
- CHECK: `actor_type IN ('usuario','sistema')`; actor usuario exige usuario_id NOT NULL e origem_tecnica NULL; actor sistema exige usuario_id NULL e origem_tecnica NOT NULL; `resultado IN ('sucesso','falha','rejeitado')`; sector_id exige armazem_id.
- Motivo obrigatório por trigger para ajuste, reversão, cancelamento protegido, alteração de permissões, aprovação/rejeição, restauro e resolução de divergência.
- Imutabilidade: bloquear UPDATE e DELETE por triggers; correcções criam novo evento relacionado por correlation_id/operacao_id.
- Regra de actor: acções autenticadas exigem utilizador válido e activo no instante do evento; eventos de sistema exigem origem_tecnica explícita.
- Snapshots before_json/after_json contêm apenas campos necessários à prova da operação. O payload hash permite verificar a identidade do conteúdo auditado; não declarar inviolabilidade contra acesso externo directo ao ficheiro SQLite.
- Índices: `(data_evento)`, `(usuario_id, data_evento)`, `(entidade, entidade_id)`, `(estabelecimento_id, armazem_id, sector_id)`, `(tipo_evento, resultado)`, `(correlation_id)`, `(operacao_id)`.
- Atomicidade: a auditoria da operação transaccional é gravada na mesma transacção do efeito; falha ao gravar auditoria provoca rollback. Backup/restauro usa journal de fases e eventos antes/depois da troca controlada.

## 3.30 Entidade: `backup_metadados`

- Finalidade: manifesto e metadados de cópia de segurança/restauro; não representa o conteúdo da cópia nem prova isoladamente que é recuperável.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `external_id TEXT UNIQUE NOT NULL`
  - `tipo_backup TEXT NOT NULL`
  - `destino_tipo TEXT NOT NULL`
  - `destino_uri TEXT NOT NULL`
  - `formato_versao INTEGER NOT NULL`
  - `schema_versao INTEGER NOT NULL`
  - `app_versao TEXT NOT NULL`
  - `instalacao_id TEXT NOT NULL`
  - `tamanho_bytes INTEGER NOT NULL`
  - `corte_sequencia_livro INTEGER NULL`
  - `sha256_algoritmo TEXT NOT NULL DEFAULT 'SHA-256'`
  - `sha256 TEXT NOT NULL`
  - `cifra_algoritmo TEXT NOT NULL`
  - `kdf_algoritmo TEXT NULL`
  - `kdf_iteracoes INTEGER NULL`
  - `kdf_salt BLOB NULL`
  - `gcm_nonce BLOB NOT NULL` — nonce exclusivo da cifragem do conteúdo
  - `dek_nonce BLOB NOT NULL` — nonce exclusivo do envelope da DEK
  - `dek_wrapped BLOB NOT NULL` — DEK cifrada/protegida, nunca em claro
  - `protecao_chave TEXT NOT NULL` — `passphrase_kdf` para SAF; `android_keystore` para cópia local/pré-restauro
  - `keystore_alias TEXT NULL` — referência local não secreta à chave Android Keystore
  - `estado TEXT NOT NULL DEFAULT 'criado'`
  - `criado_por TEXT NULL`
  - `criado_em TEXT NOT NULL`
  - `verificado_em TEXT NULL`
  - `restaurado_em TEXT NULL`
  - `backup_pre_restauro_id TEXT NULL`
  - `resultado_json TEXT NULL`
- FKs: `criado_por -> auth_users.id`, `backup_pre_restauro_id -> backup_metadados.id`.
- CHECK: `tipo_backup IN ('manual_exportado','copia_local','pre_restauro')`; `destino_tipo IN ('saf','local')`; `formato_versao > 0`; `schema_versao > 0`; `tamanho_bytes > 0`; `sha256_algoritmo = 'SHA-256'`; `length(sha256) = 64`; `cifra_algoritmo = 'AES-256-GCM'`; `protecao_chave IN ('passphrase_kdf','android_keystore')`; `estado IN ('criado','validado','falhou','restaurado')`.
- CHECK condicional: `passphrase_kdf` exige `tipo_backup='manual_exportado'`, `kdf_algoritmo='PBKDF2-HMAC-SHA256'`, `kdf_iteracoes>0`, `kdf_salt` não vazio, `dek_wrapped` e `dek_nonce` não vazios e `keystore_alias IS NULL`; `android_keystore` exige `tipo_backup IN ('copia_local','pre_restauro')`, campos KDF nulos, `keystore_alias` não vazio e `dek_wrapped`/`dek_nonce` não vazios.
- CHECK de estado: validado exige `verificado_em NOT NULL`; restaurado exige `restaurado_em NOT NULL`; `pre_restauro` não pode apontar para si próprio.
- Índices: `(criado_por)`, `(estado)`, `(tipo_backup, criado_em)`, `(instalacao_id, schema_versao)`.
- Integridade: SHA-256 calculado sobre os bytes exactos do ficheiro final, depois de concluída a escrita; nunca sobre caminho, nome ou conteúdo ainda em escrita. Snapshot deve incluir transacções confirmadas em WAL.
- Criptografia: conteúdo cifrado por AES-256-GCM. DEK aleatória de 32 bytes por backup; para SAF, DEK protegida por KEK de 32 bytes derivada por PBKDF2-HMAC-SHA256; para cópia local/pré-restauro, DEK protegida por chave AES não exportável Android Keystore. Perfil candidato: salt 16 bytes, nonce GCM 12 bytes e tag 16 bytes. Nonce de wrapping (`dek_nonce`) e nonce do conteúdo (`gcm_nonce`) são distintos; nenhum nonce pode repetir com a mesma chave.
- Cabeçalho binário versionado e canónico, campos em ordem fixa, comprimentos explícitos e inteiros big-endian. AAD de wrapping e AAD do payload usam rótulos de domínio distintos; o segundo autentica o cabeçalho completo incluindo a DEK envolvida. SHA-256 dos bytes finais detecta corrupção, mas não substitui autenticação GCM. Não guardar palavra-passe, KEK ou DEK em claro.
- `kdf_iteracoes` é obrigatória e >0; 600 000 é apenas baseline de benchmark, não valor final congelado. Codificação Unicode/normalização da palavra-passe, limites, streaming e parâmetros finais seguem `14-validacao-tecnica-criptografia-backup.md`. Perda da palavra-passe exportada torna a cópia irrecuperável; perda da chave Keystore pode tornar a cópia local inacessível.
- Destino: V1.0 oferece exportação manual SAF e cópia local; destino_tipo/URI identificam a localização efectiva. A cópia local não protege contra perda/avaria do dispositivo.
- Restauro: importar para staging, validar envelope/versão/tamanho/hash, autenticidade GCM/AAD, `integrity_check` e `foreign_key_check`, criar cópia pré-restauro da base activa, executar troca controlada e guardar resultado/journal. Não substituir directamente a base activa.
- Retenção: não apagar automaticamente a última cópia válida; remoção de cópias antigas exige acção explícita do utilizador depois de existir outra cópia validada.
## 3.31 Entidade: `offline_eventos`

- Finalidade: fila persistente de eventos locais para sincronização/reprocessamento idempotente.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `external_id TEXT UNIQUE NOT NULL` (UUIDv4 aleatório, gerado uma vez e preservado em todas as tentativas)
  - `dispositivo_id TEXT NOT NULL`
  - `sequencia_local INTEGER NOT NULL`
  - `entidade TEXT NOT NULL`
  - `entidade_id TEXT NULL`
  - `acao TEXT NOT NULL`
  - `payload_version INTEGER NOT NULL`
  - `payload_json TEXT NOT NULL`
  - `envelope_sha256 TEXT NOT NULL`
  - `status TEXT NOT NULL DEFAULT 'pendente'`
  - `tentativas INTEGER NOT NULL DEFAULT 0`
  - `proxima_tentativa_em TEXT NULL`
  - `lease_token TEXT NULL`
  - `lease_expira_em TEXT NULL`
  - `ultimo_erro_codigo TEXT NULL`
  - `ultimo_erro_detalhe TEXT NULL`
  - `resultado_entidade_id TEXT NULL`
  - `resultado_json TEXT NULL`
  - `source_clock TEXT NOT NULL` (hora original do dispositivo, ISO-8601 com offset)
  - `created_at TEXT NOT NULL` (instante capturado e normalizado em UTC)
  - `processed_at TEXT NULL`
- FKs: `dispositivo_id -> dispositivos_local.id`
- UNIQUE: `external_id`, `(dispositivo_id, sequencia_local)`
- CHECK: `acao IN ('create','update','delete','revert')`; `status IN ('pendente','processando','processado','falhou','suspeito')`; `sequencia_local > 0`; `payload_version > 0`; `tentativas >= 0`.
- CHECK: `status='processando'` exige `lease_token` e `lease_expira_em` preenchidos; qualquer outro estado exige ambos NULL. `status='processado'` exige `processed_at` e `resultado_json` preenchidos.
- Regras: `envelope_sha256` é SHA-256 do envelope canónico UTF-8 que inclui `external_id`, `dispositivo_id`, `sequencia_local`, `entidade`, `entidade_id`, `acao`, `payload_version`, `payload_json`, `source_clock` e `created_at`, todos capturados uma única vez; chaves ordenadas, números com representação estável e NULLs explícitos. Não incluir campos mutáveis de processamento (status, tentativas, lease, erros ou resultado). O mesmo `external_id` e envelope hash devolve o resultado anterior sem reaplicar efeitos; chave repetida com hash diferente, ou sequência do dispositivo reutilizada por outro evento, gera registo em `offline_eventos_conflitos` e não aplica payload.
- Ciclo de vida: `pendente` → `processando` por lease exclusivo → `processado`; falha transitória regressa a `pendente` com `proxima_tentativa_em`; erro definitivo vai para `falhou`; conflito de identidade/payload ou conflito de stock vai para `suspeito`.
- `processado` exige guardar resultado/ack; leases expiradas podem ser recuperadas por outro worker sem gerar segunda aplicação. Só o worker que conserva o `lease_token` actual pode finalizar; token antigo é rejeitado.
- `sequencia_local` é monotónica por instalação e é alocada/incrementada na mesma transacção que insere o evento. Não ordenar eventos entre dispositivos por `source_clock` ou `created_at`. A fila não ultrapassa uma sequência anterior ainda não `processado`; `falhou`/`suspeito` bloqueia as seguintes até revisão explícita.
- Se chave/seq entrar em conflito com evento ainda não processado, marcar o evento existente `suspeito`; se já estiver `processado`, preservar o estado/ack original e apenas anexar o conflito. Nunca reescrever resultado válido já confirmado.
- Índices: `(status, proxima_tentativa_em, sequencia_local)`, `(dispositivo_id, sequencia_local)`, `(created_at)`.

## 3.36 Entidade: `dispositivos_local`

- Finalidade: identidade persistente de uma instalação e contador de sequência dos seus eventos offline.
- Campos:
  - `id TEXT PRIMARY KEY` (UUIDv4 da instalação)
  - `ultima_sequencia INTEGER NOT NULL DEFAULT 0`
  - `created_at TEXT NOT NULL`
  - `ultimo_evento_em TEXT NULL`
- CHECK: `ultima_sequencia >= 0`.
- Regra: o identificador permanece estável entre reinícios/actualizações da app; reinstalação gera nova identidade. Não apagar nem reiniciar o contador enquanto existirem eventos históricos associados.


## 3.32 Regras adicionais de imutabilidade

A proposta recomenda que após confirmação de operação crítica estes campos sejam imutáveis ou muito restritos:

- `movimento_linhas.quantidade_escala`
- `movimento_linhas.apresentacao_id`
- `movimento_linhas.conversao_id`
- `movimento_linhas.fator_snapshot_numerador`
- `movimento_linhas.fator_snapshot_denominador`
- `movimentos_estoque.data_operacao`
- `movimentos_estoque.transferencia_id`
- `transferencias_estoque.movimento_saida_id`
- `transferencias_estoque.movimento_entrada_id`
- `revertes_movimento.movimento_original_id`
- `inventario_sessao.corte_inicial`

Em vez de alterar estes valores, o sistema deve registrar uma nova correção ou uma nova compensação.



## 3.33 Integridade de propriedade: estabelecimento, armazém, localização, produto e lote

Esta secção complementa e prevalece sobre qualquer descrição anterior mais genérica de FKs simples. O objectivo é impedir referências cruzadas entre entidades que pertencem a âmbitos operacionais diferentes.

### Chaves candidatas obrigatórias

- armazens: UNIQUE (estabelecimento_id, id).
- categorias: UNIQUE (estabelecimento_id, id).
- sectores: UNIQUE (armazem_id, id).
- localizacoes: UNIQUE (armazem_id, id).
- produtos: UNIQUE (estabelecimento_id, id).
- lotes_produto: UNIQUE (produto_id, id).
- As chaves compostas devem existir exactamente na ordem declarada, para serem parent keys válidas no SQLite.

### Relações compostas

- localizacoes(armazem_id, sector_id) referencia sectores(armazem_id, id); sector_id pode ser NULL para localização geral sem sector.
- produtos(estabelecimento_id, categoria_id) referencia categorias(estabelecimento_id, id); categoria_id pode ser NULL.
- estoque_inicial_sessao(estabelecimento_id, armazem_id) referencia armazens(estabelecimento_id, id) e (armazem_id, sector_id) referencia sectores(armazem_id, id) quando sector_id não é NULL.
- inventario_sessao(estabelecimento_id, armazem_id) referencia armazens(estabelecimento_id, id).
- movimento_linhas(produto_id, lote_id), estoque_inicial_item(produto_id, lote_id) e inventario_contagem(produto_id, lote_id) referenciam lotes_produto(produto_id, id). lote_id NULL significa operação sem lote e é permitido pela FK composta.
- transferencia_etapas(armazem_id, sector_id) referencia sectores(armazem_id, id) quando sector_id não é NULL.
- transferencia_etapas(armazem_id, localizacao_id) referencia localizacoes(armazem_id, id).

### Regras adicionais por trigger

- Cada movimento_linhas deve associar um produto ao mesmo estabelecimento da localização de origem ou destino que estiver preenchida.
- Todas as linhas de um mesmo cabeçalho movimentos_estoque devem pertencer ao mesmo estabelecimento. O cabeçalho não pode misturar produtos/locais de estabelecimentos diferentes.
- Em estoque_inicial_item, o produto deve pertencer ao estabelecimento da sessão; o lote, se indicado, ao produto; a localização, se indicada, ao armazém da sessão e ao sector da sessão, quando este estiver definido.
- Em inventario_contagem, o produto deve pertencer ao estabelecimento da sessão; o lote, se indicado, ao produto; a localização obrigatória deve pertencer ao armazém da sessão.
- Em transferencia_etapas, armazém, sector e localização, quando indicados, devem formar uma cadeia de propriedade válida; se o sector for indicado, deve pertencer ao armazém e corresponder ao sector da localização, quando esta estiver associada a um sector.
- As localizações usadas em movimentos confirmados devem estar activas; a validação é repetida na transacção de confirmação para evitar alteração concorrente do estado.
- Não permitir transferência entre estabelecimentos na V1.0.

### Cardinalidade e escopo de transferência V1.0

- Uma linha de transferencias_estoque representa exactamente um produto; pode conter várias linhas operacionais e vários lotes desse mesmo produto.
- transferencias_estoque.produto_id é o produto único autorizado no agregado. Todas as linhas dos movimentos de saída e entrada devem usar esse produto.
- O movimento de saída deve usar um único armazém de origem; o movimento de entrada deve usar um único armazém de destino. Cada lado pode distribuir linhas por várias localizações internas do respectivo armazém.
- Armazém de origem e armazém de destino devem ser distintos e pertencer ao mesmo estabelecimento do produto.
- quantidade_escala do agregado é a soma exacta das linhas por produto no lado de saída e deve ser igual à soma no lado de entrada. A igualdade também deve ser verificada por lote, com comparação NULL-safe; a apresentação/conversão e os snapshots usados devem corresponder entre saída e entrada na V1.0.
- Uma transferência multi-produto exige uma entidade própria de linhas de transferência e fica fora do âmbito desta proposta V1.0; não deve ser simulada inserindo produtos diferentes sob o mesmo agregado.


A categoria de um produto também é limitada ao estabelecimento proprietário: a FK composta de produtos para categorias impede que um produto do estabelecimento A use uma categoria do estabelecimento B. categoria_id NULL continua permitido.


## 3.34 Unicidade NULL-safe em localizações, abertura de stock e contagens

SQLite considera NULL diferente de NULL em constraints UNIQUE. Por isso, as UNIQUE declaradas abaixo não impedem, por si só, duplicados quando os campos opcionais são NULL. A regra lógica deve ser garantida também por triggers:

- localizacoes: identidade (armazem_id, sector_id, codigo); sector_id NULL deve comparar como igual a outro NULL.
- estoque_inicial_item: identidade (sessao_id, produto_id, lote_id, localizacao_id); apenas lote_id pode ser NULL e compara-se com IS. localizacao_id é NOT NULL por PO-03.
- inventario_contagem: identidade (sessao_id, produto_id, lote_id, localizacao_id); lote_id pode ser NULL e compara-se com IS; localizacao_id é NOT NULL.

Para cada tabela, criar trigger BEFORE INSERT e trigger BEFORE UPDATE OF todas as colunas da identidade. O predicado deve comparar cada coluna anulável com IS (por exemplo, existente.lote_id IS NEW.lote_id e existente.sector_id IS NEW.sector_id). No UPDATE, excluir o próprio registo por id <> NEW.id. Em caso de colisão, abortar com mensagens estáveis: localizacao_duplicada_no_armazem_sector, estoque_inicial_item_duplicado e inventario_contagem_duplicada.

A quantidade não faz parte da identidade. Se o mesmo produto/lote/localização já existir na mesma sessão, a quantidade deve ser actualizada na linha de rascunho ou a operação deve ser explicitamente revista; não criar segunda linha equivalente.


Complemento de permissões: usuario_permissoes tem perfil_id anulável. Quando perfil_id é NULL, a linha representa uma permissão atribuída directamente ao utilizador. A identidade (usuario_id, perfil_id, permissao_id) também precisa de triggers NULL-safe INSERT/UPDATE, para impedir duplicação de uma permissão directa ou de uma permissão associada ao mesmo perfil.


## 3.35 Entidade: `reversao_linhas`

- Finalidade: provar a correspondência exacta, individual e obrigatória entre cada linha do movimento original e cada linha do movimento de reversão.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `revertes_movimento_id TEXT NOT NULL`
  - `movimento_original_id TEXT NOT NULL`
  - `linha_original_id TEXT NOT NULL`
  - `movimento_reversao_id TEXT NOT NULL`
  - `linha_reversao_id TEXT NOT NULL`
  - `created_at TEXT NOT NULL`
- Chaves candidatas e FKs:
  - `movimento_linhas` declara `UNIQUE(movimento_id, id)` para suportar referências compostas.
  - `revertes_movimento` declara `UNIQUE(id, movimento_original_id, movimento_reversao_id)`.
  - FK `(revertes_movimento_id, movimento_original_id, movimento_reversao_id) -> revertes_movimento(id, movimento_original_id, movimento_reversao_id)`.
  - FK `(movimento_original_id, linha_original_id) -> movimento_linhas(movimento_id, id)`.
  - FK `(movimento_reversao_id, linha_reversao_id) -> movimento_linhas(movimento_id, id)`.
- UNIQUE: `linha_original_id`, `linha_reversao_id`; cada linha original e cada linha compensatória só pode participar numa correspondência.
- Regras: a linha original pertence ao cabeçalho original; a compensatória pertence ao cabeçalho de reversão; produto, lote NULL-safe, quantidade_escala, quantidade_original, apresentação, conversão e snapshots são iguais; origem e destino são exactamente invertidas. Os cabeçalhos original e compensatório devem ter o mesmo `transferencia_id` (ambos NULL para movimento normal, ambos iguais para cada perna de transferência).
- Ciclo de vida: inserir/alterar/apagar correspondências apenas enquanto o cabeçalho de reversão está em `rascunho`; após confirmação, mapas ficam imutáveis. A relação de cabeçalhos pode apenas transitar de `pendente` para `aprovada`, depois de o cabeçalho compensatório estar confirmado e o mapa completo; não são permitidas transições para rejeitada/cancelada depois de o cabeçalho estar confirmado; os restantes campos ficam imutáveis.
- A confirmação exige que todas as linhas do original e todas as linhas da reversão tenham exactamente uma correspondência. Não aceitar linhas extra, em falta ou duplicadas.
- Índices: `(revertes_movimento_id)`, `(movimento_original_id, linha_original_id)`, `(movimento_reversao_id, linha_reversao_id)`.

A relação `movimento_dependencias` com `tipo_relacao='saldo'` é criada no momento de confirmação de um movimento normal para cada movimento já confirmado que partilhe pelo menos um balde de stock (produto, lote NULL-safe e localização). É uma guarda conservadora de ordem de reversão: se houver dependência `saldo` activa, o movimento anterior não pode ser revertido até os dependentes serem revertidos e as respectivas relações passarem a `resolvida`.


## 3.37 Entidade: `offline_eventos_conflitos`

- Finalidade: registar tentativas de reutilização de `external_id` ou `(dispositivo_id, sequencia_local)` com envelope diferente, sem apagar nem sobrescrever o evento original.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `evento_existente_id TEXT NOT NULL`
  - `external_id_recebido TEXT NOT NULL`
  - `dispositivo_id_recebido TEXT NOT NULL`
  - `sequencia_local_recebida INTEGER NOT NULL`
  - `envelope_sha256_recebido TEXT NOT NULL`
  - `envelope_json_recebido TEXT NOT NULL`
  - `motivo TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'aberto'`
  - `resolvido_por TEXT NULL`
  - `resolvido_em TEXT NULL`
  - `created_at TEXT NOT NULL`
- FKs: `evento_existente_id -> offline_eventos.id`, `resolvido_por -> auth_users.id`.
- UNIQUE: `(evento_existente_id, external_id_recebido, envelope_sha256_recebido)` para não duplicar o mesmo conflito recebido.
- CHECK: `estado IN ('aberto','resolvido','descartado')`; `sequencia_local_recebida > 0`.
- CHECK: estado `aberto` exige `resolvido_por` e `resolvido_em` NULL; `resolvido`/`descartado` exigem ambos preenchidos.
- Regra: payload/envelope recebido é append-only; apenas estado/resolução podem mudar com actor, instante e auditoria. O conflito nunca aplica stock nem altera o ack original. Campos de conteúdo do conflito e evento processado são imutáveis; evento e conflito não podem ser apagados.
- Índices: `(evento_existente_id)`, `(estado)`, `(dispositivo_id_recebido, sequencia_local_recebida)`.


## Nota de integridade PO-03 — abertura de stock com localização obrigatória

Em estoque_inicial_item, localizacao_id é NOT NULL para todas as linhas contabilísticas. Cada linha deve ter quantidade_escala > 0; linhas zero são rejeitadas e não criam movimento. A localização deve estar activa, pertencer ao armazém da sessão e, se a sessão estiver limitada a sector, pertencer também a esse sector. O produto deve pertencer ao estabelecimento da sessão. A sessão não pode ser confirmada sem pelo menos uma linha positiva válida.

A confirmação deve criar uma correspondência 1:1 entre cada item positivo e uma linha de movimento saldo_inicial, com FKs/UNIQUE e triggers que provem a pertença à sessão/cabeçalho, produto, lote, localização e igualdade exacta da quantidade. A sessão, itens, movimento, linhas, vínculos e auditoria são confirmados na mesma transacção. Esta regra de abertura não altera a entidade inventario_contagem nem o fluxo de contagem regular.


## 3.38 Entidade: `aprovacoes_operacao`

- Finalidade: pedido, decisão independente e execução auditável de operações protegidas, sem efeitos enquanto pendente.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `external_id TEXT NOT NULL UNIQUE`
  - `tipo_operacao TEXT NOT NULL`
  - `entidade_tipo TEXT NOT NULL`
  - `entidade_id TEXT NOT NULL`
  - `payload_json TEXT NOT NULL`
  - `payload_sha256 TEXT NOT NULL`
  - `payload_versao INTEGER NOT NULL`
  - `solicitante_id TEXT NOT NULL`
  - `aprovador_id TEXT NULL`
  - `estabelecimento_id TEXT NOT NULL`
  - `armazem_id TEXT NULL`
  - `sector_id TEXT NULL`
  - `motivo TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'pendente'`
  - `correlation_id TEXT NOT NULL`
  - `operacao_id TEXT NOT NULL`
  - `solicitado_em TEXT NOT NULL`
  - `decidido_em TEXT NULL`
  - `executado_em TEXT NULL`
  - `resultado TEXT NULL`
- FKs: `solicitante_id -> auth_users.id`, `aprovador_id -> auth_users.id`, `estabelecimento_id -> estabelecimentos.id`, `(estabelecimento_id, armazem_id) -> armazens(estabelecimento_id, id)` quando armazem_id não é NULL, `(armazem_id, sector_id) -> sectores(armazem_id, id)` quando sector_id não é NULL.
- CHECK: `estado IN ('pendente','aprovada','rejeitada','cancelada','invalidada','executada')`; `aprovador_id IS NULL OR aprovador_id <> solicitante_id`; `sector_id IS NULL OR armazem_id IS NOT NULL`; `payload_versao > 0`; `length(payload_sha256) = 64`.
- CHECK de estado: pendente exige aprovador_id/decidido_em/executado_em NULL; aprovada/rejeitada exige aprovador_id e decidido_em; executada exige aprovador_id, decidido_em e executado_em; cancelada/invalidada não podem executar.
- UNIQUE: `external_id`; unicidade lógica do pedido por `(tipo_operacao, entidade_tipo, entidade_id, payload_sha256)`.
- Índices: `(estado, solicitado_em)`, `(solicitante_id, estado)`, `(aprovador_id, estado)`, `(entidade_tipo, entidade_id)`, `(estabelecimento_id, armazem_id, sector_id)`, `(correlation_id)`, `(operacao_id)`.
- Integridade polimórfica: `entidade_tipo + entidade_id` é validado por trigger contra a tabela-alvo permitida para cada `tipo_operacao`; tipos/tabelas fora da lista V1.0 são rejeitados.
- Imutabilidade: tipo, referência, payload, hash, versão, solicitante, escopo, motivo, correlation_id, operacao_id e solicitado_em são imutáveis após criação. Só decisão e execução avançam por transições controladas e auditadas; qualquer alteração material do payload invalida o pedido e exige novo hash/pedido.
- Separação de funções: solicitante e aprovador são utilizadores distintos e activos; autoaprovação é sempre rejeitada. Limiares numéricos não definidos não são inferidos; operações que dependem deles ficam bloqueadas.
- Atomicidade: para operações transaccionais de stock/permissões, aprovação, revalidação do hash/escopo/permissões, execução e auditoria ocorrem na mesma transacção. Restauro usa staging, journal e eventos auditáveis antes/depois da troca controlada.
 
Nota de modelagem: o estado e o motivo da aprovação não substituem o evento de auditoria. aprovacoes_operacao conserva pedido, hash e decisão; auditoria_eventos conserva a trilha append-only da solicitação, aprovação/rejeição e execução.


### Regras físicas de custódia de trânsito — DEC-FIS-TRANSIT-03

- Cada estabelecimento tem exactamente um armazém lógico transito_sistema, oculto das operações normais e gerido pelo sistema.
- Cada transferência tem exactamente uma localizacao_transito_id exclusiva, criada no armazém lógico do mesmo estabelecimento, com tipo_localizacao=transito_transferencia, is_system_managed=1 e sector_id NULL.
- movimentos_estoque/ movimento_linhas: a perna transferencia_saida tem origem física e destino na localização exclusiva de trânsito; a perna transferencia_entrada tem origem nessa mesma localização e destino físico. Ambas pertencem ao mesmo transferencia_id.
- A localização de trânsito não é contada nem movimentada manualmente; apenas as pernas de transferência e compensações autorizadas a podem usar.
- A recepção é integral na V1.0. Divergência bloqueia a confirmação e mantém a quantidade em trânsito até resolução explícita. Não há recepção parcial nesta versão.
- Triggers validam propriedade do estabelecimento, armazéns de origem/destino distintos, armazém transitório de sistema, localização exclusiva, correspondência dos dois movimentos, produto/lote/quantidade e estados. A quantidade planeada é comparada com o total das linhas antes da expedição; o livro permanece a fonte de verdade.


Nota de criação da transferência: os vínculos para localização e movimentos são temporariamente NULL apenas enquanto estado=agendada, para evitar dependência circular entre transferencias_estoque, localizacoes e movimentos_estoque. A criação do cabeçalho, localização de trânsito, cabeçalhos de movimento em rascunho e preenchimento dos vínculos ocorre numa única transacção; a transição para expedida é impossível enquanto qualquer vínculo estiver NULL.


Regra de vínculo de abertura: estoque_inicial_sessao.movimento_id referencia exactamente um cabeçalho movimentos_estoque do tipo saldo_inicial; cada estoque_inicial_item.movimento_linha_id referencia exactamente uma movimento_linhas pertencente a esse cabeçalho. Triggers validam que todos os itens positivos de uma sessão confirmada têm uma linha ligada, que não existem linhas extra, e que produto/lote/localização/quantidade coincidem exactamente. Os vínculos são NULL apenas em rascunho; a confirmação preenche tudo na mesma transacção.


## 3.39 Convenção de identidade e mapeamento Room v4 — DEC-FIS-ID-01

Todas as PKs e FKs de domínio são TEXT UUID canónico, gerado na aplicação. INTEGER fica reservado a quantidades escaladas, sequências, versões, timestamps, contadores e tamanhos. O dicionário usa nomes lógicos em português; as entidades já existentes preservam as tabelas físicas Room v4: utilizadores → auth_users; categorias → stock_categories; sectores → stock_sectors; produtos → stock_products. auth_audit_events e auth_security_state permanecem preservadas como tabelas de autenticação/segurança existentes; auditoria_eventos é a nova trilha geral.

As tabelas novas usam UUID TEXT nas suas PKs e nas FKs correspondentes. A migração v4 atribui catálogo legado sem escopo a um estabelecimento/armazém placeholder único, assinalado para revisão, e mapeia unidades-base legadas por código suportado. Não inventar IDs numéricos, não recriar registos nem perder IDs existentes.

## 3.40 Entidade: `transferencia_divergencias` — DEC-FIS-TRANSIT-04

- Finalidade: registar divergência física/documental na recepção sem lançar crédito parcial ao destino.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `external_id TEXT NOT NULL UNIQUE`
  - `transferencia_id TEXT NOT NULL`
  - `tipo_divergencia TEXT NOT NULL`
  - `estado TEXT NOT NULL DEFAULT 'aberta'`
  - `motivo TEXT NOT NULL`
  - `reportado_por TEXT NOT NULL`
  - `reportado_em TEXT NOT NULL`
  - `resolucao_tipo TEXT NULL`
  - `resolucao TEXT NULL`
  - `resolvido_por TEXT NULL`
  - `resolvido_em TEXT NULL`
- FKs: `transferencia_id -> transferencias_estoque.id`, `reportado_por -> auth_users.id`, `resolvido_por -> auth_users.id`.
- CHECK: `tipo_divergencia IN ('falta','sobra','lote_inesperado','lote_em_falta','avaria','documental','outro')`; `estado IN ('aberta','resolvida','cancelada')`.
- CHECK: estado aberta exige resolução/resolvido_por/resolvido_em NULL; estado resolvida exige resolução_tipo, resolução, resolvido_por e resolvido_em.
- CHECK: `resolucao_tipo IN ('recontagem_integral','correcao_documental','devolucao_integral')` quando não NULL.
- Índice único parcial: no máximo uma divergência aberta por transferência; índices por `(transferencia_id, reportado_em)` e `(estado)`.
- Regra: a divergência é aberta apenas depois da expedição e antes da recepção. Não confirma movimentos nem altera saldo. A transferência fica `em_divergencia`; toda a quantidade expedida permanece na localização transitória. Uma nova divergência não pode ser aberta enquanto existir outra aberta para a mesma transferência.
- Resolução V1.0: `recontagem_integral` só fecha se todas as quantidades observadas por produto/lote coincidirem exactamente com as expedidas e não existir avaria; `correcao_documental` só fecha quando a contagem física integral coincide e a documentação foi corrigida com evidência auditável. Ambas permitem depois a recepção integral normal. `devolucao_integral` só fecha quando toda a mercadoria regressa à origem e a reversão da perna de saída é confirmada. Falta/sobra/avaria não explicada mantém a divergência aberta; não há baixa, recepção parcial ou ajuste automático.

## 3.41 Entidade: `transferencia_divergencia_itens` — DEC-FIS-TRANSIT-04

- Finalidade: detalhe por produto/lote das quantidades esperadas e observadas numa divergência.
- Campos:
  - `id TEXT NOT NULL PRIMARY KEY`
  - `divergencia_id TEXT NOT NULL`
  - `produto_id TEXT NOT NULL`
  - `lote_id TEXT NULL`
  - `quantidade_enviada_escala INTEGER NOT NULL`
  - `quantidade_observada_escala INTEGER NOT NULL`
  - `diferenca_escala INTEGER NOT NULL`
  - `observacao TEXT NULL`
- FKs: `divergencia_id -> transferencia_divergencias.id`, `produto_id -> produtos.id`, `(produto_id, lote_id) -> lotes_produto(produto_id, id)`.
- CHECK: `quantidade_enviada_escala >= 0`; `quantidade_observada_escala >= 0`; `quantidade_enviada_escala + quantidade_observada_escala > 0`; `diferenca_escala = quantidade_observada_escala - quantidade_enviada_escala`. Quantidade enviada zero permite registar lote inesperado observado.
- UNIQUE lógico NULL-safe: `(divergencia_id, produto_id, lote_id)`; lote_id NULL compara como igual via trigger.
- Regra: produto tem de coincidir com transferencias_estoque.produto_id; quantidade enviada tem de coincidir exactamente com a soma expedida no livro para o lote; o conjunto de itens tem de cobrir todos os lotes expedidos, incluindo o lote NULL se aplicável. Itens e observações ficam imutáveis depois de a divergência ser resolvida. Nenhuma linha desta entidade gera saldo.
- Índices: `(divergencia_id)`, `(produto_id, lote_id)`.

