# 09. Plano de testes

## 9.1 Objectivo

Este plano tem como objetivo validar a integridade, a precisão, as transações e as migrações do modelo físico proposto, sem afirmar que os testes foram executados.

## 9.2 Testes por categoria

### 9.2.1 Integridade referencial

- criar produto sem unidade-base → falha
- remover categoria com produtos associados → rejeitado
- criar movimento com produto inexistente → falha
- criar lote sem produto → rejeitado

### 9.2.2 Quantidades e precisão

- produto contável com 3,5 → rejeitado
- produto mensurável com 1,250, precisão 3 → aceite
- produto mensurável com 1,2500, precisão 3 → rejeitado
- conversão de 1,250 em 3 casas decimais com factor fraccionário → rejeitado se exceder precisão

### 9.2.3 Conversões

- alterar factor em apresentação ativa cria nova versão
- movimento histórico mantém factor original
- conversão entre dimensões incompatíveis bloqueia operação

### 9.2.4 Movimentos duplicados

- duas submissões com o mesmo `external_id` produzem um único movimento
- mesma `referencia_externa` não duplica stock

### 9.2.5 Coerência entre tipo e localização

- entrada sem destino ou com origem preenchida → rejeitada
- saída sem origem ou com destino preenchido → rejeitada
- transferência de saída sem origem → rejeitada
- transferência de entrada sem destino → rejeitada
- perda/desperdício sem origem → rejeitada
- ajuste positivo sem destino ou ajuste negativo sem origem → rejeitado
- saldo inicial sem destino → rejeitado
- movimento inventario novo confirmado com impacto no saldo → rejeitado; contagem deve permanecer nas tabelas de inventário
- localização inactiva ou fora do escopo operacional → rejeitada
- alterar tipo do cabeçalho ou localização da linha para combinação incompatível → rejeitado

### 9.2.6 Transferências

- transferência com origem sem saldo suficiente falha
- saída e entrada ficam ligadas ao mesmo `transferencia_id`
- estado em_transito não cria um saldo paralelo
- falha na recepção mantém operação consistente
- entrada de transferência sem saída confirmada correspondente → rejeitada
- transferência com produto, lote ou quantidade divergente → recepção rejeitada e divergência registada
- origem igual ao destino → rejeitada
- cabeçalhos não correspondem aos IDs de saída/entrada do agregado → rejeitados

### 9.2.7 Reversões

- reversão total cria movimento compensatório válido
- reversão parcial por defeito rejeitada
- relação original → reversão guardada em `revertes_movimento`
- dependências relevantes ficam em `movimento_dependencias`
- reversão com produto/lote/quantidade divergente ou sem inversão exacta de localizações → rejeitada
- reversão sem correspondência 1:1 persistida em `reversao_linhas` → rejeitada

### 9.2.8 Estoque negativo

- qualquer débito que produza saldo negativo é rejeitado na V1.0, incluindo saída, transferência, perda, desperdício, ajuste negativo e reversão;
- não existe excepção de saldo negativo na V1.0; ocorrência física excedente é registada sem efeito no livro até investigação e reconciliação.

### 9.2.8A Concorrência de saldo e política não-negativa

- saldo disponível 10; duas saídas concorrentes de 7 para o mesmo balde → apenas uma confirma; a segunda relê o saldo sob transacção de escrita e é rejeitada;
- duas confirmações concorrentes de 6 e 4 sobre saldo 10 → ambas podem confirmar serialmente e saldo final é zero;
- tentativa de confirmar débito após leitura de saldo desactualizada → transacção revalida e rejeita se o saldo já foi consumido;
- saldo insuficiente não atribui sequência de livro, não confirma cabeçalho/linhas, não actualiza cache nem regista auditoria de sucesso;
- perda, desperdício ou ajuste negativo que produza saldo negativo → rejeitados em todos os casos V1.0;
- UI/ViewModel informar saldo suficiente não permite confirmar débito quando a verificação transaccional encontrar saldo insuficiente;
- falha após obtenção do lock, durante escrita de linhas ou antes da confirmação → rollback integral e nenhum saldo parcial.

### 9.2.8B Transferência em trânsito e conservação — baseline documental decidida, execução pendente

- após expedição, saldo deve permanecer na localização transitória exclusiva da transferência, sem disponibilidade na origem/destino;
- recepção integral debita a mesma localização transitória e credita destino exactamente uma vez;
- cancelamento antes da expedição não altera o livro; cancelamento depois da expedição é rejeitado;
- falha/repetição de expedição ou recepção não duplica efeitos;
- total por estabelecimento reconcilia localizações físicas e baldes transitórios sem duplicação;
- divergência bloqueia recepção e mantém custódia; recepção parcial é rejeitada na V1.0;
- estes são critérios de teste planeados; não constituem testes executados nem comportamento já implementado.

### 9.2.9 Lotes e validade

- lote vencido bloqueia saída/transferência normal na V1.0, sem override genérico
- lote obrigatório numa operação sem lote -> rejeitado
- movimentos com lotes diferentes não são misturados sem regra explícita; escolha manual fora de FEFO só entre lotes elegíveis e com permissão/motivo/auditoria

### 9.2.10 Inventário com corte temporal

- contagem sem ajuste não altera saldo
- corte inicial não é sobrescrito após fecho
- sessão fechada não pode ser reaberta para editar contagens ou ajustes; nova verificação exige nova sessão
- `aberta`/`em_contagem` são os únicos estados activos persistidos; `submetida`/`em_revisao` são derivados das contagens/divergências e não podem ser gravados em `inventario_sessao.estado`.
- tentativa de usar `reaberta` num novo fluxo V1.0, ou de alterar sessão `fechada`/`cancelada`, é rejeitada; nova conferência cria nova sessão.

### 9.2.11 Operações offline

- evento criado offline recebe UUID estável
- fila `offline_eventos` persiste em estado pendente
- ordem interna do evento é preservada e marcada como suspeita quando necessário

### 9.2.12 Concorrência

- duas entradas simultâneas do mesmo produto devem ser serializadas
- transação crítica não deixa saldo inconsistente

### 9.2.13 Migrações Room/SQLite

- executar cada caminho de migração entre todos os schemas de origem suportados e o schema final, sem saltos;
- usar `MigrationTestHelper` com os schemas exportados reais: Room v4 como origem e cada schema intermédio/final aprovado; testar explicitamente 4→5, 5→6 e 6→7 quando essa divisão for confirmada;
- preservar contagens, IDs, FKs, quantidades, lotes, sequências e snapshots históricos;
- validar constraints simples/compostas, índices parciais e triggers instalados em `sqlite_master`;
- `PRAGMA integrity_check` devolve `ok` e `PRAGMA foreign_key_check` não devolve linhas;
- duplicados, órfãos ou relações cruzadas legadas bloqueiam a migração e são encaminhados para revisão, sem reparação silenciosa;
- falha durante migração faz rollback integral e deixa a base de origem recuperável;
- schemas exportados Room correspondem ao schema efectivo, incluindo as estruturas que exigem criação manual;
- nenhuma versão de produção recorre a fallback destrutivo;
- restaurar backup de versão antiga e executar a cadeia de migração preserva o histórico.

### 9.2.14 Recuperação após falha, backup e restauro

- backup criado com WAL activo contém todas as transacções confirmadas até ao corte; não omite dados ainda presentes em WAL;
- backup não é marcado validado antes de fechar escrita e recalcular SHA-256 sobre bytes finais;
- ficheiro truncado, vazio, hash divergente ou formato inválido → rejeitado e base activa preservada;
- `PRAGMA integrity_check` diferente de `ok` → rejeitar cópia;
- qualquer resultado em `PRAGMA foreign_key_check` → rejeitar cópia;
- schema/versão incompatível ou migração indisponível → rejeitar antes da substituição;
- falha de escrita/cópia temporária → não promover ficheiro parcial nem substituir backup anterior;
- falha ao criar cópia pré-restauração → cancelar restauração;
- falha em staging ou durante validação → base activa permanece intacta;
- falha durante substituição, incluindo presença de `-wal`/`-shm` antigos → recuperar base anterior ou manter substituição não iniciada; nunca abrir combinação de ficheiros de gerações diferentes;
- falha após troca e antes da confirmação final → reabrir/verificar e executar rollback recuperável para cópia pré-restauração;
- restauração bem-sucedida preserva manifesto e regista actor/origem, hash, versão, instante e resultado;
- backup automático sem actor humano é identificado como execução de sistema, sem inventar utilizador;
- repetição de pedido de backup/restauro com mesma chave operacional não cria cópias/efeitos duplicados;
- backup guardado apenas no dispositivo não é apresentado como protecção contra perda/avaria/roubo do dispositivo;
- falha durante transferência não deixa origem/destino inconsistentes.

### 9.2.15 Reconciliação dos saldos

- saldo derivado é confrontado com histórico de movimentos
- divergência é reportada sem invalidar o histórico
- cache de saldo é sempre reconcilável

### 9.2.16 Abertura de stock e reconciliação por balde

- sessão de abertura confirmada sem movimento `saldo_inicial` correspondente, quando existam itens positivos → rejeitada;
- item positivo sem exactamente uma linha `saldo_inicial` correspondente → rejeitado;
- linha `saldo_inicial` sem item de abertura correspondente → rejeitada;
- tentativa de ligar item a linha de outro cabeçalho/sessão → rejeitada;
- produto, lote NULL-safe, localização ou quantidade divergente entre item e linha → rejeitada;
- item com lote de outro produto, armazém/sector/localização fora da sessão ou produto de outro estabelecimento → rejeitado;
- repetição da confirmação com a mesma chave idempotente → devolve o mesmo resultado e mantém um único movimento;
- falha ao inserir vínculo, linha ou auditoria → rollback da sessão, cabeçalho e todas as linhas;
- duas sessões tentam confirmar abertura para o mesmo conjunto de stock → serialização/validação impede duplicação silenciosa; a política de múltiplas sessões deve ser respeitada;
- item positivo com `localizacao_id NULL` → rejeitado por NOT NULL/validação; PO-03 exige localização válida para toda quantidade positiva;
- item com quantidade zero não gera linha de movimento; confirmar que a sessão não cria linha de quantidade zero;
- saldo por balde é exactamente soma de destinos menos soma de origens, com lote comparado NULL-safe;
- transferência reduz o balde de origem e aumenta o de destino sem criar saldo adicional agregado;
- reversão exacta anula o efeito líquido das linhas originais sem apagar o evento original;
- cache de lote coincide com a soma dos baldes do lote; cache divergente é reportada e nunca substitui o livro;
- somar `estoque_inicial_item` ou `inventario_contagem` ao livro depois do movimento correspondente → teste detecta dupla contagem.

## 9.3 Comportamento esperado

Em todos os testes, o comportamento esperado inclui:

- rejeição explícita da operação inválida
- registo em auditoria
- preservação do histórico
- ausência de edição silenciosa
- transação atómica ou rollback total

## 9.3A Testes de autorização, separação de funções e auditoria

- utilizador inactivo/bloqueado tenta confirmar operação → rejeitada mesmo que a UI apresente a acção;
- permissão inactiva ou perfil inactivo → não autoriza operação;
- ausência de concessão positiva inequívoca → rejeitada (fail-closed);
- permissão directa e permissões herdadas de perfis entram em conflito → resultado segue apenas a precedência formal aprovada; enquanto não definida, teste permanece bloqueado como decisão funcional, sem assumir precedência;
- permissão atribuída para um estabelecimento não autoriza outro escopo quando o modelo de escopo estiver definido;
- actor sem permissão tenta ajustar, reverter, alterar permissões, executar override FEFO/validade, exportar ou restaurar → rejeitado e auditado;
- alteração de permissões regista actor, alvo, estado anterior/novo, resultado e motivo; falha na auditoria faz rollback da alteração;
- tentativa de UPDATE ou DELETE em `auditoria_eventos` → trigger rejeita;
- falha ao inserir evento de auditoria de uma operação crítica → rollback integral da operação;
- acção autenticada sem actor válido → rejeitada; evento de sistema sem utilizador identifica origem técnica;
- payload de auditoria não contém senha, hash de senha, PIN, token ou segredo;
- solicitante tenta aprovar a própria operação quando separação de funções estiver activa → rejeitado;
- segundo aprovador distinto aprova operação pendente → aceite apenas quando a política de segunda aprovação estiver formalmente definida;
- tentativa de auto-elevação de privilégios ou remoção do último administrador → comportamento bloqueado até política formal de gestão de emergência/recuperação ser aprovada.

## 9.4 Observações finais

Este plano de testes é uma proposta para garantia e homologação futuras. Não deve ser interpretado como evidência de testes executados na main do repositório.


## 9.5 Testes de propriedade e escopo operacional

### Estrutura e FKs compostas

- localização com sector do mesmo armazém → aceite; sector de outro armazém → rejeitado.
- sessão de estoque inicial com armazém do mesmo estabelecimento → aceite; armazém de outro estabelecimento → rejeitado.
- sessão de inventário com armazém de outro estabelecimento → rejeitada.
- linha/item/contagem com lote do mesmo produto → aceite; lote de produto diferente → rejeitado; lote NULL → aceite quando permitido.

### Produto, estabelecimento e localização

- movimento com produto e localização do mesmo estabelecimento → aceite.
- movimento com produto de estabelecimento A e localização de estabelecimento B → rejeitado.
- cabeçalho com duas linhas de estabelecimentos diferentes → rejeitado.
- item de estoque inicial com produto de outro estabelecimento → rejeitado.
- item de estoque inicial com localização de outro armazém → rejeitado.
- contagem com produto de outro estabelecimento ou localização de outro armazém → rejeitada.
- localização inactiva no momento da confirmação → confirmação rejeitada.

### Etapas de transferência

- etapa com armazém, sector e localização coerentes → aceite.
- sector de outro armazém → rejeitado.
- localização de outro armazém → rejeitada.
- sector indicado diferente do sector da localização → rejeitado.

## 9.6 Testes de cardinalidade e escopo de transferência

- transferência com um produto e um lote → aceite.
- transferência com um produto e vários lotes → aceite se quantidades totais e por lote coincidirem.
- transferência com linhas de produtos diferentes sob o mesmo agregado → rejeitada.
- transferência cuja saída usa mais de um armazém de origem → rejeitada.
- transferência cuja entrada usa mais de um armazém de destino → rejeitada.
- origem e destino no mesmo armazém → rejeitada.
- origem/destino em estabelecimentos diferentes → rejeitada.
- produto não pertencente ao estabelecimento dos dois armazéns → rejeitado.
- soma do agregado diferente da soma das linhas de saída ou entrada → rejeitada.
- total igual, mas quantidade divergente entre lotes → rejeitada.
- recepção antes da saída confirmada → rejeitada.
- falha de validação durante recepção → rollback integral, sem saldo parcial.


### Categoria e sector no âmbito correcto

- produto com categoria do mesmo estabelecimento → aceite; categoria de outro estabelecimento → rejeitado; categoria NULL → aceite.
- sessão de estoque inicial limitada a sector do próprio armazém → aceite; sector de outro armazém → rejeitado; sector NULL → aceite.


## 9.7 Testes de unicidade NULL-safe

- duas localizações no mesmo armazém, sem sector, com o mesmo código → segunda rejeitada.
- duas localizações no mesmo armazém e mesmo sector, com o mesmo código → segunda rejeitada.
- mesmo código em sectores diferentes do mesmo armazém → aceite, se a política de código for local ao sector.
- UPDATE de localização para identidade já existente → rejeitado; actualizar a própria linha sem colisão → aceite.
- dois itens de estoque inicial com mesma sessão/produto e lote NULL/localização NULL → segundo rejeitado.
- dois itens de estoque inicial com mesma sessão/produto/lote e localização NULL → segundo rejeitado.
- item com mesma sessão/produto/lote mas localização diferente → aceite.
- duas contagens com mesma sessão/produto/localização e lote NULL → segunda rejeitada.
- UPDATE que transforma uma identidade distinta numa identidade duplicada → rejeitado.

- duas atribuições directas do mesmo usuario_id/permissao_id com perfil_id NULL → segunda rejeitada.
- mesma permissão para o mesmo utilizador em perfis diferentes → aceite.
- mesma permissão no mesmo perfil e utilizador → segunda rejeitada.
- UPDATE que transforma uma permissão de perfil numa atribuição directa já existente → rejeitado.


## 9.8 Testes de reversão integral, correspondência e dependências

- reversão total de movimento confirmado com uma linha → aceite e mapa 1:1 criado.
- original com várias linhas → cada linha original tem exactamente um par compensatório.
- linha original sem mapa, linha compensatória extra ou duas compensações para a mesma linha → confirmação rejeitada.
- produto, lote (incluindo NULL), quantidade_escala, quantidade_original, apresentação, conversão ou snapshot divergente → rejeitado.
- origem/destino não exactamente invertidos → rejeitado.
- tentar mapear linha pertencente a outro cabeçalho → FK/trigger rejeita.
- tentar segunda reversão do mesmo cabeçalho ou reutilizar uma linha já mapeada → rejeitado.
- tentar reverter movimento não confirmado, cancelado ou que já seja uma reversão → rejeitado.
- tentar alterar/apagar mapa ou relação após confirmação → rejeitado.
- movimento posterior confirmado que partilha produto/lote/localização → cria dependência `saldo`; reversão do movimento anterior fica bloqueada.
- reverter primeiro o movimento dependente → dependência fica resolvida; depois a reversão do anterior pode prosseguir.
- movimento posterior em produto, lote ou localização diferentes → não cria dependência entre os cabeçalhos.
- transferência com as duas pernas → duas relações e dois mapas completos; só depois o agregado passa a `revertida` e ambas as compensações entram no saldo.
- transferência com apenas uma perna compensada, um mapa incompleto ou dependência activa em qualquer perna → operação rejeitada/rollback; saldo permanece no estado anterior.
- falha na segunda perna da reversão de transferência → rollback integral de ambas as pernas, relações, mapas e estado do agregado.
- original continua a contar no livro após reversão; original + compensação produzem efeito líquido zero.

- relação de reversão com `quantidade_escala` no cabeçalho → schema/teste deve rejeitar a coluna redundante; total calculado a partir de `reversao_linhas`.
- relação de cabeçalho com duas reversões para o mesmo original → UNIQUE rejeita.
- transferência marcada `revertida` sem duas relações aprovadas e dois cabeçalhos compensatórios confirmados → trigger rejeita.
- transferência com os dois cabeçalhos compensatórios confirmados, mapas completos e relações aprovadas → alteração para `revertida` aceita e ambas as pernas activadas no saldo em conjunto.
- movimento original com dependência `saldo` activa → reversão rejeitada até a dependência ser resolvida.

- cabeçalho original e compensatório com `transferencia_id` diferentes → mapa rejeitado.
- UPDATE/DELETE de mapa após confirmação do cabeçalho compensatório → rejeitado; alteração dos campos de conteúdo ou DELETE da relação após confirmação → rejeitado; transição `pendente` → `aprovada` com mapa completo → aceite.
- relação aprovada antes de o cabeçalho compensatório estar confirmado → rejeitada.
- transferência com apenas uma perna revertida não altera saldo; só a transição validada do agregado para `revertida` activa as duas compensações.


### Evidência de protótipo isolado — reversões V1.0

Foi executado um protótipo isolado em SQLite 3.46.1, em memória, para validar a proposta de FKs compostas, triggers de correspondência por linha, unicidade 1:1, dependências de saldo, imutabilidade após aprovação e activação conjunta das duas pernas de uma reversão de transferência. Resultado: **21/21 verificações passaram**, incluindo rejeição de mapas incompletos/divergentes, bloqueio por dependência activa, reversão do dependente antes do original, transferência com apenas uma perna rejeitada e rollback integral quando a segunda perna falha e transições para rejeitada/cancelada bloqueadas depois da confirmação. Esta evidência valida apenas o protótipo SQL mínimo; não é teste instrumentado Room/Android, não executa a base real da aplicação e não substitui revisão independente nem CI.

- relação pendente de um cabeçalho compensatório já confirmado → apenas transição para aprovada é permitida; rejeitada/cancelada ou alteração de conteúdo → rejeitada.


## 9.9 Testes de corte temporal e ajustes de inventário

- confirmar movimento atribui próxima `sequencia_livro` monotónica; rascunho não recebe sequência.
- duas confirmações concorrentes não recebem a mesma sequência; índice UNIQUE impede colisão.
- alterar/remover sequência de movimento confirmado → rejeitado.
- abrir sessão captura watermark actual; sessão e sequência ficam ligadas ao mesmo snapshot.
- registar contagem captura sequência e saldo esperado do livro na mesma transacção.
- movimentos com timestamps fora de ordem mas sequências ordenadas → saldo usa sequência, não timestamp.
- diferença calculada como contada menos esperada; divergência zero não gera registo de divergência.
- diferença positiva gera `ajuste_pos` com destino e quantidade absoluta; negativa gera `ajuste_neg` com origem e quantidade absoluta.
- divergência com delta diferente da contagem, sessão divergente ou duplicada → rejeitada.
- movimento posterior à contagem antes do ajuste continua no livro; aplicação do delta preserva o movimento posterior e produz saldo corrente correcto.
- tentar aplicar duas vezes a mesma divergência ou referenciar duas divergências pelo mesmo movimento → UNIQUE/trigger rejeita.
- aprovar ajuste sem movimento confirmado, com tipo/sinal/quantidade incompatível ou sem autorização → rejeitado e rollback.
- divergência só passa a resolvida quando ajuste aprovado e movimento confirmado na mesma transacção.
- falha entre confirmação do movimento, aprovação do ajuste e resolução da divergência → rollback integral.
- fechar sessão com contagem pendente ou divergência aberta/em revisão → rejeitado.
- sessão fechada, contagem validada ou ajuste aprovado alterado/apagado → rejeitado.
- sequência local de uma base não é comparada com sequência de outra instalação.


### Evidência de protótipo isolado — inventário temporal

Foi executado um protótipo mínimo em SQLite 3.46.1, em memória, para validar sequência local, watermark da sessão, snapshot esperado por linha, fórmula da diferença, movimento posterior à contagem, aplicação do delta ao saldo corrente, unicidade de divergência/ajuste, sinal e quantidade do ajuste, imutabilidade e rollback multi-tabela. Resultado: **17/17 verificações passaram**. O caso principal iniciou com saldo 13, registou contagem física 11 (delta -2), lançou depois uma saída de 2 unidades e aplicou o ajuste -2; o saldo final foi 9, preservando a saída posterior. Isto valida apenas um protótipo SQL mínimo, não o schema completo, Room/Android, migrações ou CI.

- ajuste ligado a uma linha de outro cabeçalho, ou movimento com mais de uma linha para uma única divergência → rejeitado.
- linha do ajuste com produto/lote/localização diferentes da contagem, lote NULL tratado como igualdade ou quantidade diferente de ABS(delta) → rejeitado.


### Protótipo de correspondência da linha de ajuste

Um segundo protótipo SQL mínimo em SQLite 3.46.1 validou a FK composta e a guarda da linha exacta do ajuste: **9/9 verificações passaram** (ajuste positivo/negativo válidos; rejeição de sinal, quantidade, produto, lote, localização, linha extra e linha pertencente a outro cabeçalho). Esta evidência é isolada e não representa execução Room/Android ou schema completo.


## 9.10 Testes de lote obrigatório, validade e FEFO

- produto com `exige_lote=1` e nova linha sem lote em entrada/saída/transferência/estoque inicial/inventário → rejeitado.
- produto com `exige_lote=0` pode operar sem lote; se lote for informado, deve pertencer ao produto.
- alterar `exige_lote` de 0 para 1 com saldo positivo sem lote → rejeitado; após reconciliação do saldo sem lote → aceite.
- alteração de `exige_lote` não invalida nem bloqueia reversão exacta de movimento histórico sem lote.
- `data_fabricacao` posterior a `data_validade` ou data em formato diferente de `YYYY-MM-DD` → rejeitada.
- lote válido até hoje inclusive → saída permitida; data local posterior à validade → saída normal bloqueada mesmo que estado esteja `ativo`.
- lote vencido com excepção sem permissão/motivo/auditoria → rejeitado; com autorização registada → aceite conforme política.
- lote `bloqueado` ou `fechado` → saída/transferência normal bloqueada sem override.
- entrada de lote já vencido é registada e lote permanece indisponível para saída normal.
- perda/desperdício/ajuste positivo/ajuste negativo/reversão em lote vencido/bloqueado preserva o histórico e aplica o efeito permitido.
- FEFO ordena datas mais próximas primeiro; lote sem validade fica depois; empate usa primeira sequência positiva e ID.
- selecção manual de lote posterior ao primeiro elegível sem autorização/motivo → rejeitada; com override auditado → aceite.
- cada lote seleccionado gera linha independente; quantidades de lotes diferentes nunca se compensam.
- cache `quantidade_ativa_escala` divergente do livro é detectada pela reconciliação e não altera o saldo oficial.

- entrada/recepção de lote com validade passada é registada, muda estado `ativo` para `vencido` e não o torna elegível para saída normal; `bloqueado` nunca é reactivado.


### Evidência de protótipo isolado — lote obrigatório, validade e FEFO

Foi executado um protótipo SQL mínimo em SQLite 3.46.1 para obrigatoriedade de lote, propriedade produto/lote, validade inclusiva, bloqueio por expiração, excepção autorizada com motivo, bloqueio absoluto de lote bloqueado e ordenação FEFO com lotes sem validade no fim. Resultado: **9/9 verificações passaram**. O protótipo não valida o schema completo, a camada Room/Android, migrações nem a fiabilidade do relógio do dispositivo.


## 9.11 Testes de idempotência e fila offline

- mesmo `external_id` e mesmo envelope hash → devolver resultado/ack anterior sem segunda aplicação.
- mesmo `external_id` com hash diferente → conflito append-only; não substituir evento nem aplicar payload.
- mesmo `(dispositivo_id, sequencia_local)` com outro `external_id`/hash → conflito append-only.
- hash muda se mudar entidade, entidade_id, acção, versão, dispositivo, sequência ou payload.
- alteração de status, lease, tentativas ou resultado não altera o envelope hash.
- conflito de evento pendente marca o original `suspeito`; conflito após `processado` preserva status e ack original.
- dois workers tentam reclamar a mesma linha → apenas um lease/token vence.
- lease expirada permite nova reclamação; worker antigo com token anterior não pode finalizar.
- sequência N+1 não é processada enquanto N estiver pendente, processando, falhou ou suspeito.
- falha transitória regressa a pendente com backoff; falha definitiva/suspeita bloqueia fila até revisão.
- criação da alteração local e outbox é atómica; rollback não deixa só um dos dois.
- resposta remota perdida após aceitação → retry com mesma chave/hash devolve ack original no servidor futuro.
- `sequencia_local` de dispositivo diferente não é comparada; `source_clock` não ordena eventos globais.
- migração com hash ausente, colisão ou envelope legado ambíguo → quarentena/revisão; não fabricar hash nem reprocessar automaticamente.

- tentar inserir evento `processando` sem lease/token ou evento `processado` sem ack/instante → CHECK rejeita.
- alterar/apagar evento outbox ou ack já processado → trigger rejeita.
- alterar envelope recebido de conflito ou apagar conflito → trigger rejeita; resolução sem actor/instante → rejeitada.
- colisão de sequência do mesmo dispositivo é detectada mesmo quando `external_id` recebido é diferente.


### Evidência de protótipo isolado — idempotência offline

Foi executado um protótipo SQL mínimo em SQLite 3.46.1 para sequência por dispositivo, hash do envelope semântico, replay idempotente, registo de conflito append-only, preservação do ack processado, lease/token, rejeição de worker obsoleto, bloqueio de sequência posterior, colisão de sequência, imutabilidade e proibição de eliminação. Resultado: **18/18 verificações passaram**. É protótipo isolado; não representa servidor remoto, sincronização real, implementação Room/Android ou CI.


## 9.18 Testes adicionais PO-03 a PO-05

### Abertura inicial
- linha positiva sem localizacao_id → rejeitada;
- localização inactiva, de outro armazém ou de outro sector da sessão → rejeitada;
- linha zero ou negativa → rejeitada e sem movimento;
- sessão sem linhas positivas → confirmação rejeitada;
- produto de outro estabelecimento ou lote de outro produto → rejeitado;
- item positivo sem correspondência única com linha saldo_inicial → constraint/trigger rejeita;
- quantidade, produto, lote ou localização divergentes entre item e linha → rollback integral;
- falha de auditoria durante confirmação → rollback de sessão, movimento, linhas e vínculos.

### Permissões e escopo
- actor inactivo, perfil/permissão inactivos ou ausência de concessão → negação;
- concessão de outro estabelecimento/armazém/sector → negação;
- concessão directa positiva e negação explícita aplicável → negação;
- concessões directas e por perfil sem negação → união apenas das capacidades e escopos concedidos;
- escopo ausente não pode ser interpretado como global;
- alteração de permissão entre preparação e confirmação → revalidação bloqueia a operação.

### Segunda aprovação
- solicitante igual a aprovador → rejeição;
- pedido pendente → nenhum efeito em stock/permissões;
- alteração material do payload após aprovação → aprovação invalidada;
- aprovador inactivo ou sem permissão/escopo → rejeição;
- limite não configurado → fluxo dependente do limite não executa automaticamente;
- falha na execução após aprovação → rollback do efeito e preservação auditável do pedido.


## 9.19 Testes de contenção de saldo e validade

- débito que deixa saldo exactamente zero → aceite;
- débito que excede saldo por menor unidade escalada → rejeitado integralmente;
- saída, transferência, perda, desperdício, ajuste negativo e reversão são todos bloqueados quando produziriam saldo negativo;
- ocorrência física superior ao saldo é registada sem movimento e sem alterar o livro;
- lote válido na própria data de validade → elegível até ao fim do dia local;
- lote vencido a partir do dia seguinte → saída/transferência rejeitada, sem override genérico;
- escolha manual fora da ordem FEFO entre lotes elegíveis → exige permissão, motivo e auditoria.



## 9.20 Testes da custódia física de trânsito — DEC-FIS-TRANSIT-03

- criar segundo armazém transito_sistema para o mesmo estabelecimento → UNIQUE parcial rejeita;
- criar localização transito_transferencia fora do armazém de sistema, com sector ou sem is_system_managed → rejeitado;
- reutilizar localizacao_transito_id noutra transferência → rejeitado;
- tentar usar localização de trânsito em entrada/saída normal, inventário ou contagem → rejeitado;
- expedição deve debitar origem e creditar localização transitória exclusiva na mesma transacção;
- recepção deve debitar a mesma localização transitória e creditar destino, ligada ao mesmo transferencia_id;
- transferência com armazéns de origem/destino diferentes ou de estabelecimentos diferentes → rejeitada;
- divergência de quantidade/lote/dano bloqueia recepção e mantém saldo em trânsito;
- recepção parcial → rejeitada na V1.0;
- falha entre pernas ou na auditoria → rollback integral da etapa afectada; nunca deixar origem debitada sem crédito em trânsito ou recepção debitada sem crédito em destino.


- criação da transferência em agendada com vínculos NULL → permitida apenas dentro da transacção de composição;
- tentar transição para expedida com localizacao_transito_id ou movimento_saida_id/entrada_id NULL → rejeitada;
- falha ao criar localização ou cabeçalho de movimento → rollback da transferência e de todos os recursos criados;
- associar movimento de outra transferência ou usar o mesmo cabeçalho como saída e entrada → rejeitado;
- cancelar transferência agendada → sem efeito no livro; cancelar depois de expedida → rejeitado.


- sessão confirmada sem movimento_id → rejeitada;
- item de sessão confirmada sem movimento_linha_id → rejeitado;
- movimento_id que não referencia cabeçalho saldo_inicial → rejeitado;
- movimento_linha_id pertencente a outro cabeçalho → rejeitado;
- item e linha com produto/lote/localização/quantidade divergentes → rejeitado;
- movimento saldo_inicial com linha extra ou item sem linha → rollback;
- tentativa de reutilizar movimento_id ou movimento_linha_id noutra sessão/item → UNIQUE rejeita.


## 9.21 Testes do contrato canónico de auditoria

- UPDATE/DELETE em auditoria_eventos → trigger rejeita;
- evento actor_type=usuario sem usuario_id activo → rejeitado;
- evento actor_type=sistema sem origem_tecnica → rejeitado;
- evento com actor humano e origem_tecnica simultâneos → rejeitado;
- operação crítica sem motivo obrigatório → rejeitada;
- evento com aprovação referenciada inexistente → FK rejeita;
- falha ao inserir auditoria na transacção crítica → rollback do efeito de stock/permissão;
- pedido, decisão e execução partilham correlation_id/operacao_id sem alterar eventos anteriores;
- snapshots excluem dados de autenticação e campos pessoais desnecessários.


## 9.22 Testes do manifesto de backup

- backup final regista formato/schema/app/instalação/tamanho/corte/hash/destino;
- SHA-256 calculado após fecho dos bytes finais; alteração de um byte → hash inválido;
- backup com versão ou tamanho incompatível → rejeitado antes do restauro;
- snapshot com WAL activo preserva transacções confirmadas no corte;
- integrity_check ou foreign_key_check com falha → backup não promovido;
- restauro em staging com falha de swap → cópia pré-restauro recuperada;
- estado validado sem verificado_em e restaurado sem restaurado_em → rejeitado;
- tentativa de apagar última cópia válida automaticamente → rejeitada;
- backup SAF sem palavra-passe → criação bloqueada; PIN de login não é aceite como palavra-passe do backup;
- palavra-passe incorrecta, salt/KDF alterados, DEK envolvida adulterada, nonce/tag inválidos ou AAD/manifesto modificado → falha criptográfica e base activa preservada;
- round-trip exportar/importar em instalação/dispositivo diferente com palavra-passe correcta → dados e schema preservados;
- palavra-passe perdida → restauro bloqueado, sem mecanismo de recuperação por servidor e sem alegar recuperação possível;
- cópia local protegida por Android Keystore → abre no mesmo contexto de chave; chave ausente/inacessível após reinstalação/reset → bloqueio sem alterar base activa;
- falha de escrita/streaming, ficheiro truncado, payload acima do limite ou falta de espaço → nenhum artefacto parcial é promovido e a base activa permanece intacta;
- falha em cada fase do restauro/staging/swap → rollback integral, cópia pré-restauro validável e base activa anterior preservada;
- palavra-passe, KEK, DEK e plaintext ausentes de logs, analytics, crash reports e ficheiros temporários;
- vectores de referência PBKDF2-HMAC-SHA256 são idênticos em API 26, API 27 e versões actuais; medir iterações candidatas, mediana/p95, memória e temperatura em dispositivo físico de menor desempenho suportado;
- salt de 16 bytes, nonce de 12 bytes e tag de 16 bytes são codificados e validados sem truncagem; parâmetros fora dos limites são rejeitados antes de derivar/cifrar;
- codificação Unicode/normalização da palavra-passe produz resultados interoperáveis; espaços, caracteres acentuados, emojis, diferenças de caixa e entradas máximas têm comportamento documentado;
- cabeçalho binário canónico, campos duplicados, comprimentos, ordem, endianness, versões e AAD têm vectores fixos e falham quando adulterados;
- nonces não são reutilizados com a mesma chave; DEK é exclusiva por backup;
- não persistir palavra-passe, KEK ou DEK em claro em logs, metadados ou telemetria;
- cifragem/chave inválida ou adulteração de ciphertext/AAD → bloqueio e preservação da base activa; não declarar estes testes executados antes da implementação.


## 9.23 Testes da entidade aprovacoes_operacao

- pedido pendente não altera stock, permissões nem estado contabilístico;
- solicitante igual a aprovador → rejeitado por CHECK/trigger;
- aprovador inactivo ou sem capacidade/escopo → rejeitado;
- payload/hash/versão alterados depois do pedido → aprovação invalidada e execução bloqueada;
- tipo_operacao/entidade_tipo não permitidos ou entidade_id inexistente → rejeitado por trigger;
- transição pendente→executada sem aprovação prévia → rejeitada;
- pedido rejeitado, cancelado ou invalidado não pode executar;
- aprovação executada sem efeito operacional correspondente ou sem auditoria → rollback;
- tentativa de alterar campos imutáveis do pedido após criação → rejeitada;
- solicitante, aprovador e executor ficam ligados por correlation_id/operacao_id e eventos append-only.


## 9.24 Testes de estados, divergência e devolução de transferências

- cancelar em agendada → aceite sem movimento/saldo; cancelar após expedição → rejeitado;
- expedição cria localização transitória e perna de saída na mesma transacção; falha em qualquer vínculo → rollback;
- recepção cria a perna de entrada só após validar igualdade integral por produto/lote; entrada prematura → rejeitada;
- falta, sobra, lote inesperado, lote em falta ou avaria → cria divergência e mantém todo o saldo no trânsito;
- divergência aberta impede recepção, cancelamento e nova expedição;
- segunda divergência aberta para a mesma transferência → rejeitada pelo índice único parcial;
- itens da divergência não cobrem todos os lotes expedidos ou quantidade enviada não coincide com livro → rejeitado;
- recontagem integral com quantidades exactas por lote e sem avaria → resolve divergência e permite recepção integral;
- divergência documental com contagem física exacta e evidência de correcção → permite resolução documental e recepção integral;
- avaria sem devolução integral → não pode ser resolvida apenas por recontagem;
- recontagem ainda divergente → mantém estado aberto, sem movimento nem alteração de saldo;
- devolução solicitada → estado devolucao_pendente, saldo permanece em trânsito;
- devolução incompleta → rejeitada, sem fechar transferência;
- devolução integral → uma reversão da saída trânsito→origem, relação revertes_movimento, estado rejeitada; repetição idempotente não duplica saldo;
- transferência recebida → reversão total exige compensar entrada e saída na mesma transacção;
- falha entre as duas pernas da reversão pós-recepção → rollback integral, estado não passa a revertida;
- tentativa de alterar etapas ou divergência resolvida → trigger rejeita;
- tentativa de perda/ajuste ou recepção parcial para encerrar divergência na V1.0 → rejeitada.


Os parâmetros candidatos, os vectores PBKDF2, a especificação binária/AAD e a matriz de benchmark estão detalhados em `14-validacao-tecnica-criptografia-backup.md`. Todos os testes listados permanecem planeados, não executados.


## Vectores e benchmark criptográfico

Os casos determinísticos PBKDF2-01/02/03 e GCM-01/02, os bytes esperados, critérios de aprovação e protocolo de benchmark estão especificados em `15-vectores-criptograficos-e-protocolo-benchmark.md`. Não copiar nonces/chaves de teste para produção. A execução em API 26+, dispositivos físicos, Android Keystore e interoperabilidade continua pendente; os vectores locais cruzados em Java SE/Python não contam como testes Android.
