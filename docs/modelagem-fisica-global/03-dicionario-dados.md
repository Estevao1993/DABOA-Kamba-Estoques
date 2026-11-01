# 03. Dicionário de dados

## 3.1 Entidade: `estabelecimentos`

- Finalidade: um ou mais estabelecimentos de gestão de stock
- Campos principais:
  - `id INTEGER PK`
  - `external_id TEXT UNIQUE`
  - `nome TEXT NOT NULL`
  - `codigo TEXT UNIQUE`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
  - `created_at TEXT NOT NULL`
  - `created_by INTEGER`
  - `updated_at TEXT`
- Chaves estrangeiras: `created_by -> usuarios.id`
- Nullability: `created_by` nullable
- CHECK: `estado IN ('ativo','inativo','em_analise')`
- Índices: `(codigo)`, `(estado)`

## 3.2 Entidade: `armazens`

- Finalidade: guardar inventários por armazém
- Campos principais:
  - `id`
  - `estabelecimento_id`
  - `codigo`
  - `nome`
  - `estado`
  - `created_at`
- FK: `estabelecimento_id -> estabelecimentos.id`
- Unique: `(estabelecimento_id,codigo)`
- CHECK: `estado IN ('ativo','inativo')`

## 3.3 Entidade: `sectores`

- Finalidade: particionar o armazém em sectores
- Campos: `id`, `armazem_id`, `codigo`, `nome`, `estado`
- FK: `armazem_id -> armazens.id`
- Unique: `(armazem_id,codigo)`

## 3.4 Entidade: `localizacoes`

- Finalidade: localização interna (prateleira, balcao, zona, etc.)
- Campos: `id`, `armazem_id`, `sector_id`, `codigo`, `nome`, `tipo_localizacao`, `estado`
- FKs: `armazem_id`, `sector_id`
- Unique: `(armazem_id, sector_id, codigo)`

## 3.5 Entidade: `categorias`

- Finalidade: classificação de produtos
- Campos: `id`, `estabelecimento_id`, `nome`, `codigo`, `estado`
- FK: `estabelecimento_id -> estabelecimentos.id`
- Unique: `(estabelecimento_id,nome)` e `(estabelecimento_id,codigo)`

## 3.6 Entidade: `dimensoes`

- Finalidade: agrupar unidades por dimensão física
- Campos: `id`, `codigo`, `nome`, `estado`
- Unique: `codigo`

## 3.7 Entidade: `unidades_medida`

- Finalidade: unidade de medida suportada
- Campos: `id`, `dimensao_id`, `codigo`, `nome`, `simbolo`, `escala`, `estado`
- FK: `dimensao_id -> dimensoes.id`
- Unique: `(dimensao_id,codigo)`

## 3.8 Entidade: `produtos`

- Finalidade: catálogo mestre de produtos
- Campos:
  - `id`
  - `estabelecimento_id`
  - `categoria_id`
  - `codigo_interno`
  - `codigo_barras`
  - `nome`
  - `descricao`
  - `unidade_base_id`
  - `precisao_decimal INTEGER NOT NULL DEFAULT 0`
  - `tipo_quantidade TEXT NOT NULL` (`contavel` ou `mensuravel`)
  - `exige_lote INTEGER NOT NULL DEFAULT 0`
  - `status TEXT NOT NULL DEFAULT 'ativo'`
  - `created_at`
  - `created_by`
  - `updated_at`
- FKs: `estabelecimento_id`, `categoria_id`, `unidade_base_id`, `created_by`
- Unique: `(estabelecimento_id, codigo_interno)`, `(estabelecimento_id, codigo_barras)` quando aplicável
- CHECK: `tipo_quantidade IN ('contavel','mensuravel')`
- CHECK: `precisao_decimal BETWEEN 0 AND 3`
- CHECK: `status IN ('ativo','inativo','corrigido','pendente_revisao')`

## 3.9 Entidade: `apresentacoes_produto`

- Finalidade: configurar embalagens e apresentações por produto
- Campos: `id`, `produto_id`, `codigo`, `nome`, `tipo_apresentacao`, `estado`, `created_at` , `created_by`
- FK: `produto_id -> produtos.id`
- Unique: `(produto_id, codigo)`
- CHECK: `tipo_apresentacao IN ('embalagem','dose','caixa','unidade','outro')`

## 3.10 Entidade: `conversoes_produto`

- Finalidade: manter factor histórico por versão de apresentação
- Campos:
  - `id`
  - `produto_id`
  - `apresentacao_id`
  - `versao INTEGER NOT NULL`
  - `fator_base TEXT NOT NULL`
  - `fator_escala INTEGER NOT NULL DEFAULT 1000`
  - `vigente_desde TEXT NOT NULL`
  - `vigente_ate TEXT`
  - `estado TEXT NOT NULL DEFAULT 'ativo'`
  - `created_by`
- FKs: `produto_id` e `apresentacao_id`
- Unique: `(apresentacao_id, versao)`
- CHECK: `fator_base > 0`
- CHECK: `estado IN ('ativo','inativo','historico')`

## 3.11 Entidade: `lotes_produto`

- Finalidade: rastreabilidade por lote e validade
- Campos: `id`, `produto_id`, `codigo_lote`, `data_fabricacao`, `data_validade`, `estado`, `quantidade_ativa_escala`
- FK: `produto_id -> produtos.id`
- Unique: `(produto_id, codigo_lote)` quando aplicável
- CHECK: `estado IN ('ativo','vencido','bloqueado','fechado')`

## 3.12 Entidade: `usuarios`

- Finalidade: utilizadores
- Campos: `id`, `username`, `nome`, `email`, `senha_hash`, `salt`, `estado`, `ultimo_login`, `created_at`
- Unique: `(username)`, `(email)` quando preenchido
- CHECK: `estado IN ('ativo','inativo','bloqueado')`

## 3.13 Entidade: `perfis`

- Finalidade: perfis administrativos de negócio
- Campos: `id`, `codigo`, `nome`, `descricao`, `estado`
- Unique: `codigo`

## 3.14 Entidade: `permissoes`

- Finalidade: autorização por operação
- Campos: `id`, `codigo`, `nome`, `descricao`, `categoria`, `estado`
- Unique: `codigo`

## 3.15 Entidade: `usuarios_permissoes`

- Finalidade: relacionamento utilizador → permissões
- Campos: `usuario_id`, `perfil_id`, `permissao_id`, `valor`, `created_at`
- FKs: `usuario_id`, `perfil_id`, `permissao_id`
- Unique: `(usuario_id, perfil_id, permissao_id)`

## 3.16 Entidade: `estoque_inicial_sessao`

- Finalidade: sessão de abertura de stock
- Campos: `id`, `estabelecimento_id`, `armazem_id`, `sector_id`, `usuario_id`, `observacao`, `estado`, `data_operacao`, `created_at`
- FKs: `estabelecimento_id`, `armazem_id`, `sector_id`, `usuario_id`
- CHECK: `estado IN ('rascunho','confirmado','cancelado')`

## 3.17 Entidade: `estoque_inicial_item`

- Finalidade: cada linha de abertura de stock
- Campos: `id`, `sessao_id`, `produto_id`, `lote_id`, `localizacao_id`, `quantidade_escala`, `quantidade_original`, `created_at`
- FKs: `sessao_id`, `produto_id`, `lote_id`, `localizacao_id`
- Unique: `(sessao_id, produto_id, lote_id, localizacao_id)`

## 3.18 Entidade: `movimentos_estoque`

- Finalidade: livro de eventos de stock
- Campos:
  - `id`
  - `external_id`
  - `tipo_movimento TEXT NOT NULL`
  - `produto_id`
  - `armazem_origem_id`
  - `armazem_destino_id`
  - `localizacao_origem_id`
  - `localizacao_destino_id`
  - `lote_id`
  - `usuario_id`
  - `motivo TEXT`
  - `referencia_externa TEXT`
  - `estado TEXT NOT NULL DEFAULT 'confirmado'`
  - `quantidade_escala INTEGER NOT NULL`
  - `quantidade_original TEXT`
  - `apresentacao_id`
  - `conversao_id`
  - `fator_snapshot TEXT`
  - `data_operacao TEXT NOT NULL`
  - `created_at TEXT NOT NULL`
- CHECK: `tipo_movimento IN ('entrada','saida','transferencia_saida','transferencia_entrada','perda','desperdicio','ajuste_pos','ajuste_neg','inventario','reversao')`
- CHECK: `estado IN ('rascunho','confirmado','cancelado','revertido','pendente_revisao')`
- FKs: produto, armazéns/localizações, lote, usuário, apresentação, conversão

## 3.19 Entidade: `linhas_movimento`

- Finalidade: detalhamento de cada movimento por unidade, fator e localizações
- Campos: `id`, `movimento_id`, `produto_id`, `lote_id`, `localizacao_id`, `quantidade_escala`, `quantidade_original`, `apresentacao_id`, `conversao_id`, `factor_snapshot`
- FK: `movimento_id -> movimentos_estoque.id`
- Unique: `(movimento_id, produto_id, lote_id, localizacao_id)`

## 3.20 Entidade: `transferencias_estoque`

- Finalidade: gestão de transferências entre sectores/armazéns
- Campos: `id`, `external_id`, `produto_id`, `origem_id`, `destino_id`, `quantidade_escala`, `estado`, `usuario_solicitante_id`, `usuario_confirmou_id`, `data_operacao`, `created_at`
- Unique: `(external_id)`
- CHECK: `estado IN ('rascunho','em_transito','recebido','cancelado','negociacao')`

## 3.21 Entidade: `transferencia_etapas`

- Finalidade: rastreio de origem, trânsito e destino
- Campos: `id`, `transferencia_id`, `tipo_etapa`, `armazem_id`, `sector_id`, `localizacao_id`, `estado`, `usuario_id`, `data_registro`
- FK: `transferencia_id`, `armazem_id`, `sector_id`, `localizacao_id`, `usuario_id`
- CHECK: `tipo_etapa IN ('expedicao','transito','recepcao')`

## 3.22 Entidade: `inventario_sessao`

- Finalidade: sessão de contagem
- Campos: `id`, `estabelecimento_id`, `armazem_id`, `usuario_id`, `corte_inicial`, `corte_final`, `estado`, `observacao`, `created_at`
- Unique: `(estabelecimento_id, armazem_id, corte_inicial)` quando aplicável
- CHECK: `estado IN ('aberta','em_contagem','fechada','reaberta','cancelada')`

## 3.23 Entidade: `inventario_contagem`

- Finalidade: cada linha de contagem física
- Campos: `id`, `sessao_id`, `produto_id`, `lote_id`, `localizacao_id`, `quantidade_esperada_escala`, `quantidade_contada_escala`, `diferenca_escala`, `estado`, `usuario_id`
- FKs: `sessao_id`, `produto_id`, `localizacao_id`, `usuario_id`
- CHECK: `estado IN ('pendente','valida','rejeitada')`

## 3.24 Entidade: `inventario_divergencia`

- Finalidade: registrar desvios e requerimentos de revisão
- Campos: `id`, `sessao_id`, `contagem_id`, `quantidade_diferenca_escala`, `motivo`, `estado`, `responsavel_id`, `created_at`
- FKs: `sessao_id`, `contagem_id`, `responsavel_id`
- CHECK: `estado IN ('aberta','em_revisao','resolvida','rejeitada')`

## 3.25 Entidade: `ajustes_estoque`

- Finalidade: aplicar correções autorizadas
- Campos: `id`, `movimento_origem_id`, `divergencia_id`, `tipo_ajuste`, `quantidade_escala`, `motivo`, `estado`, `usuario_id`, `created_at`
- FKs: `movimento_origem_id`, `divergencia_id`, `usuario_id`
- CHECK: `tipo_ajuste IN ('correcao','ajuste_inventario','reclassificacao')`

## 3.26 Entidade: `revertes_movimento`

- Finalidade: compensação de movimento confirmado
- Campos: `id`, `movimento_original_id`, `tipo_reversao`, `quantidade_escala`, `motivo`, `estado`, `usuario_id`, `created_at`
- FKs: `movimento_original_id`, `usuario_id`
- Unique: `(movimento_original_id, tipo_reversao)` quando aplicável
- CHECK: `tipo_reversao IN ('total','parcial','compensatoria')`

## 3.27 Entidade: `auditoria_eventos`

- Finalidade: rastreio global de ações
- Campos: `id`, `usuario_id`, `tipo_evento`, `entidade`, `entidade_id`, `descricao`, `data_evento`, `payload_json`
- FK: `usuario_id -> usuarios.id`
- CHECK: `tipo_evento IN ('create','update','delete','login','logout','ajuste','reversao','backup')`

## 3.28 Entidade: `backup_metadados`

- Finalidade: rastreio de backups e restauração
- Campos: `id`, `external_id`, `tipo_backup`, `arquivo_path`, `sha256`, `estado`, `criado_por`, `criado_em`, `verificado_em`
- FK: `criado_por -> usuarios.id`
- CHECK: `tipo_backup IN ('manual','automatica','recuperacao')`

## 3.29 Entidade: `offline_eventos`

- Finalidade: preparar sincronização futura e auditoria offline
- Campos: `id`, `external_id`, `entidade`, `acao`, `payload_json`, `status`, `created_at`, `processed_at`
- CHECK: `status IN ('pendente','processado','falhou')`


## 3.30 Observações sobre campos imutáveis

Campos que devem ser imutáveis após confirmação de operação crítica:

- `fator_snapshot` em movimentos
- `quantidade_escala` em linha de movimento confirmada
- `tipo_movimento` e `movimento_original_id` em reversões
- `corte_inicial` em inventário fechado
- `tipo_apresentacao` e `versao` em conversão ativa
- `codigo_interno` do produto quando há histórico do mesmo

Esses campos devem ser preservados, nunca substituídos por novos valores sem registo explícito de correção.
