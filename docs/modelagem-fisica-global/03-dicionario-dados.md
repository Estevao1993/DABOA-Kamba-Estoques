# 02. Modelo físico global proposto

## 2.1 Premissas estruturais

A proposta parte dos seguintes princípios:

- o histórico de movimentos confirmados é a única fonte de verdade
- cada operação crítica deve ser transaccional
- cada movimento preserva snapshot do contexto que o originou
- qualquer saldo ou projeção deve ser derivado do histórico
- não existem alterações silenciosas em eventos confirmados

## 2.2 Visão geral da arquitectura de dados

A base deve cobrir as seguintes camadas de persistência:

1. Administração institucional
   - estabelecimentos
   - armazéns
   - sectores
   - localizações

2. Catálogo
   - categorias
   - dimensões
   - unidades de medida
   - produtos
   - apresentações
   - versões de conversão

3. Operações de estoque
   - sessões de estoque inicial
   - movimentos
   - linhas de movimento
   - transferências
   - lotes e validades

4. Inventário e conferência
   - sessões de inventário
   - contagens físicas
   - divergências
   - ajustes

5. Segurança e auditoria
   - utilizadores
   - perfis e permissões
   - eventos de auditoria
   - log de sincronização/futuro backup

6. Backup e restauração
   - metadados de cópia
   - verificações de integridade

## 2.3 Representação decimal exacta em SQLite

A regra recomendada para a V1.0 é guardar todas as quantidades em `INTEGER` escalado na unidade-base.

- para itens contáveis: `quantidade_escala = quantidade`
- para itens mensuráveis: `quantidade_escala = quantidade * 1000`
- o valor real é `quantidade_escala / 1000.0` no domínio de negócio
- o produto define a precisão máxima, até 3 casas decimais
- se o cálculo gerar mais casas do que a precisão permitida, a operação falha e não arredonda

Exemplos:

- 1,250 kg -> `1250`
- 0,750 L -> `750`
- 13 unidades -> `13`

Se for necessário, extensões futuras podem usar outra escala, mas a V1.0 deve funcionar com escala 3 e sem `REAL`/`FLOAT` em stock.

## 2.4 Estrutura definitiva de movimentos e linhas

A proposta distingue claramente entre:

- `movimentos_estoque`: cabeçalho do evento de stock
- `movimento_linhas`: detalhe do evento por produto/localização/lote
- `transferencias_estoque`: agregador lógico da operação de transferência
- `transferencia_etapas`: evolução do estado da transferência
- `movimento_dependencias`: rastreio de dependências entre eventos

### 2.4.1 `movimentos_estoque`

Tabela do livro de movimentos. Cada registo representa um evento confirmado ou pendente, com:

- produto
- tipo de movimento
- data da operação
- utilizador responsável
- motivo e referência externa
- quantidade normalizada em unidade-base
- localizações envolvidas
- lote e conversão usadas
- estado do evento

### 2.4.2 `movimento_linhas`

Tabela de detalhe do movimento. Cada linha representa um detalhe do evento, por exemplo:

- um produto numa localização
- um lote específico
- uma quantidade líquida normalizada
- a apresentação e factor usados nesse detalhe

A linha nunca substitui o movimento original. Ela apenas detalha o evento do cabeçalho.

### 2.4.3 `transferencias_estoque`

Uma transferência é uma operação lógica composta por dois movimentos de stock:

- movimento de saída da origem
- movimento de entrada do destino

Ambos permanecem como registos em `movimentos_estoque`, ligados a um `transferencia_id` comum.

O estado do trânsito é uma propriedade da `transferencia`, não um terceiro stock paralelo.

### 2.4.4 `movimento_dependencias`

Tabela auxiliar para registar dependências entre eventos, por exemplo:

- ajuste depende de contagem
- reversão depende do movimento original
- correção depende da sessão de inventário

Não deve substituir a relação de integridade principal em `movimentos_estoque`.

## 2.5 Estrutura física sugerida

### Entidades principais

- `estabelecimentos`
- `armazens`
- `sectores`
- `localizacoes`
- `categorias`
- `dimensoes`
- `unidades_medida`
- `produtos`
- `apresentacoes_produto`
- `conversoes_produto`
- `lotes_produto`
- `usuarios`
- `perfis`
- `permissoes`
- `usuario_permissoes`
- `estoque_inicial_sessao`
- `estoque_inicial_item`
- `movimentos_estoque`
- `movimento_linhas`
- `transferencias_estoque`
- `transferencia_etapas`
- `movimento_dependencias`
- `inventario_sessao`
- `inventario_contagem`
- `inventario_divergencia`
- `ajustes_estoque`
- `revertes_movimento`
- `auditoria_eventos`
- `backup_metadados`
- `offline_eventos`

## 2.6 Regras de design

### Design lógico recomendado

- todos os movimentos usam a unidade-base normalizada internamente
- cada cabeçalho de movimento guarda o snapshot da apresentação e do factor usados
- cada linha guarda detalhe adicional, sem duplicar a identidade do movimento
- o saldo deve ser calculado por agregação do histórico e nunca escrito como fonte primária
- registos históricos nunca devem ser apagados por operações normais

### Decisão de identidade

- usar `INTEGER PRIMARY KEY AUTOINCREMENT` para IDs locais
- usar `TEXT` para UUIDs externos de integração ou sincronização
- usar `external_id` para pedidos offline ou reprocessamento futuro

### Tipos recomendados por categoria

- IDs: `INTEGER PRIMARY KEY AUTOINCREMENT`
- UUIDs: `TEXT`
- datas: `TEXT` ISO-8601 ou `INTEGER` epoch em ms
- quantidades: `INTEGER` escalado em unidade-base
- textos curtos: `TEXT`
- textos longos: `TEXT`
- flags booleanas: `INTEGER NOT NULL DEFAULT 0`
- valores monetários: manter fora do núcleo da V1.0

## 2.7 Estados e ciclo de vida

### Estados recomendados em entidades críticas

- `rascunho`, `confirmado`, `cancelado`, `pendente_revisao`, `fechado`, `reaberto`, `revertido`, `ajustado`, `em_transito`, `recebido`

Esses estados devem ser usados por:

- `movimentos_estoque`
- `transferencias_estoque`
- `inventario_sessao`
- `inventario_divergencia`
- `ajustes_estoque`
- `revertes_movimento`

## 2.8 Proposta de nomenclatura

Os nomes acima são conceitos físicos de referência. O objetivo é manter consistência sem impor nomes finais de `Entity` ou DAO, que devem ser definidos na implementação final.

A padronização recomendada:

- minúsculas e underscore
- nomes separados por responsabilidades (catálogo, operação, auditoria, sincronização)
- ausência de duplicação de identidade entre cabeçalho e detalhe
