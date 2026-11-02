# 04. ERD e relações

## 4.1 Visão geral

O ERD estrutura a base em cinco grupos principais:

1. Catálogo institucional
2. Catálogo de produto e unidades
3. Operações de stock
4. Inventário e ajustes
5. Segurança e auditoria

## 4.2 Cardinalidades principais

### 4.2.1 Estabelecimentos e estruturas organizacionais

- `estabelecimentos` 1:N `armazens`
- `armazens` 1:N `sectores`
- `armazens` 1:N `localizacoes`
- `sectores` 1:N `localizacoes`
- `estabelecimentos` 1:N `categorias`
- `estabelecimentos` 1:N `produtos`

### 4.2.2 Produtos, unidades e conversões

- `dimensoes` 1:N `unidades_medida`
- `produtos` 1:N `apresentacoes_produto`
- `apresentacoes_produto` 1:N `conversoes_produto`
- `produtos` 1:N `lotes_produto`
- `produtos` 1:N `estoque_inicial_item`
- `estoque_inicial_sessao` 1:0..1 `movimentos_estoque` (cabeçalho saldo_inicial via movimento_id)
- `estoque_inicial_item` 1:0..1 `movimento_linhas` (via movimento_linha_id; obrigatório após confirmação)
- `produtos` 1:N `movimento_linhas`

### 4.2.3 Operações de stock

- `movimentos_estoque` 1:N `movimento_linhas`
- `movimentos_estoque` N:1 `auth_users`
- `movimentos_estoque` N:1 `transferencias_estoque` (opcional, para transferências)
- `estabelecimentos` 1:1 `armazens` de sistema do tipo transito_sistema
- `armazens` de trânsito 1:N `localizacoes` lógicas, uma exclusiva por transferência
- `transferencias_estoque` 1:1 `localizacoes` de trânsito via localizacao_transito_id
- `transferencias_estoque` 1:N `transferencia_etapas`
- `transferencias_estoque` 1:2 `movimentos_estoque` por meio de `movimento_saida_id` e `movimento_entrada_id`
- `movimentos_estoque` 1:N `movimento_dependencias` (origem)
- `movimentos_estoque` 1:N `movimento_dependencias` (dependente)

### 4.2.4 Inventário e divergência

- `inventario_sessao` 1:N `inventario_contagem`
- `inventario_contagem` 1:0..1 `inventario_divergencia`
- `movimentos_estoque` 1:0..1 `ajustes_estoque`
- `movimentos_estoque` 1:0..1 `revertes_movimento` (original)
- `movimentos_estoque` 1:0..1 `revertes_movimento` (reversão)
- `revertes_movimento` 1:N `reversao_linhas`
- `movimento_linhas` 1:0..1 `reversao_linhas` (linha original)
- `movimento_linhas` 1:0..1 `reversao_linhas` (linha compensatória)

### 4.2.5 Segurança e auditoria

- `auth_users` 1:N `auditoria_eventos`
- `auth_users` 0..N `backup_metadados` (`criado_por` é NULL apenas para backup automático genuinamente executado pelo sistema; a origem técnica fica auditada).
- `auth_users` N:N `permissoes` via `usuario_permissoes`, com escopo de estabelecimento/armazém/sector
- `auth_users` 1:N `aprovacoes_operacao` como solicitante
- `auth_users` 0..N `aprovacoes_operacao` como aprovador
- `aprovacoes_operacao` 0..N `auditoria_eventos` via aprovacao_id; eventos de auditoria mantêm correlation_id/operacao_id para agrupar o ciclo completo
- `estabelecimentos` 1:N `usuario_permissoes` e `aprovacoes_operacao`; `armazens`/`sectores` restringem o escopo quando preenchidos

## 4.3 Diagrama textual do ERD

```text
ESTABELECIMENTOS
  ├── ARMAZENS
  │    ├── SECTORES
  │    │    └── LOCALIZACOES
  │    └── LOCALIZACOES
  ├── CATEGORIAS
  └── PRODUTOS
        ├── APRESENTACOES_PRODUTO
        │     └── CONVERSOES_PRODUTO
        ├── LOTES_PRODUTO
        ├── ESTOQUE_INICIAL_ITEM
        ├── MOVIMENTOS_ESTOQUE
        │     ├── MOVIMENTO_LINHAS
        │     ├── AJUSTES_ESTOQUE
        │     ├── REVERTES_MOVIMENTO
        │     └── MOVIMENTO_DEPENDENCIAS
        └── MOVIMENTO_DEPENDENCIAS

TRANSFERENCIAS_ESTOQUE
  ├── MOVIMENTOS_ESTOQUE (saida)
  ├── MOVIMENTOS_ESTOQUE (entrada)
  └── TRANSFERENCIA_ETAPAS

INVENTARIO_SESSAO
  └── INVENTARIO_CONTAGEM
        └── INVENTARIO_DIVERGENCIA

AUTH_USERS
  ├── PERFIS
  ├── PERMISSOES
  ├── USUARIO_PERMISSOES
  ├── APROVACOES_OPERACAO
  ├── AUDITORIA_EVENTOS
  ├── BACKUP_METADADOS
  └── OFFLINE_EVENTOS
```

## 4.4 Relações críticas e regras de desenho

### 4.4.1 Sem duplicação do stock em cada tabela

O stock não é duplicado em `transferencias_estoque`, `revertes_movimento`, `ajustes_estoque` ou `inventario_contagem` como fonte de verdade. Essas tabelas guardam informação de contexto, vínculo e autorização, mas o saldo real é derivado de `movimentos_estoque` e `movimento_linhas`.

### 4.4.2 Transferência e trânsito

Uma transferência é representada por:

- um registo em `transferencias_estoque`
- dois registos em `movimentos_estoque`
- uma série de `transferencia_etapas`

O trânsito é representado por uma localização lógica exclusiva da transferência, dentro do armazém de sistema do estabelecimento. As linhas de movimentos debitam a origem e creditam essa localização na expedição; na recepção debitam a mesma localização e creditam o destino. Não existe saldo paralelo: o balde é calculado pelo mesmo livro de movimentos e é excluído do stock físico disponível.

### 4.4.3 Ajuste e reversão

Ajuste e reversão não substituem o histórico; ambos ligam-se ao movimento original por FK. O movimento compensatório também permanece em `movimentos_estoque`.

## 4.5 Recomendação de relacionamento Room

No Room, as entidades devem estar separadas e os relacionamentos `@Relation` devem ser usados apenas em queries de leitura. Não devem existir entidades “resumo de saldo” como fonte de verdade; as vistas de saldo devem ser derivadas de queries ou caches explícitos, nunca assumidas como registos primários.


## 4.6 Propriedade e cardinalidade operacional complementares

- armazens pertence a um único estabelecimento; sectores e localizacoes pertencem ao mesmo armazem.
- lotes_produto pertence ao mesmo produto referenciado por cada item de estoque inicial, linha de movimento ou contagem.
- estoque_inicial_sessao e inventario_sessao referenciam um armazém do próprio estabelecimento.
- transferencias_estoque representa um único produto e liga exactamente um movimento de saída e um movimento de entrada; cada lado pode conter várias linhas/lotes desse produto.
- Uma transferência V1.0 liga dois armazéns distintos do mesmo estabelecimento; transferências multi-produto ou entre estabelecimentos exigem revisão futura do modelo.


### 4.6.1 Correspondência de reversão

`revertes_movimento` liga um cabeçalho original a exactamente um cabeçalho compensatório. `reversao_linhas` liga cada linha original à sua linha inversa, com FKs compostas que comprovam a pertença aos cabeçalhos da relação. A cardinalidade é um-para-um nos dois lados; reversão integral sem correspondência completa não pode ser confirmada.


### 4.6.2 Inventário temporal

ERD note: `sequencia_livro` is a temporal watermark, not a foreign-key relationship.
- `inventario_sessao` 1:N `inventario_contagem`
- `inventario_contagem` 1:0..1 `inventario_divergencia`
- `inventario_divergencia` 1:0..1 `ajustes_estoque`
- `ajustes_estoque` 1:1 opcional `movimentos_estoque` (cada movimento de ajuste é referenciado no máximo uma vez)


### 4.6.3 Outbox e conflitos offline

- `dispositivos_local` 1:N `offline_eventos`
- `offline_eventos` 1:N `offline_eventos_conflitos` (evento original e tentativas de envelope conflitante)


### 4.6.4 Aprovação e escopo de autorização

- `estabelecimentos` 1:N `usuario_permissoes`; cada atribuição pertence obrigatoriamente a um estabelecimento.
- `armazens` 0..N `usuario_permissoes`; quando preenchido, restringe a atribuição ao armazém.
- `sectores` 0..N `usuario_permissoes`; quando preenchido, restringe a atribuição ao sector do armazém indicado.
- `auth_users` 1:N `aprovacoes_operacao` como solicitante e 0..N como aprovador; solicitante e aprovador têm de ser distintos.
- `aprovacoes_operacao` referencia a operação protegida por tipo + entidade_tipo + entidade_id, validada por trigger, e conserva hash/versionamento do payload aprovado.


### 4.6.5 Custódia de trânsito por transferência

- `estabelecimentos` 1:1 `armazens` com tipo `transito_sistema` (índice único parcial por estabelecimento).
- `armazens` de trânsito 1:N `localizacoes` com tipo `transito_transferencia` e gestão exclusiva do sistema.
- `transferencias_estoque` 1:1 `localizacoes` de trânsito por `localizacao_transito_id` (UNIQUE); cada localização pertence ao armazém transitório do mesmo estabelecimento.
- `movimento_linhas` da expedição liga localização física de origem à localização transitória; linhas de recepção ligam a mesma localização transitória ao destino físico.
- Recepção integral é obrigatória na V1.0; divergência mantém a transferência em custódia até resolução explícita, sem crédito parcial ao destino.


### 4.6.6 Correspondência da abertura inicial

- `estoque_inicial_sessao` referencia no máximo um cabeçalho `movimentos_estoque` por movimento_id UNIQUE; quando confirmada, a referência é obrigatória e o cabeçalho tem tipo saldo_inicial.
- Cada `estoque_inicial_item` referencia no máximo uma `movimento_linhas` por movimento_linha_id UNIQUE; quando a sessão é confirmada, cada item positivo tem exactamente uma linha.
- Triggers provam que a linha pertence ao cabeçalho da sessão e que produto/lote/localização/quantidade coincidem; não pode haver linhas extra nem itens sem linha.


Nota física: AUTH_USERS corresponde à tabela existente auth_users do Room v4; IDs UUID TEXT são preservados. A trilha auth_audit_events existente mantém eventos de autenticação, enquanto auditoria_eventos regista operações gerais de negócio/segurança.

### 4.6.7 Divergências, recontagem e devolução de transferências

- `transferencias_estoque` 1:N `transferencia_divergencias`; apenas uma divergência pode estar aberta por transferência.
- `transferencia_divergencias` 1:N `transferencia_divergencia_itens`; cada item identifica produto/lote e quantidades enviadas/observadas.
- `transferencia_etapas` 0..1 `transferencia_divergencias` por etapa via divergencia_id; todas as etapas são append-only.
- `transferencias_estoque.movimento_devolucao_id` 0..1 referencia o movimento compensatório da perna de saída quando uma expedição é integralmente devolvida/rejeitada.
- A devolução pós-expedição usa `revertes_movimento` para ligar a reversão ao movimento de saída original; não cria uma segunda fonte de stock.
- Uma transferência recebida só passa a revertida com duas reversões totais: entrada destino→trânsito e saída trânsito→origem.

