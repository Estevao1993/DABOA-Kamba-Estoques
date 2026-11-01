# 07. Room, SQLite e estratégia de migrações

## 7.1 Estrutura de AppDatabase

A futura estrutura da base em Room deve seguir esta organização:

- `AppDatabase` com entidades agrupadas por domínio
- `version = X` a definir na implementação final
- `exportSchema = true` em ambiente de desenvolvimento

## 7.2 Organização recomendada por domínio

- `data/entity/`
- `data/dao/`
- `data/converter/`
- `data/migration/`
- `data/repository/`
- `data/typeconverter/`

## 7.3 Entidades e DAOs recomendados

- `EstabelecimentoDao`
- `ArmazemDao`
- `SectorDao`
- `LocalizacaoDao`
- `CategoriaDao`
- `ProdutoDao`
- `ApresentacaoDao`
- `ConversaoDao`
- `LoteDao`
- `UsuarioDao`
- `PerfilDao`
- `PermissaoDao`
- `UsuarioPermissaoDao`
- `EstoqueInicialSessaoDao`
- `EstoqueInicialItemDao`
- `MovimentoEstoqueDao`
- `MovimentoLinhaDao`
- `TransferenciaDao`
- `TransferenciaEtapaDao`
- `MovimentoDependenciaDao`
- `InventarioSessaoDao`
- `InventarioContagemDao`
- `InventarioDivergenciaDao`
- `AjusteEstoqueDao`
- `ReversaoMovimentoDao`
- `AuditoriaDao`
- `BackupDao`
- `OfflineEventDao`

## 7.4 Estrutura das relações em Room

- `@Entity` para as tabelas do livro de stock e catálogo
- `@Relation` apenas em queries de leitura ou união de dados
- `@ForeignKey` em todas as tabelas com relacionamento
- `@Index` em campos de pesquisa, filtro, ordenação e chave estrangeira
- nenhuma tabela deve duplicar a fonte de verdade de stock

### Unicidade NULL-safe de linhas de movimento

- A identidade lógica única de `movimento_linhas` é `(movimento_id, produto_id, lote_id, localizacao_origem_id, localizacao_destino_id, apresentacao_id, conversao_id)`.
- Não declarar esta identidade apenas como índice/constraint `UNIQUE`: no SQLite, duas linhas com NULL numa ou mais colunas dessa combinação não são consideradas duplicadas por uma constraint UNIQUE.
- Criar `TR_MOVIMENTO_LINHAS_UNICA_BI` como trigger `BEFORE INSERT` e `TR_MOVIMENTO_LINHAS_UNICA_BU` como trigger `BEFORE UPDATE OF` todas as sete colunas de identidade.
- A condição `WHEN EXISTS` deve comparar cada componente com `IS`, por exemplo `existente.lote_id IS NEW.lote_id`, para que NULL corresponda a NULL. Comparar todos os sete componentes.
- O trigger de UPDATE deve acrescentar `existente.id <> NEW.id` para não comparar a linha consigo própria.
- Se existir correspondência, executar `SELECT RAISE(ABORT, 'movimento_linha_duplicada')`.
- Criar os dois triggers em `RoomDatabase.Callback.onCreate` e em cada `Migration` que crie ou reconstrua `movimento_linhas`; manter SQL idêntico e versionado. As migrações devem detectar e resolver duplicados históricos antes de instalar os triggers, sem apagar ou agregar silenciosamente dados.
- Testar INSERT duplicado e UPDATE que colida com outra linha, incluindo NULL/NULL e NULL em cada campo anulável; testar também linhas distintas apenas por apresentação/conversão e confirmar que são aceites.

### Ciclo de vida e integridade entre cabeçalho e linhas de movimento

- `MovimentoEstoqueEntity.estado` deve usar `DEFAULT 'rascunho'`; a aplicação não deve criar cabeçalhos confirmados directamente.
- Criar trigger `TR_MOVIMENTOS_SEM_CONFIRMACAO_BI` (`BEFORE INSERT`) para rejeitar `NEW.estado = 'confirmado'`, com `RAISE(ABORT, 'movimento_deve_iniciar_rascunho')`.
- Criar trigger `TR_MOVIMENTOS_EXIGIR_LINHA_BU` (`BEFORE UPDATE OF estado`) para rejeitar a transição de qualquer estado diferente de `confirmado` para `confirmado` quando `NOT EXISTS (SELECT 1 FROM movimento_linhas WHERE movimento_id = OLD.id)`, com `RAISE(ABORT, 'movimento_sem_linhas')`.
- Criar triggers `BEFORE INSERT`, `BEFORE UPDATE` e `BEFORE DELETE` em `movimento_linhas` para permitir mutações apenas quando o movimento pai está em `rascunho`; no UPDATE, validar o estado dos pais identificados por `OLD.movimento_id` e `NEW.movimento_id`. Abortar com `RAISE(ABORT, 'movimento_fechado')` se qualquer pai não estiver em `rascunho` ou não existir.
- Um cabeçalho sem linhas pode continuar em `rascunho` ou ser cancelado; não pode ser confirmado nem contribuir para qualquer saldo. A aplicação só contabiliza movimentos confirmados.
- Inserção do cabeçalho, inserção de uma ou mais linhas, validações finais e confirmação devem integrar uma única transacção SQLite/Room; actualizar o cabeçalho para `confirmado` por último. Se qualquer validação falhar, fazer rollback de toda a operação.
- Criar estes triggers em `RoomDatabase.Callback.onCreate` e em cada `Migration` aplicável, com SQL versionado e consistente; antes de instalar em bases existentes, identificar cabeçalhos já confirmados sem linhas e colocá-los em revisão/correcção explícita, sem inventar linhas nem alterar silenciosamente o histórico.
- Testar: INSERT directo de cabeçalho confirmado (rejeitado); rascunho sem linhas (aceite); confirmação sem linhas (rejeitada); confirmação com uma ou várias linhas (aceite); INSERT/UPDATE/DELETE de linha após confirmação (rejeitado); edição de linhas em rascunho (aceite); cancelamento de rascunho sem linhas (aceite); rollback quando a confirmação falha.

### Coerência entre tipo de movimento e localizações

- Como `tipo_movimento` está em `movimentos_estoque` e as localizações estão em `movimento_linhas`, impor a matriz por triggers SQLite, não por `CHECK` local.
- Criar triggers `BEFORE INSERT` e `BEFORE UPDATE OF movimento_id, localizacao_origem_id, localizacao_destino_id` em `movimento_linhas`; consultar o cabeçalho e validar:
  - `entrada`, `transferencia_entrada`, `ajuste_pos`, `saldo_inicial`: origem NULL e destino preenchido.
  - `saida`, `transferencia_saida`, `perda`, `desperdicio`, `ajuste_neg`: origem preenchida e destino NULL.
  - `reversao`: localização da linha compensatória deve inverter a linha original vinculada.
  - `inventario`: não aceitar confirmação de novos movimentos com impacto no saldo; contagem fica nas tabelas próprias de inventário.
- Abortar combinação incompatível com `RAISE(ABORT, 'localizacoes_incompativeis_com_movimento')`. A validação de existência/estado activo e escopo da localização deve ocorrer na mesma transacção de confirmação; a regra de domínio também deve validar armazém/estabelecimento.
- Criar trigger `BEFORE UPDATE OF estado` em `movimentos_estoque` para bloquear confirmação de `inventario` e para executar as validações específicas de transferência/reversão antes da confirmação.
- Para `transferencia_entrada`, validar que o cabeçalho é o `movimento_entrada_id` do agregado `transferencias_estoque`, que o outro cabeçalho é o `movimento_saida_id`, que ambos têm os tipos esperados e o mesmo `transferencia_id`, e que a saída está confirmada. Comparar linhas de saída/entrada por produto, lote NULL-safe, quantidade-base e apresentação/conversão; exigir quantidades agregadas iguais e localização de destino diferente da origem. Se houver divergência, rejeitar a recepção e encaminhar para tratamento explícito.
- Para `reversao`, validar relação 1:1 em `revertes_movimento`, estado confirmado do original e mapa completo em `reversao_linhas`: mesmo produto, lote NULL-safe, quantidade-base/texto, apresentação/conversão/snapshot e origem/destino invertidos. A confirmação exige correspondência individual de todas as linhas; a tabela `reversao_linhas` e as suas FKs compostas estão definidas na secção 7.14. Reversão parcial não é permitida na V1.0.
- Criar estes triggers em `RoomDatabase.Callback.onCreate` e em cada `Migration` aplicável, mantendo SQL idêntico e versionado. Antes da instalação em bases existentes, identificar combinações inválidas e encaminhá-las para revisão explícita; não corrigir localizações automaticamente.

### Integridade composta de produto, apresentação e conversão

- `ApresentacaoProdutoEntity` deve declarar índice UNIQUE `(produto_id, id)`, além da FK simples de `produto_id` para `produtos.id`.
- `ConversaoProdutoEntity` deve declarar índice UNIQUE `(produto_id, apresentacao_id, id)` e FK composta `produto_id, apresentacao_id` para `ApresentacaoProdutoEntity.produto_id, id`.
- `MovimentoLinhaEntity` deve declarar FK composta `produto_id, apresentacao_id` para `ApresentacaoProdutoEntity.produto_id, id` e FK composta `produto_id, apresentacao_id, conversao_id` para `ConversaoProdutoEntity.produto_id, apresentacao_id, id`.
- Em Room, declarar as colunas `parentColumns` e `childColumns` na mesma ordem exacta das chaves UNIQUE compostas do lado pai; usar `@Index(unique = true)` para cada chave candidata composta referenciada.
- Criar índices nas colunas filhas das FKs compostas: `(produto_id, apresentacao_id)` em `conversoes_produto` e `(produto_id, apresentacao_id)` e `(produto_id, apresentacao_id, conversao_id)` em `movimento_linhas`, evitando verificações dispendiosas.
- Room não oferece uma declaração de `CHECK` arbitrária directamente em `@Entity`; por isso, impor a regra do par NULL/não-NULL por dois triggers SQLite (`BEFORE INSERT` e `BEFORE UPDATE OF apresentacao_id, conversao_id`) que abortem a escrita quando apenas uma coluna estiver NULL. Criar os triggers no `RoomDatabase.Callback.onCreate` e em cada `Migration` aplicável, com SQL idêntico. NULL/NULL representa operação directa na unidade-base.
- O trigger deve usar `RAISE(ABORT, 'apresentacao_conversao_incompativeis')` quando `(NEW.apresentacao_id IS NULL) <> (NEW.conversao_id IS NULL)`.
- Não usar `CASCADE` para apagar produto, apresentação ou conversão com histórico referenciado; preservar histórico e bloquear a eliminação física (política RESTRICT/NO ACTION).
- A validação da entidade Room e do esquema SQLite deve confirmar que as chaves compostas são reconhecidas como parent keys UNIQUE válidas.

## 7.5 Representação decimal exacta em Room

- usar `Int` ou `Long` para quantidades em escala fixa
- nunca usar `Float` ou `Double` em entidades relacionadas a stock
- usar `TypeConverter` para serializar valores fora do núcleo, quando necessário
- em valores de domínio real, a lógica de conversão deve permanecer em camada de domínio

## 7.6 Estratégia de migrações

### Regra geral

- cada alteração de esquema deve ter uma `Migration` explícita
- qualquer alteração em tabela, coluna ou chave deve ser testada
- alterações que acrescentem chaves UNIQUE compostas ou FKs compostas exigem migração explícita, preservação dos registos existentes e validação de todas as referências antes da activação das constraints
- `fallbackToDestructiveMigration()` não deve ser usado em produção

### Regras esperadas

- declarar uma cadeia explícita e contínua de migrações entre cada versão de schema suportada; `Migration(1,2)` é apenas exemplo de sintaxe, não define a versão real nem substitui o inventário completo de versões;
- preservar colunas críticas, sobretudo snapshots de quantidade/conversão, FKs e referências históricas;
- não apagar colunas com dados históricos sem migração explícita;
- não usar `fallbackToDestructiveMigration()` nem qualquer fallback destrutivo em produção;
- antes de cada migração, diagnosticar órfãos, duplicados e relações inválidas; bloquear e colocar conflitos em revisão, sem inventar dados ou corrigir silenciosamente;
- validar contagens e invariantes antes/depois, executar `PRAGMA integrity_check` e `PRAGMA foreign_key_check`;
- reinstalar triggers e índices em `RoomDatabase.Callback.onCreate` e nas migrações aplicáveis, mantendo definições SQL versionadas e equivalentes;
- não activar constraints novas enquanto existirem conflitos históricos não resolvidos;
- guardar os schemas exportados de cada versão suportada no controlo de versão e rever o diff de schema em cada alteração.

## 7.7 Versionamento do esquema

- `version` do esquema deve ser incrementada em cada alteração de schema
- `exportSchema = true` deve ser usado para diffs de schema aprovados
- as migrações devem ser testadas antes da integração na app

## 7.8 Tratamento de dados históricos

- manter histórico de conversões e movimentos
- separar “estado atual” de “histórico lógico”
- não sobrepor registros antigos ao mudar factor de conversão ou ajustar divergência

## 7.9 Testes de migração

Os testes devem cobrir:

- abrir cada schema exportado de origem suportado e executar cada caminho de migração até à versão actual, sem saltos;
- usar `MigrationTestHelper`/testes instrumentados Room com a base SQLite real, e não apenas protótipos SQL em memória;
- inserir dados históricos representativos antes da migração e comparar contagens, IDs, relações, quantidades, lotes, sequências e snapshots antes/depois;
- validar `UNIQUE`, `CHECK`, FKs simples/compostas, índices parciais e triggers em `sqlite_master`;
- tentativa de inserir referências cruzadas entre produtos/estabelecimentos/armazéns diferentes, que deve falhar;
- executar `PRAGMA integrity_check` com resultado `ok` e `PRAGMA foreign_key_check` sem resultados;
- verificar rollback integral se a migração falhar ou encontrar conflitos que exigem revisão;
- verificar que nenhuma migração usa fallback destrutivo nem descarta dados;
- testar restauração de backup de cada versão suportada seguida da cadeia de migração correspondente;
- comparar o schema final real com o schema exportado pelo Room e corrigir divergências de triggers/índices que o export não represente.

## 7.10 Consultas críticas e desempenho

- índices em `produto_id`, `lote_id`, `data_operacao`, `estado`, `transferencia_id`
- paginação em listagens de eventos por data
- filtros por intervalo com `BETWEEN` sobre coluna indexada
- evitar leituras sem filtro em `movimentos_estoque`

## 7.11 Recomendação final

A base deve ser desenhada para manter a integridade do livro de movimentos e a compatibilidade de migração. O desenho físico proposto deve ser visto como uma proposta documental e não como implementação em código.


## 7.12 FKs compostas e triggers de escopo operacional

A implementação Room deverá reflectir exactamente as chaves candidatas e FKs compostas documentadas no dicionário e na secção 5.8. A ordem de childColumns e parentColumns deve ser idêntica à ordem da chave UNIQUE referenciada.

### Índices/chaves compostas requeridos

- armazens e categorias: UNIQUE (estabelecimento_id, id).
- sectores e localizacoes: UNIQUE (armazem_id, id).
- produtos: UNIQUE (estabelecimento_id, id).
- lotes_produto: UNIQUE (produto_id, id).
- FKs compostas para categoria/produto, localizações/sectores, sessões/armazéns/sectores e itens/lotes, conforme secções 3.33 e 5.8.
- Criar índices nas colunas filhas de cada FK composta para evitar scans nas operações de integridade.

### Triggers de propriedade

Criar triggers BEFORE INSERT e BEFORE UPDATE para movimento_linhas, estoque_inicial_item, inventario_contagem e transferencia_etapas, cobrindo as validações de produto-estabelecimento-localização, sessão-armazém-localização e cadeia armazém-sector-localização. Em rascunhos, validar propriedade e pertença sem exigir estado activo; na confirmação, validar novamente e exigir localizações activas na mesma transacção.

Os triggers devem ser instalados em RoomDatabase.Callback.onCreate e em cada Migration aplicável. Como triggers e algumas constraints podem não estar representados integralmente no schema exportado pelo Room, os testes instrumentados devem abrir a base real, consultar sqlite_master, executar casos válidos/inválidos e executar PRAGMA foreign_key_check.

### Transferências V1.0

Implementar triggers BEFORE INSERT/UPDATE em movimento_linhas que, quando o cabeçalho tiver transferencia_id, exijam NEW.produto_id = transferencias_estoque.produto_id. Na confirmação/recepção, validar o conjunto completo: um produto, um armazém de origem, um armazém de destino, armazéns distintos e do mesmo estabelecimento, total exacto e correspondência por lote/apresentação/conversão/snapshot. Transferência multi-produto ou entre estabelecimentos não deve ser aceite pelo esquema/serviços V1.0.

### Migração e dados históricos

Antes de activar FKs/triggers numa base existente, executar diagnóstico de órfãos e referências cruzadas: lotes associados a produto diferente, sector/localização de armazém diferente, sessão e armazém de estabelecimentos diferentes, itens/contagens fora do armazém da sessão, e linhas de movimento que cruzem estabelecimentos. Registos inválidos devem ser colocados em revisão com relatório explícito; nunca reatribuir IDs, trocar lotes ou localizações, nem corrigir silenciosamente.

As migrações devem validar contagens antes/depois, preservar os dados válidos, bloquear a migração se existirem conflitos não resolvidos e terminar com PRAGMA foreign_key_check sem resultados.


As chaves compostas de categoria/produto e sessão/sector também são obrigatórias: categorias UNIQUE (estabelecimento_id, id); FK produtos(estabelecimento_id, categoria_id) → categorias(estabelecimento_id, id); FK estoque_inicial_sessao(armazem_id, sector_id) → sectores(armazem_id, id). Para valores opcionais NULL, manter a semântica documentada e testar explicitamente os dois estados.


## 7.13 Triggers de unicidade NULL-safe

Implementar os triggers definidos na secção 3.34 em RoomDatabase.Callback.onCreate e em cada Migration que crie ou altere localizacoes, estoque_inicial_item ou inventario_contagem:

- TR_LOCALIZACOES_UNICA_BI e TR_LOCALIZACOES_UNICA_BU.
- TR_ESTOQUE_INICIAL_ITEM_UNICO_BI e TR_ESTOQUE_INICIAL_ITEM_UNICO_BU.
- TR_INVENTARIO_CONTAGEM_UNICA_BI e TR_INVENTARIO_CONTAGEM_UNICA_BU.

Os triggers devem comparar todas as colunas de identidade, usando IS nas colunas anuláveis. Os UPDATE devem excluir a própria linha. Antes da instalação em bases existentes, localizar grupos duplicados com a mesma identidade NULL-safe e encaminhar cada conflito para revisão explícita; não somar quantidades, apagar linhas ou escolher um registo automaticamente.

Os testes instrumentados devem validar INSERT e UPDATE em todas as combinações NULL permitidas, além de provar que identidades distintas continuam aceites.


Acrescentar TR_USUARIO_PERMISSOES_UNICA_BI e TR_USUARIO_PERMISSOES_UNICA_BU à instalação de triggers em onCreate e às migrações que criem/alterem usuario_permissoes. Antes de instalar, identificar duplicados NULL-safe e encaminhar para revisão, sem apagar atribuições automaticamente.


## 7.14 Implementação Room de correspondência e reversão

- `MovimentoLinhaEntity` declara `Index(value = ["movimento_id", "id"], unique = true)` para ser chave candidata das FKs compostas.
- `RevertesMovimentoEntity` declara índices UNIQUE individuais em `movimento_original_id` e `movimento_reversao_id`, além de UNIQUE `(id, movimento_original_id, movimento_reversao_id)`; `tipo_reversao` limitado a `total` na V1.0.
- Criar `ReversaoLinhaEntity` com FKs compostas para `revertes_movimento(id, movimento_original_id, movimento_reversao_id)` e para `movimento_linhas(movimento_id,id)` em ambos os lados. Índices UNIQUE em `linha_original_id` e `linha_reversao_id`.
- Triggers BEFORE INSERT/UPDATE em `reversao_linhas` verificam a pertença das linhas aos cabeçalhos relacionados, original confirmado, compensação em rascunho, mesmo `transferencia_id`, igualdade de produto/lote/quantidade/texto/apresentação/conversão/snapshot e inversão exacta das localizações.
- Trigger BEFORE UPDATE OF estado para confirmar uma reversão exige contagem de correspondências igual à contagem de linhas dos dois cabeçalhos; não pode existir linha sem par.
- Triggers congelam os mapas depois de o cabeçalho compensatório ser confirmado. A relação de cabeçalhos permite apenas a transição controlada `pendente` → `aprovada`; o seu conteúdo e DELETE ficam bloqueados após a confirmação. O cabeçalho original mantém `confirmado`; não usar `revertido` para excluir o evento do livro.
- Na confirmação de movimento normal, inserir relações `movimento_dependencias` de tipo `saldo` com todos os movimentos já confirmados que partilhem produto, lote NULL-safe e localização. A criação ocorre na mesma transacção e usa `INSERT ... SELECT ... WHERE EXISTS` para detectar qualquer intersecção entre linhas; uma relação por par de cabeçalhos é suficiente.
- A confirmação de reversão é bloqueada se existir dependência `saldo` activa do original. Ao aprovar, resolver as dependências em que o original era `movimento_dependente_id`.
- Para transferência, criar e validar as duas reversões no mesmo `RoomDatabase.withTransaction`; actualizar o agregado para `revertida` apenas depois de ambos os cabeçalhos estarem confirmados e os mapas completos. Trigger BEFORE UPDATE do estado do agregado valida os dois pares de cabeçalhos e mapas. A consulta de saldo inclui reversões de transferência apenas quando `transferencias_estoque.estado='revertida'`.
- Falha de qualquer validação ou de qualquer perna deve reverter todos os INSERT/UPDATE da operação. Não usar chamadas separadas fora da mesma transacção.
- Instalar os triggers em `RoomDatabase.Callback.onCreate` e nas migrações aplicáveis. Migrações devem detectar relações históricas ambíguas ou reversões já existentes sem mapa e encaminhar para revisão; nunca fabricar pares por ordem.


### Guarda de activação da reversão de transferência

O trigger BEFORE UPDATE de `transferencias_estoque.estado` para `revertida` deve rejeitar a alteração se não existirem exactamente duas relações totais aprovadas, uma para `movimento_saida_id` e outra para `movimento_entrada_id`; os dois cabeçalhos compensatórios têm de estar `confirmado`, `tipo_movimento='reversao'`, com `transferencia_id` igual ao agregado, e cada mapa tem de cobrir todas as linhas dos respectivos cabeçalhos original e compensatório. A consulta de saldo deve filtrar os movimentos compensatórios de transferência por `transferencias_estoque.estado='revertida'`, activando as duas pernas em conjunto.

- Criar triggers que impeçam UPDATE/DELETE de `reversao_linhas` depois de o cabeçalho compensatório estar confirmado. Em `revertes_movimento`, impedir UPDATE de campos de conteúdo e DELETE depois de o cabeçalho compensatório estar confirmado; permitir apenas a transição controlada `pendente` → `aprovada`, com cabeçalho confirmado e mapa completo; bloquear transições para `rejeitada` ou `cancelada` após confirmação. Após aprovação, bloquear qualquer UPDATE/DELETE.
- A criação de dependências `saldo` usa comparação NULL-safe do lote (`IS`) e a localização efectiva da linha; criar uma relação por par de cabeçalhos com pelo menos um balde comum. Não criar dependências `saldo` para movimentos `reversao`.
- Ao aprovar reversão normal, resolver apenas as arestas em que o original era `movimento_dependente_id`; não resolver dependências em que o original é a origem e tem movimentos posteriores activos.


## 7.15 Room: idempotência e fila offline

- Criar `DispositivoLocalEntity` com UUIDv4 persistente e `ultima_sequencia`; incrementar o contador e inserir `OfflineEventoEntity` na mesma transacção.
- `OfflineEventoEntity` declara UNIQUE em `external_id` e `(dispositivo_id, sequencia_local)`, FK para `DispositivoLocalEntity`, CHECKs de estado/versão/tentativas e índices de fila.
- `envelope_sha256` é calculado sobre envelope canónico UTF-8 (`external_id`, `dispositivo_id`, `sequencia_local`, `entidade`, `entidade_id`, `acao`, `payload_version`, `payload_json`, `source_clock`, `created_at`); não recalcular nem alterar envelope/hash em retries.
- Criar `OfflineEventoConflitoEntity` para colisão de `external_id` ou `(dispositivo_id, sequencia_local)` com envelope diferente; armazenar envelope recebido e motivo append-only.
- Repetição com mesma chave/hash retorna `resultado_entidade_id`/`resultado_json`; chave ou sequência repetida com hash diferente não executa domínio nem sobrescreve ack.
- Claim do worker: numa transacção, mudar `pendente` ou `processando` com lease expirada para `processando`, atribuir `lease_token` e `lease_expira_em`, incrementar tentativas. A finalização exige comparação do token actual; token antigo é rejeitado.
- Falha transitória: limpar lease e agendar `proxima_tentativa_em` com backoff; erro definitivo: `falhou`; colisão ou conflito de stock: `suspeito` para revisão.
- A alteração local de stock e a criação do evento devem ser atómicas. A sincronização remota, quando existir, precisa de chave idempotente persistida no servidor; a base Android actual não comprova serviço/backend remoto.
- `source_clock` é preservado para auditoria, mas não define ordem global. `sequencia_local` ordena apenas a instalação de origem e não é comparável a `sequencia_livro`.
- O worker não ultrapassa evento anterior do mesmo dispositivo; `falhou`/`suspeito` exige resolução explícita antes de processar sequência posterior.
- Triggers/serviços rejeitam `update`/`delete` de movimento confirmado; a acção `revert` só pode executar o fluxo `revertes_movimento` + `reversao_linhas`.
- Migrações devem detectar external_ids duplicados, sequência de dispositivo repetida, payload sem hash/versão e eventos em estado incompatível; não inventar hashes nem reprocessar automaticamente dados ambíguos.


## 7.16 Room: sequência local, corte temporal e inventário

- `MovimentoEstoqueEntity.sequenciaLivro: Long?` é NULL em rascunho; na confirmação, atribuir `MAX(sequencia_livro)+1` dentro da mesma transacção de escrita Room. Índice UNIQUE parcial `WHERE sequencia_livro IS NOT NULL`; bloquear UPDATE/DELETE após confirmação e qualquer alteração da sequência.
- `InventarioSessaoEntity` guarda `corteInicialSequencia` e `corteFinalSequencia`; abertura/fecho lêem o watermark no mesmo snapshot transaccional da mudança de estado.
- `InventarioContagemEntity` guarda `sequenciaContagem` e `contadoEm`. No acto de registo, ler watermark, calcular saldo esperado até ele e inserir snapshot/quantidade contada/diferença numa única transacção. Não calcular expected fora da transacção e gravar depois.
- Trigger valida `diferenca_escala = quantidade_contada_escala - quantidade_esperada_escala`, quantidade física >= 0, sequência dentro do intervalo da sessão e imutabilidade dos campos depois de `estado='valida'`.
- `InventarioDivergenciaEntity` declara UNIQUE(contagem_id), CHECK(delta <> 0), e triggers validam sessão igual à da contagem e delta igual ao da contagem.
- `AjustesEstoqueEntity` declara UNIQUE(movimento_id) e UNIQUE parcial(divergencia_id) quando não NULL; aprovação exige movimento confirmado, tipo compatível com sinal do delta, quantidade absoluta exacta, divergência ainda não resolvida e actor/autorização registados.
- A transacção de aplicação confirma o movimento `ajuste_pos`/`ajuste_neg`, altera ajuste para aprovado, divergência para resolvida e grava auditoria; qualquer falha faz rollback integral.
- O movimento de ajuste recebe a sua própria `sequencia_livro` posterior aos movimentos já confirmados; a query de saldo soma o evento delta no livro corrente, nunca troca o saldo pelo snapshot da contagem.
- Fecho da sessão captura `corte_final_sequencia` e rejeita estados pendentes. Sessão fechada, contagens validadas e ajustes aprovados são imutáveis; não implementar reabertura mutável na V1.0.
- `data_operacao`, `created_at` e `contado_em` são para apresentação/auditoria; não substituem sequência na ordenação contabilística local.
- Migrações que introduzam sequências não devem inventar ordem exacta a partir de timestamps empatados ou relógios de dispositivos. Para histórico legado, atribuir sequência determinística apenas quando a ordem puder ser comprovada; caso contrário, marcar a base/registos para reconciliação e não declarar corte histórico exacto.

- `AjustesEstoqueEntity` inclui `movimentoLinhaId` e FK composta `(movimentoId, movimentoLinhaId)` para `MovimentoLinhaEntity(movimentoId,id)`; índices UNIQUE em `movimentoId` e `movimentoLinhaId`, além de UNIQUE parcial/normal em `divergenciaId` quando não NULL.
- Trigger de aprovação de ajuste de inventário exige que o movimento tenha exactamente uma linha, a linha corresponda ao produto/lote/localização da contagem (lote com `IS`), a orientação da localização corresponda ao sinal, o tipo do cabeçalho seja `ajuste_pos`/`ajuste_neg` correcto e a quantidade seja `ABS(delta)`.


## 7.17 Room: obrigatoriedade de lote, validade e FEFO

- Trigger BEFORE UPDATE de `produtos.exige_lote` de 0 para 1 calcula o saldo por `produto_id` com `lote_id IS NULL`; se existir saldo positivo, rejeita a alteração até reconciliação explícita. A política aplica-se a novas confirmações, sem invalidar histórico anterior.
- Triggers de confirmação em `movimento_linhas`, `estoque_inicial_item` e `inventario_contagem` exigem `lote_id` quando `produtos.exige_lote=1`; reversão é excepção estrita, porque replica exactamente a linha histórica original.
- Validar formato ISO `YYYY-MM-DD` e `data_fabricacao <= data_validade` quando ambas preenchidas. Comparação lexical só é válida após validar formato exacto.
- No instante da confirmação, comparar `data_validade` com a data local capturada; se `data_validade < data_local_confirmacao`, o lote está vencido mesmo que `estado` ainda seja `ativo`. Em entrada/recepção, actualizar `ativo` para `vencido` na mesma transacção; nunca reactivar `bloqueado` ou `fechado`. A validade é inclusiva até ao fim do próprio dia.
- Lotes `vencido`, `bloqueado` ou `fechado` não podem ser usados em `saida`/`transferencia_saida` normal. Excepção autorizada apenas para vencido, com permissão, motivo e evento de auditoria. Perda/desperdício/ajustes positivos ou negativos/reversão podem registar efeitos em lotes não elegíveis para venda, mantendo-os indisponíveis para saída normal.
- FEFO é calculado sobre saldo positivo por produto/lote/localização de origem. Ordenação: `data_validade IS NULL` por último, `data_validade ASC`, primeira sequência positiva do livro ASC, `lote_id ASC`. Cada lote é uma linha independente; nunca agregar lotes diferentes numa única linha.
- A selecção manual fora do primeiro lote elegível requer permissão de override e motivo persistido/auditado. A consulta de sugestão não substitui validação de elegibilidade no trigger de confirmação.
- `quantidade_ativa_escala` é cache; actualizar atomicamente com o movimento e disponibilizar reconciliação contra o livro. Não usar a cache como única prova de saldo.
- A data local do dispositivo não é fonte temporal inviolável. Enquanto não existir serviço de tempo confiável, guardar o instante capturado e marcar anomalias de relógio para revisão; nunca reescrever silenciosamente a validade ou o histórico.

- Triggers impedem DELETE de `offline_eventos`; depois de `processado`, impedem alteração do estado, `processedAt` e `resultadoJson`. Em `offline_eventos_conflitos`, conteúdo recebido/motivo/identidade são imutáveis e DELETE é bloqueado; só estado de resolução, actor e instante podem mudar com auditoria.
- CHECKs garantem lease/token apenas em `processando` e `processedAt`/ack obrigatório em `processado`.


## 7.18 Room: backup e restauração

- A captura deve usar mecanismo SQLite consistente e compatível com WAL; não copiar isoladamente o ficheiro principal enquanto houver WAL activo.
- A camada Room deve suspender/bloquear operações de escrita durante o corte ou usar a API de backup SQLite que garanta snapshot consistente, documentando a estratégia escolhida e o comportamento de conexões abertas.
- Backup temporário só é promovido depois de fechado, calculado SHA-256 sobre os bytes finais, validado com `integrity_check`, `foreign_key_check` e verificação de versão/schema.
- Restauração é feita fora da base activa: staging, validação integral, cópia pré-restauração, fecho de instâncias Room, gestão coordenada de `-wal`/`-shm`, troca controlada, reabertura e verificação pós-troca.
- Se a troca ou reabertura falhar, recuperar a cópia pré-restauração; nunca combinar ficheiro principal e sidecars de gerações diferentes.
- Depois de restaurar, exigir autenticação nova e rever/revogar sessões/tokens locais conforme política de segurança aprovada; não ressuscitar credenciais ou permissões obsoletas sem decisão explícita.
- Os testes devem cobrir WAL activo, crash/interrupção, espaço cheio, ficheiro truncado/adulterado, chave/hash inválidos, versões antigas/futuras, falha no swap, rollback, restauro noutro dispositivo e reconciliação de eventos offline.
- A cifragem, gestão/recuperação de chaves e formato final do backup permanecem bloqueados para implementação até especificação de segurança própria pelo Coordenador Técnico; esta secção define requisitos, não escolhe serviço cloud nem presume sincronização.

## 7.19 Estado de implementação e aprovação

O texto deste documento é especificação documental. `version = X` é placeholder: a versão física final, schemas exportados, entidades Room, DAOs, cadeia de migrações e triggers executáveis só podem ser fixados após resolução das decisões pendentes e aprovação formal do modelo. Nenhuma migração real nem teste instrumentado é declarado como concluído nesta fase.


## 7.20 Baseline real observada nas branches de desenvolvimento

Na branch feat/fase-02-categorias, SHA 6b3e09e93baae00dad7c509f338121ff754ac1dc, foi observado AppDatabase Room versão 4, com cadeia MIGRATION_1_2, MIGRATION_2_3 e MIGRATION_3_4 e schema exportado app/schemas/com.daboa.kamba.estoques.data.local.AppDatabase/4.json. A mesma versão de AppDatabase e os principais ficheiros de produto foram encontrados com blobs idênticos na branch feat/fase-02-produtos-arquitetura. A branch feat/fase-02-setores observada permanece em Room v3.

Esta é evidência da fundação de autenticação/categorias/sectores/produtos, não da implementação do modelo físico global. O modelo candidato deverá evoluir de forma compatível a partir da versão 4 (a próxima versão de schema será definida apenas após aprovação), preservando dados e migrações existentes. Não assumir que o schema v4 exportado já contém entidades de movimentos, transferências, inventário, lotes, permissões com escopo ou backup/restauro globais. Nenhuma alteração de Room foi feita por este registo documental.


## 7.21 Identidade UUID e plano de evolução a partir do Room v4 — DEC-FIS-ID-01

- Todas as PKs/FKs das entidades de domínio do modelo global são TEXT UUID canónico; INTEGER fica reservado a quantidades escaladas, sequências, versões, timestamps, contadores e tamanhos.
- Preservar sem alteração os IDs TEXT existentes em auth_users, stock_categories, stock_sectors e stock_products. As tabelas auth_audit_events e auth_security_state também são preservadas.
- Mapeamento físico: utilizadores→auth_users; categorias→stock_categories; sectores→stock_sectors; produtos→stock_products. Novas entidades seguem os nomes físicos definidos no pacote de implementação, mantendo o dicionário lógico em português.
- Migração 4→5 (proposta): criar estabelecimento e armazém placeholder únicos para o catálogo legado; adicionar escopo a categorias/produtos e armazém aos sectores; criar localizações e unidades normalizadas; preservar IDs e mapear códigos de unidade suportados. Placeholders ficam marcados para revisão e bloqueiam movimentos até validação cadastral.
- Migração 5→6 (proposta): criar lotes, abertura inicial, livro de movimentos/linhas, transferência e custódia de trânsito; nenhuma quantidade ou movimento é inventado na migração, pois v4 não contém livro de stock.
- Migração 6→7 (proposta): criar inventário, permissões com escopo, aprovações, auditoria geral, manifesto de backup e estruturas offline locais.
- A cadeia final e os números de schema são fixados após aprovação formal do modelo. Cada passo tem schema exportado e MigrationTestHelper; não há fallback destrutivo.
- Se código de unidade legado for desconhecido, FK/código não puder ser mapeado ou houver duplicação que viole a nova integridade, a migração falha/quarentena e exige revisão; nunca elimina ou funde registos automaticamente.
