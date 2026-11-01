# 02. Modelo físico global proposto

## 2.1 Premissas estruturais

A proposta parte dos seguintes princípios:

- o histórico de movimentos confirmados é a única fonte de verdade
- cada operação crítica deve ser transaccional
- cada movimento precisa de preservar snapshot do contexto que o criou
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
   - unidades de medida
   - dimensões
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
   - integrações e verificação de integridade

## 2.3 Estrutura física sugerida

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
- `usuarios_permissoes`
- `estoque_inicial_sessao`
- `estoque_inicial_item`
- `movimentos_estoque`
- `linhas_movimento`
- `transferencias_estoque`
- `transferencia_etapas`
- `inventario_sessao`
- `inventario_contagem`
- `inventario_divergencia`
- `ajustes_estoque`
- `revertes_movimento`
- `auditoria_eventos`
- `backup_metadados`
- `offline_eventos`

## 2.4 Regras de design

### Design lógico recomendado

- Todos os movimentos usam a unidade-base normalizada internamente.
- Cada linha de movimento guarda o snapshot de apresentação e factor usados.
- O saldo deve ser calculado por agregação do histórico, e não escrito como fonte primária.
- Cada entidade crítica contém `created_at`, `created_by`, `updated_at`, `updated_by` quando aplicável.
- Registros históricos nunca devem ser apagados por operações normais.

### Decisão de identidade

- usar `id` inteiro autoincrementado para entidades locais
- usar UUID externo para eventos offline e sincronização futura
- `external_id` para dados que possam ser reconciliados no futuro

### Precisão decimal

- Preferir `INTEGER` para contáveis
- Preferir `TEXT` com escala decimal ou `INTEGER` escalado para mensuráveis
- A recomendação prática para SQLite: armazenar quantidades em milésimos, em `INTEGER` quando possível, mantendo o valor em unidade-base escalada

Exemplo:

- 1,250 kg → armazenado como `1250` em unidade-base escalada por 1000
- 13 itens → `13`

A solução escalada evita `REAL` e mantém precisão exacta.

## 2.5 Tipos recomendados por categoria

- IDs: `INTEGER PRIMARY KEY AUTOINCREMENT`
- UUIDs: `TEXT` com `CHECK(length(uuid)=36)` ou equivalente
- datas: `TEXT` ISO-8601, ou `INTEGER` epoch em ms
- quantidades: `INTEGER` escalado em unidade-base
- textos curtos: `TEXT`
- textos longos: `TEXT`
- flags booleanas: `INTEGER NOT NULL DEFAULT 0`
- valores monetários: manter fora do núcleo da V1.0, em `INTEGER` escalado se vierem a ser introduzidos

## 2.6 Estados e ciclo de vida

### Estados recomendados em entidades críticas

- `rascunho`, `confirmado`, `cancelado`, `revertido`, `pendente_revisao`, `fechado`, `reaberto`, `ajustado`

Esses estados devem ser usados por entidades como:

- `movimentos_estoque`
- `transferencias_estoque`
- `inventario_sessao`
- `inventario_divergencia`
- `ajustes_estoque`

## 2.7 Proposta de nomenclatura

Os nomes acima podem ser implementados eventualmente em Room, mas o conceito físico é o que importa aqui. O objectivo da proposta é garantir coerência sem obrigar a nomes finais da implementação.

A nomenclatura recomenda:

- nomes em minúsculas e underscore
- relacionamento explícito entre entidades de operação e de revisão
- separação clara entre entidades de catálogo, operação e auditoria
