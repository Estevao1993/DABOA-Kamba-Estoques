# 08. Matriz de rastreabilidade

## 8.1 Estrutura da matriz

A matriz tem como objetivo ligar requisito, decisão, entidade, constraint e teste.

| Requisito | Decisão | Entidade | Campo / Constraint | Transação | Teste |
|---|---|---|---|---|---|
| operação offline V1.0 | uma instalação/base operacional num único dispositivo de cada vez; funções essenciais sem Internet; sem sync multi-dispositivo nesta versão; evolução futura exige protocolo próprio | App Android + Room/SQLite local + `offline_eventos` | identidade local da instalação, `external_id`, `envelope_sha256`, `dispositivo_id`, `sequencia_local` | operações locais e fila local | executar fluxos sem rede; garantir que sequências só ordenam eventos da instalação; não tratar exportação/backup como sincronização |
| unidade-base por produto | produto com uma unidade-base explícita | produtos | unidade_base_id | criação do produto | validar ausência de unidade-base |
| precisão máxima 3 casas decimais | escala inteira com precisão máxima 3 | produtos | precisao_decimal | validação de entrada | rejeitar 3,4567 |
| conversão explícita por apresentação | factor racional positivo, reduzido e versionado (unidades-base por unidade de apresentação) | conversoes_produto | fator_numerador + fator_denominador + versao | criação/uso de apresentação | divisão exacta na escala 1000; rejeitar resto, fracção não reduzida ou overflow |
| movimento confirmado imutável | histórico permanece e não é alterado; factor aplicado fica congelado no detalhe | movimento_linhas | quantidade_escala, fator_snapshot_numerador, fator_snapshot_denominador, conversao_id | confirmação/reversão | snapshot completo e imutável; edição após confirmação falha |
| transferência atómica | saída + entrada ligadas ao mesmo `transferencia_id`; um produto por agregado, vários lotes permitidos | transferencias_estoque + movimentos_estoque + movimento_linhas | produto_id, quantidade_escala, movimento_saida_id, movimento_entrada_id | despacho/recepção | rejeitar produto múltiplo, armazéns iguais ou estabelecimentos diferentes; comparar total e quantidade por lote |
| custódia de stock em trânsito | expedição debita origem e credita balde de trânsito; recepção confirmada debita trânsito e credita destino; sempre no mesmo estabelecimento/livro | transferencias_estoque + movimentos_estoque + movimento_linhas + representação física do balde a definir | transferencia_id, produto_id, lote_id, quantidade_escala, referências de origem/trânsito/destino | expedição e recepção em transacções atómicas distintas | reconciliar saldo em trânsito por produto/lote; não disponibilizar no destino antes da recepção; impedir saldo paralelo fora do livro |
| propriedade de categoria | categoria opcional pertence ao mesmo estabelecimento do produto | categorias + produtos | UNIQUE(estabelecimento_id,id) + FK composta (estabelecimento_id,categoria_id) | cadastro/edição de produto | rejeitar categoria de outro estabelecimento; aceitar categoria NULL |
| propriedade de lote | lote pertence ao mesmo produto usado no item, movimento ou contagem | lotes_produto + movimento_linhas + estoque_inicial_item + inventario_contagem | UNIQUE(produto_id,id) + FK composta (produto_id,lote_id) | gravação/edição | rejeitar lote de outro produto; aceitar lote NULL quando permitido |
| propriedade de localização | sector/localização pertencem ao armazém; produto e localização pertencem ao mesmo estabelecimento | armazens + sectores + localizacoes + produtos + movimento_linhas | UNIQUE e FKs compostas; triggers de escopo | criação/confirmacão | rejeitar sector de outro armazém, produto/localização de estabelecimentos diferentes e movimento multi-estabelecimento |
| sessão e armazém | sessão de abertura/inventário usa armazém do próprio estabelecimento e sector do próprio armazém | estoque_inicial_sessao + inventario_sessao | FKs compostas estabelecimento/armazém e armazém/sector | abertura/contagem | rejeitar armazém de outro estabelecimento, sector de outro armazém e localização fora do armazém da sessão |
| reversão compensatória | relação 1:1 entre cabeçalhos e correspondência 1:1 entre todas as linhas | revertes_movimento + reversao_linhas | movimento_original_id, movimento_reversao_id, linha_original_id, linha_reversao_id | reversão | rejeitar linhas sem par, duplicadas ou com dados/localizações divergentes; original continua no livro |
| idempotência | external_id único e referência externa única | movimentos_estoque + offline_eventos | external_id | repetição de pedido | segunda submissão não duplica |
| contagem separada do ajuste | contagem não altera saldo | inventario_contagem + ajustes_estoque | diferenca_escala | fecho de inventário | ajuste autoriza delta |
| auditoria | log do evento | auditoria_eventos | payload_json | qualquer ação crítica | evento registado |
| backup consistente | snapshot SQLite compatível com WAL, hash do ficheiro final e validação de integridade | backup_metadados + SQLite | sha256, versão/schema, tamanho e estado de validação | captura/exportação | WAL activo, hash, integrity_check e foreign_key_check |
| restauro seguro | staging, cópia pré-restauro, swap controlado e rollback | backup_metadados + Room/SQLite | hash, versão, integridade, cópia anterior e resultado | restauração | ficheiro inválido não substitui base; falha de swap recupera base anterior |
| migração preservadora | cadeia explícita por versão, sem fallback destrutivo | AppDatabase + Migration + schemas exportados | versão Room, FKs, índices e triggers | abertura/upgrade da base | MigrationTestHelper, integridade, contagens e snapshots antes/depois |
| custo/valorização de stock | não existe decisão nem entidade/campo de custo no modelo actual | fora do esquema actual | custo unitário, moeda, método de valorização e snapshot não definidos | eventual entrada/saída/relatório financeiro | só definir após decisão de escopo do Product Owner |

## 8.2 Casos por domínio

### 8.2.1 Unidades e conversões

- requisito: mesmo produto com diferentes apresentações
- entidade: `apresentacoes_produto`, `conversoes_produto`
- regra: factor exacto e versionado como `fator_numerador / fator_denominador`; conversão da quantidade escalada deve dividir sem resto e preservar o snapshot numérico no movimento

### 8.2.2 Estoque inicial

- requisito: abertura de stock sem duplicação
- entidade: `estoque_inicial_sessao`, `estoque_inicial_item`, `movimentos_estoque`
- regra: transação atómica e idempotência

### 8.2.3 Transferência

- requisito: origem/destino atómicos
- entidade: `transferencias_estoque`, `transferencia_etapas`, `movimentos_estoque`
- regra: mesma operação com duas pernas e um estado de trânsito; um único produto por agregado, vários lotes permitidos, armazéns distintos do mesmo estabelecimento; comparar totais e quantidades por lote

### 8.2.4 Inventário

- requisito: corte explícito e revisão
- entidade: `inventario_sessao`, `inventario_contagem`, `inventario_divergencia`
- regra: ajuste separado e ligado ao evento de contagem

## 8.3 Critério mínimo de rastreabilidade

Toda decisão funcional ou técnica deve responder a:

- requisito funcional
- entidade de persistência
- campo/constraint relevante
- transação em que se aplica
- teste correspondente

Se faltar um destes elementos, a decisão deve continuar a ser tratada como recomendação a validar.


## 8.4 Rastreabilidade das regras de propriedade e transferência V1.0

As decisões DEC-FIS-TRANSFER-01, DEC-FIS-TRANSFER-02 e DEC-FIS-SCOPE-03 estão detalhadas em 10-pendencias-decisoes-pendentes.md e ligadas às constraints das secções 3.33 e 5.8–5.10, aos fluxos da secção 6.15, às instruções Room da secção 7.12 e aos casos de teste das secções 9.5–9.6.


## 8.5 Rastreabilidade de unicidade NULL-safe

- localizações: identidade armazém/sector/código, com sector NULL-safe; triggers INSERT/UPDATE; testar duplicado no sector NULL e em sector preenchido.
- estoque inicial: identidade sessão/produto/lote/localização, com lote e localização NULL-safe; triggers INSERT/UPDATE; testar lote NULL, localização NULL e ambos NULL.
- inventário: identidade sessão/produto/lote/localização, com lote NULL-safe; triggers INSERT/UPDATE; testar duas contagens equivalentes sem lote.

- permissões: identidade utilizador/perfil/permissão, com perfil NULL-safe para atribuição directa; triggers INSERT/UPDATE; rejeitar atribuição directa repetida e permitir a mesma permissão em perfis diferentes.

| dependência de saldo | movimentos posteriores no mesmo produto/lote/localização bloqueiam reversão até serem compensados | movimento_dependencias | movimento_origem_id, movimento_dependente_id, tipo_relacao='saldo', estado | confirmação/reversão | criar arestas conservadoras; bloquear reversão com dependentes activos; resolver ao reverter o dependente |
| reversão de transferência | as duas pernas são compensadas como um único agregado | transferencias_estoque + revertes_movimento + reversao_linhas | transferencia_id e os dois pares de cabeçalho/linhas | reversão da transferência | não permitir uma perna isolada; só contar compensações quando agregado estiver revertida |

### 8.6 Rastreabilidade da reversão integral

- cabeçalho original e cabeçalho compensatório: relação 1:1; cada cabeçalho só participa uma vez.
- linhas: correspondência explícita 1:1; todos os atributos operacionais iguais, excepto origem/destino invertidos.
- reversão parcial e segunda reversão do mesmo original: rejeitadas na V1.0.
- dependências de saldo: qualquer movimento posterior no mesmo balde produto/lote/localização bloqueia a reversão até ser compensado.
- transferência: duas pernas revertidas em conjunto; o estado `revertida` é a barreira de activação das duas compensações no saldo.

| corte temporal de inventário | saldo esperado congelado no instante de cada contagem | movimentos_estoque + inventario_sessao + inventario_contagem | sequencia_livro, corte_inicial_sequencia, sequencia_contagem, quantidade_esperada_escala | abertura/registo/fecho | movimentos posteriores não alteram o snapshot; ordem não depende do relógio |
| ajuste por delta | diferença física é aplicada ao saldo corrente sem apagar movimentos posteriores | inventario_contagem + inventario_divergencia + ajustes_estoque + movimentos_estoque | diferenca_escala, movimento_id, divergencia_id, sequencia_livro | aprovação/confirmacão | delta exacto, tipo e sinal correctos, transacção atómica, sem substituição do saldo |

| lote obrigatório | produto com `exige_lote=1` exige lote nas novas operações | produtos + lotes_produto + movimento_linhas + estoque_inicial_item + inventario_contagem | exige_lote, lote_id | confirmação | rejeitar linha sem lote; não invalidar histórico; bloquear activação se houver saldo sem lote |
| validade e FEFO | lote vencido/bloqueado/fechado não sai normalmente; FEFO sugere menor validade | lotes_produto + movimentos_estoque | data_validade, estado, sequencia_livro | alocação/confirmação | ordenar FEFO/FIFO, exigir override auditado, permitir baixas/reversões históricas |

| idempotência do evento | repetição idêntica devolve ack; reutilização conflitante nunca reaplica efeitos | offline_eventos + offline_eventos_conflitos + dispositivos_local | external_id, envelope_sha256, dispositivo_id, sequencia_local | criação/claim/retry/ack | hash do envelope completo, conflito append-only, token de lease e ordem por dispositivo |


## 8.7 Rastreabilidade PO-03 a PO-05

| Requisito | Decisão | Entidade | Campo / Constraint | Transacção | Teste |
|---|---|---|---|---|---|
| abertura com localização | PO-03: quantidade positiva exige localização activa no armazém/sector da sessão | estoque_inicial_sessao + estoque_inicial_item + localizacoes + movimentos_estoque + movimento_linhas | localizacao_id NOT NULL; quantidade_escala > 0; FK de armazém/sector; vínculo 1:1 item→linha saldo_inicial | validar e confirmar sessão, itens, movimento, linhas e auditoria atomicamente | rejeitar localização NULL/inactiva/fora do armazém/sector; rejeitar zero/negativo; rejeitar sessão vazia; confirmar correspondência 1:1 e rollback integral |
| permissão com escopo | PO-04: actor + capacidade + escopo; negação explícita prevalece | usuarios + perfis + permissoes + usuario_permissoes + escopos de atribuição | actor/perfil/permissão activos; escopo estabelecimento/armazém/sector; precedência deny-overrides | revalidar autorização dentro da transacção antes de confirmar | negar actor inactivo, escopo alheio, ausência de concessão, conflito e concessão positiva contrariada por negação |
| separação de funções | PO-05: solicitante diferente do aprovador; aprovação vinculada ao payload | aprovacoes_operacao + auditoria_eventos + operação protegida | solicitante_id <> aprovador_id; payload_hash/versao; estado pendente sem efeito | solicitar → aprovar/rejeitar → revalidar payload → executar atomicamente | rejeitar autoaprovação; invalidar aprovação após alteração de payload; impedir efeito antes da aprovação; garantir rollback |
 

## 8.8 Saldo não negativo e validade de lotes

| Requisito | Decisão | Entidade | Campo / Constraint | Transacção | Teste |
|---|---|---|---|---|---|
| saldo nunca negativo | V1.0 rejeita qualquer débito que leve saldo abaixo de zero; ocorrência excedente fica como incidente sem efeito no livro | movimentos_estoque + movimento_linhas + auditoria_eventos | saldo canónico por produto/lote/localização; validação dentro da transacção | confirmar débito | débito exactamente até zero passa; débito 1 unidade escalada acima falha sem cabeçalho/linha/sequência parcial; incidente não altera saldo |
| lote vencido sem override | V1.0 bloqueia saída/transferência de lote vencido; override genérico não existe | lotes_produto + movimento_linhas | data_validade inclusiva; data local de confirmação; estado elegível | alocação/confirmação | bloquear vencido no dia seguinte; permitir até ao fim da data; override manual vencido falha |
 

## 8.9 Custódia de trânsito

| Requisito | Decisão | Entidade | Campo / Constraint | Transacção | Teste |
|---|---|---|---|---|---|
| stock em trânsito no mesmo livro | DEC-FIS-TRANSIT-03: armazém de sistema por estabelecimento e localização exclusiva por transferência | armazens + localizacoes + transferencias_estoque + movimentos_estoque + movimento_linhas | tipo_armazem=transito_sistema; tipo_localizacao=transito_transferencia; localizacao_transito_id UNIQUE; pernas vinculadas por transferencia_id | criar custódia; expedir; receber integralmente; resolver divergência | impedir armazém duplicado; impedir localização reutilizada/manual; expedição credita trânsito; recepção debita mesma localização; divergência não credita destino; recepção parcial rejeitada |
 

## 8.10 Auditoria e aprovações

| Requisito | Decisão | Entidade | Campo / Constraint | Transacção | Teste |
|---|---|---|---|---|---|
| auditoria completa e append-only | DEC-FIS-AUDIT-01: actor, acção, resultado, escopo, motivo, correlação e snapshots mínimos; sem UPDATE/DELETE | auditoria_eventos + aprovacoes_operacao | actor_type/usuario_id/origem_tecnica; resultado; correlation_id; before_json/after_json; FK aprovacao_id; triggers imutabilidade | gravar evento junto do efeito; journal de fases no restauro | rejeitar UPDATE/DELETE; actor inactivo; sistema sem origem; motivo em falta; falha audit provoca rollback; correlação liga pedido/aprovação/execução |
 

## 8.11 Backup e restauro

| Requisito | Decisão | Entidade | Campo / Constraint | Transacção | Teste |
|---|---|---|---|---|---|
| backup/restauro verificável | PO-09/PO-10: SAF + cópia local, manifesto versionado, hash, staging e cópia pré-restauro; cifragem bloqueada | backup_metadados + auditoria_eventos | formato_versao, schema_versao, app_versao, instalacao_id, tamanho_bytes, corte, SHA-256, backup_pre_restauro_id, estado | criar snapshot consistente; validar; staging; swap; rollback | WAL activo; hash/tamanho/versão inválidos; integrity_check/FK falham; swap falha; recuperar cópia anterior; não apagar última cópia válida |


| Requisito | Decisão | Entidade | Campo / Constraint | Transacção | Teste |
|---|---|---|---|---|---|
| segunda aprovação independente | PO-05: solicitante ≠ aprovador; payload congelado e hash/versionado; sem autoaprovação | aprovacoes_operacao + auditoria_eventos | solicitante_id, aprovador_id, payload_sha256, payload_versao, estado, correlation_id, operacao_id | revalidar aprovação e executar efeito/auditoria atomicamente | autoaprovação, actor inactivo, hash alterado, estado inválido, entidade fora da allowlist, falha audit → rollback |


| Requisito | Decisão | Entidade | Campo / Constraint | Transacção | Teste |
|---|---|---|---|---|---|
| divergência e rejeição de transferência | V1.0: sem recepção parcial; recontagem integral exacta ou devolução integral; falta/sobra não reconciliada mantém custódia | transferencias_estoque, transferencia_etapas, transferencia_divergencias, transferencia_divergencia_itens, revertes_movimento | estados em_divergencia/devolucao_pendente/rejeitada; uma divergência aberta; linhas por lote; movimento_devolucao_id UNIQUE; etapas append-only | abrir divergência sem efeito de stock; recontar; receber integralmente ou devolver integralmente com reversão | mismatch por lote bloqueia entrada; recontagem exacta permite recepção; devolução total compensa saída; falha faz rollback; divergência aberta impede cancelamento/recepção |
