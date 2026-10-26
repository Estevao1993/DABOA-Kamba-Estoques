# Banco de dados — modelo global proposto e estado da APK 0.1

**Estado do modelo global:** proposta documental; arquitetura-base aprovada pelo proprietário em 2026-10-25. O esquema global da V1.0 ainda precisa de modelagem e revisão antes de ser considerado fechado.  
**Estado de implementação parcial nesta branch de produtos:** `AppDatabase` usa Room sobre SQLite, está na versão 4 e declara entidades de autenticação, categorias, setores e produtos, com migrações 1→2, 2→3 e 3→4. Isto não significa que todas as entidades candidatas listadas abaixo existam no código.  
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
- Modelagem física global, índices, migrações futuras e estratégia de backup; a tecnologia-base SQLite + Room já foi aprovada, mas cada esquema e migração continuam sujeitos a revisão e testes.
- Tipos e precisão de quantidades e unidades de medida.
- **Preços:** decidir primeiro se pertencem ao âmbito funcional da V1.0; só depois definir tipos e precisão, caso sejam aprovados.
- Saldos por setor e por lote; critérios de FEFO e expiração.
- Política base de saldo negativo já selecionada; alinhar permissões, alerta e regras de cancelamentos/reversões/ajustes ainda pendentes.
- Papéis, autorização e política de recuperação de credenciais.
- Aplicação no modelo do corte temporal, movimentos posteriores, versões submetidas e fecho/reabertura da conferência, conforme a política funcional que vier a ser aprovada.
- Estrutura de índices, migrações e estratégia de backup.

**Não guardar a base de dados operacional no repositório.** O documento não autoriza a criação física do esquema.

## Nota de modelagem pendente — unidades e precisão
A modelagem futura deverá representar quantidade e unidade de forma inequívoca e suportar cálculo decimal exato. A política funcional proposta aceita inteiros para itens contáveis e até três casas decimais para unidades mensuráveis; precisão superior deve ser rejeitada sem arredondamento silencioso. Conversões exigem configuração explícita por produto. **Esta nota não seleciona tipo SQL, tipo de coluna ou estratégia de armazenamento para quantidades.** SQLite + Room estão aprovados como tecnologia-base; o tipo físico, a precisão, as conversões e as migrações específicas continuam pendentes de modelagem. Ver [política de unidades e precisão](politica-unidades-e-precisao.md).


## Modelo do cadastro mestre — atualização 2026-10-25

O modelo do produto contém identificador, nome e nome normalizado, código opcional e código normalizado, categoria obrigatória, unidade-base, tipo de quantidade (contável/mensurável), estado ativo e timestamps UTC. O código, quando fornecido, é único após normalização. O produto referencia uma categoria existente; categoria desativada não pode ser usada para novos produtos. Produtos não registam saldo nesta fase e o cadastro não cria movimentos de stock.

A unidade-base para artigos contáveis é `un`; para artigos mensuráveis, a seleção inicial é `kg`, `g`, `L`, `mL` ou `m`. Esta seleção segue a política funcional registada, sem implementar conversões nem quantidades de movimentos nesta fase. A migração implementada nesta branch é Room v3→v4, com tabela `stock_products` e índices de categoria, nome normalizado e código normalizado. A execução #79 do workflow `Android foundation build`, no commit `72c536c438cc0253595905ec2f1e229b622c22be`, concluiu com sucesso; os registos mostram 19 testes instrumentados, sem falhas nem erros, e compilação da APK de debug bem-sucedida. A APK e os relatórios foram gerados, mas o GitHub recusou carregá-los por quota de armazenamento de artefactos. Esta evidência valida esse commit; não equivale à homologação funcional completa nem à disponibilização da APK para descarga.

## Reconciliação com o código atual — atualização 2026-10-25

**Regra de leitura:** a arquitetura-base foi aprovada pelo proprietário em 2026-10-25. Isso não fecha o esquema global V1.0 nem aprova automaticamente as capacidades futuras. Esta secção descreve a implementação observada na branch `feat/fase-02-produtos-arquitetura`, não apenas o estado histórico da branch de categorias.

- **Base de dados nesta branch:** `AppDatabase` utiliza Room sobre SQLite, versão 4, com entidades de autenticação, categorias, setores e produtos. O nome configurado para a base local é `daboa_kamba_estoques.db`.
- **Migração 1→2:** `MIGRATION_1_2` cria `stock_categories` e o índice único `index_stock_categories_name_normalized`.
- **Migração 2→3:** `MIGRATION_2_3` cria `stock_sectors` e o índice único `index_stock_sectors_name_normalized`.
- **Migração 3→4:** `MIGRATION_3_4` cria `stock_products` e os índices definidos para categoria, nome normalizado e código normalizado.
- **Categorias e setores:** existem entidades, DAOs e repositórios para gestão local, com testes instrumentados de validação, duplicados, pesquisa e desativação lógica. O teste de migração v2→v3 verifica a preservação de uma categoria existente e a criação da tabela e do índice de setores.
- **Produtos:** existem entidade, DAO, repositório, política de nomes/códigos e ecrã de gestão. O cadastro requer categoria ativa, valida código opcional único após normalização e não regista saldo nem movimentos de stock.
- **Validação de CI:** a execução #79 do workflow `Android foundation build`, no commit `72c536c438cc0253595905ec2f1e229b622c22be`, concluiu com sucesso. Os registos mostram 19 testes instrumentados, 0 falhas, 0 erros, além de testes unitários concluídos e compilação de debug bem-sucedida. O carregamento dos relatórios e da APK foi recusado porque a quota de armazenamento de artefactos estava atingida; portanto, a APK não ficou disponível para descarga através dessa execução.
- **Limites funcionais:** esta validação não significa que estejam implementados movimentos, saldos, lotes, validade, transferências, inventário, conferência, relatórios ou backup/restauro completos.
- **Estado global:** o modelo físico global da V1.0 permanece por modelar e rever. As entidades futuras nesta proposta são conceptuais até serem especificadas e aprovadas. Não incluir bases de dados operacionais reais no repositório.

A documentação distingue, assim, a **arquitetura-base aprovada**, a **persistência parcial implementada e validada nesta branch** e o **modelo físico global ainda pendente**. A conclusão do CI não equivale a homologação funcional completa nem a autorização para integrar o PR.


## Reconciliación documental — modelo conceptual A–D (2026-10-26)

O modelo de dados conceptual e as invariantes foram consolidados em [Fecho documental das decisões operacionais A–D](decisoes-operacionais-fecho-a-d.md). O contrato de abertura inicial usa sessão e linhas de carga, confirmadas atomicamente e ligadas a eventos de abertura; entradas posteriores são movimentos normais. O saldo não é editável no cadastro do produto: a fonte contabilística é o conjunto de eventos confirmados e válidos.

Esta consolidação **não fecha o esquema físico**. Nomes finais das tabelas, tipos de coluna, constraints, índices, migrações Room e eventual projeção/cache de saldo precisam de modelagem e validação próprias antes de implementação. O registo histórico desta página continua a descrever a implementação observada na branch indicada na respetiva secção; não deve ser interpretado como inventário do código atual de outra branch.
