# 04. ERD e relações

## 4.1 Visão geral da relação entre entidades

A proposta organiza o esquema em cinco grupos de relações:

1. Catálogo institucional
2. Catálogo de itens e unidades
3. Operações de estoque
4. Inventário e ajustes
5. Segurança e auditoria

## 4.2 Relações principais

- `estabelecimentos` 1:N `armazens`
- `armazens` 1:N `sectores`
- `armazens` 1:N `localizacoes`
- `sectores` 1:N `localizacoes`
- `estabelecimentos` 1:N `categorias`
- `dimensoes` 1:N `unidades_medida`
- `estabelecimentos` 1:N `produtos`
- `produtos` 1:N `apresentacoes_produto`
- `apresentacoes_produto` 1:N `conversoes_produto`
- `produtos` 1:N `lotes_produto`
- `usuarios` 1:N `auditoria_eventos`
- `usuarios` 1:N `movimentos_estoque`
- `produtos` 1:N `movimentos_estoque`
- `movimentos_estoque` 1:N `linhas_movimento`
- `transferencias_estoque` 1:N `transferencia_etapas`
- `inventario_sessao` 1:N `inventario_contagem`
- `inventario_contagem` 1:N `inventario_divergencia`
- `movimentos_estoque` 1:N `ajustes_estoque`
- `movimentos_estoque` 1:N `revertes_movimento`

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
         │    └── CONVERSOES_PRODUTO
         ├── LOTES_PRODUTO
         └── MOVIMENTOS_ESTOQUE
               ├── LINHAS_MOVIMENTO
               ├── AJUSTES_ESTOQUE
               └── REVERTES_MOVIMENTO

TRANSFERENCIAS_ESTOQUE
  └── TRANSFERENCIA_ETAPAS

INVENTARIO_SESSAO
  └── INVENTARIO_CONTAGEM
        └── INVENTARIO_DIVERGENCIA

USUARIOS
  ├── PERFIS
  ├── PERMISSOES
  ├── USUARIOS_PERMISSOES
  ├── AUDITORIA_EVENTOS
  ├── BACKUP_METADADOS
  └── OFFLINE_EVENTOS
```

## 4.4 Relações de cardinalidade

### 1:N

- um produto tem muitas apresentações
- uma apresentação tem muitas versões de conversão
- um armazém tem muitos sectores
- uma sessão de inventário tem muitas contagens
- um movimento tem muitas linhas

### N:N

- utilizadores e permissões são modelados pela entidade associativa `usuarios_permissoes`
- futuras necessidades de sincronização podem usar `offline_eventos` como tabela de trabalho para eventos do cliente

## 4.5 Regra de neutralização de dados

O desenho evita:

- duplicar quantidade em vários lugares como fonte de verdade
- criar saldos em tabelas separadas como origem primária
- armazenar dados sem contexto de produto, local e timestamp
- misturar auditoria com operação de negócio

## 4.6 Recomendação de relacionamento Room

No Room, as entidades devem ser modeladas como entidades separadas, com relações definidas por `@Relation` somente em DAO de consulta, não como tabelas redundantes. Qualquer vista de saldo deve ser calculada em query de leitura ou materializada apenas em cache explícito.
