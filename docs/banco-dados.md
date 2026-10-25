# Banco de dados — modelo global proposto e estado da APK 0.1

**Estado do modelo global:** proposta documental; arquitetura-base aprovada pelo proprietário em 2026-10-25. O esquema global da V1.0 ainda precisa de modelagem e revisão antes de ser considerado fechado.  
**Estado de implementação parcial:** na branch `feat/fase-02-categorias`, `AppDatabase` usa Room sobre SQLite, está na versão 3 e declara entidades de autenticação, categorias e setores, com migrações 1→2 e 2→3. Isto não significa que todas as entidades listadas abaixo existam no código.  
**Nome da base local configurada:** `daboa_kamba_estoques.db` (referência confirmada no código desta branch).  
**Âmbito:** as entidades e invariantes seguintes são propostas para o modelo global, não um inventário exaustivo do esquema físico atual.

## Entidades candidatas
- `usuarios`, `papeis` / permissões e sessões (definir política).
- `categorias`, `setores`, `produtos`.
- `lotes` e informações de fabricação/validade por produto.
- `estoques_iniciais` com produto, setor, quantidade, data e responsável.
- `movimentacoes` com tipo, produto, setor, quantidade, instante, motivo, responsável e referência.
- `transferencias` com origem, destino, produto, quantidade e ligação às movimentações.
- `inventarios`, `inventario_itens`.
- `conferencias`, `conferencia_itens`.
- `ajustes` autorizados e rastreáveis.
- `auditoria` com ator, ação, entidade/referência e instante.
- Metadados de versão, configurações e backup conforme desenho final.

## Invariantes
1. Quantidade nunca deve ser interpretada sem produto, unidade e setor; lote quando aplicável.
2. Transferência é uma única operação transacional: subtrai na origem e soma no destino; o total global mantém-se.
3. Movimentações não devem ser apagadas silenciosamente; reversões/correções exigem trilho de auditoria.
4. Conferência/inventário comparam quantidades, não executam ajuste automático.
5. Evitar dupla contagem entre saídas, perdas, extravios e desperdícios.
6. Integridade referencial, validação de quantidades e versionamento de esquema.
7. Operações de backup e restauração devem considerar transações pendentes e integridade.

## Questões a decidir antes de criar tabelas
- UI/ponte nativa e biblioteca de acesso SQLite.
- Tipos e precisão de quantidades e unidades de medida.
- **Preços:** decidir primeiro se pertencem ao âmbito funcional da V1.0; só depois definir tipos e precisão, caso sejam aprovados.
- Saldos por setor e por lote; critérios de FEFO e expiração.
- Política base de saldo negativo já selecionada; alinhar permissões, alerta e regras de cancelamentos/reversões/ajustes ainda pendentes.
- Papéis, autorização e política de recuperação de credenciais.
- Aplicação no modelo do corte temporal, movimentos posteriores, versões submetidas e fecho/reabertura da conferência, conforme a política funcional que vier a ser aprovada.
- Estrutura de índices, migrações e estratégia de backup.

**Não guardar a base de dados operacional no repositório.** O documento não autoriza a criação física do esquema.

## Nota de modelagem pendente — unidades e precisão
A modelagem futura deverá representar quantidade e unidade de forma inequívoca e suportar cálculo decimal exato. A política funcional proposta aceita inteiros para itens contáveis e até três casas decimais para unidades mensuráveis; precisão superior deve ser rejeitada sem arredondamento silencioso. Conversões exigem configuração explícita por produto. **Esta nota não seleciona tipo SQL, tipo de coluna, estratégia de armazenamento, Room, SQLite ou migração.** Essas decisões permanecem para a etapa de arquitetura/modelagem aprovada. Ver [política de unidades e precisão](politica-unidades-e-precisao.md).


## Modelo do cadastro mestre — atualização 2026-10-25

O modelo do produto contém identificador, nome e nome normalizado, código opcional e código normalizado, categoria obrigatória, unidade-base, tipo de quantidade (contável/mensurável), estado ativo e timestamps UTC. O código, quando fornecido, é único após normalização. O produto referencia uma categoria existente; categoria desativada não pode ser usada para novos produtos. Produtos não registam saldo nesta fase e o cadastro não cria movimentos de stock.

A unidade-base para artigos contáveis é `un`; para artigos mensuráveis, a seleção inicial é `kg`, `g`, `L`, `mL` ou `m`. Esta seleção segue a política funcional registada, sem implementar conversões nem quantidades de movimentos nesta fase. A migração proposta é Room v3→v4, com tabela `stock_products` e índices de categoria, nome normalizado e código normalizado. A execução/validação da migração deve ser confirmada pelo CI antes de considerar a implementação aprovada.

## Reconciliação com o código atual — 2026-10-25

**Regra de leitura:** este documento separa a proposta de modelo global, ainda não aprovada, da implementação parcial existente e das funcionalidades que não estão confirmadas no código.

- **Base de dados:** na branch `feat/fase-02-categorias`, `AppDatabase` utiliza Room sobre SQLite, está na versão 3 e declara entidades de autenticação, categorias e setores. O nome configurado para a base local é `daboa_kamba_estoques.db`.
- **Migração 1→2:** `MIGRATION_1_2` cria `stock_categories`, com `id`, `name`, `name_normalized`, `is_active`, `created_at_utc_millis` e `updated_at_utc_millis`, e o índice único `index_stock_categories_name_normalized` sobre `name_normalized`.
- **Migração 2→3:** `MIGRATION_2_3` cria `stock_sectors` com as mesmas colunas e o índice único `index_stock_sectors_name_normalized` sobre `name_normalized`.
- **Categorias:** existem entidade, DAO e repositório, com testes instrumentados para validação de nomes, duplicados, renomeação e desativação lógica.
- **Setores:** existem entidade, DAO e repositório, com testes instrumentados para validação de nomes, duplicados, renomeação, desativação lógica e pesquisa normalizada. O teste de migração v2→v3 está em `SectorRepositoryInstrumentedTest.kt`; verifica a preservação de uma categoria existente e a criação da tabela e do índice de setores. O teste de categorias não deve ser descrito como teste de migração.
- **Execução de CI:** o workflow `Android foundation build`, execução `40167270907`, terminou com conclusão `success`. Esta conclusão do workflow não substitui a leitura dos resultados individuais nem prova que os artefactos foram disponibilizados para descarga.
- **Modelo global V1.0:** continua por definir e aprovar. Não inferir que produtos, movimentações, lotes, inventário, conferência, relatórios ou backup/restauro completos estejam implementados.
- Não incluir bases de dados operacionais reais no repositório.

Este documento continua a ser **proposta para o modelo global V1.0, com persistência parcial implementada na APK 0.1/Fase 2**. As entidades futuras permanecem conceptuais. Esta reconciliação regista o estado parcial. A arquitetura-base foi aprovada pelo proprietário em 2026-10-25; o modelo físico global e os módulos futuros continuam sujeitos aos respetivos gates.

