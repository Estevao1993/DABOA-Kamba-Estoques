# 06. Transações, fluxos de dados e cálculo de saldo

## 6.1 Visão geral

O sistema deve tratar cada operação crítica como uma transação atómica. A base deve registrar o evento e apenas depois recalcular qualquer projeção ou cache de saldo.

## 6.2 Cálculo do saldo

A regra canónica para a V1.0 é calcular o saldo por balde de stock, identificado por `(produto_id, lote_id NULL-safe, localizacao_id)`, a partir exclusivamente das linhas de movimentos confirmados:

- cada linha cuja localização de destino corresponde ao balde soma `quantidade_escala`;
- cada linha cuja localização de origem corresponde ao balde subtrai `quantidade_escala`;
- `saldo_balde = soma(destinos) - soma(origens)`, usando sempre quantidades normalizadas em escala inteira;
- `saldo_produto_armazem` e `saldo_produto_estabelecimento` são agregações dos baldes incluídos no respectivo escopo, nunca fontes de verdade independentes;
- `diferenca_inventario = quantidade_contada_escala - quantidade_esperada_escala`; a contagem não entra directamente no livro.

O tipo do movimento valida a direcção permitida, mas o sinal do saldo resulta da posição da linha (origem/destino), evitando somar duas vezes transferências, recebimentos ou abertura de stock. `saldo_inicial`, entradas, transferências recebidas e ajustes positivos acrescentam no destino; saídas, transferências expedidas, perdas, desperdícios e ajustes negativos retiram na origem; reversões usam a inversão exacta das linhas originais.

O histórico de `movimentos_estoque`/`movimento_linhas` continua a ser a única fonte de verdade. `estoque_inicial_item`, contagens, relações de ajuste e caches são contexto/projecções e nunca podem ser somados novamente ao livro. A cache `lotes_produto.quantidade_ativa_escala` deve reconciliar com a soma dos baldes desse lote, sem substituir o livro.

## 6.3 Operação crítica: criação do estoque inicial

Transação:

1. validar sessão de abertura
2. criar `estoque_inicial_sessao`
3. validar produto, lote, local e quantidade
4. inserir linhas em `estoque_inicial_item`
5. criar um movimento de stock `saldo_inicial`
6. registrar auditoria
7. confirmar transação

Garantias:

- atomicidade de sessão, movimento, linhas, vínculos e auditoria;
- idempotência por `external_id` e prevenção de uma segunda abertura confirmada para a mesma sessão;
- correspondência explícita e exacta entre cada item de abertura com quantidade positiva e uma linha `saldo_inicial`; cada linha do movimento deve corresponder a um item, sem linhas extra, em falta ou duplicadas;
- igualdade NULL-safe de produto/lote/localização e igualdade exacta da quantidade normalizada;
- confirmação do movimento e da sessão na mesma transacção, com rollback integral se qualquer validação falhar;
- auditoria do responsável.

**Vínculos físicos definidos:** estoque_inicial_sessao.movimento_id UNIQUE referencia o cabeçalho saldo_inicial; estoque_inicial_item.movimento_linha_id UNIQUE referencia a linha correspondente. Triggers validam pertença ao cabeçalho da sessão e igualdade exacta de produto/lote/localização/quantidade. Os vínculos são preenchidos na confirmação, em conjunto com cabeçalho, linhas e auditoria, numa única transacção.

**PO-03 fechada:** cada item positivo de abertura exige localizacao_id válida e activa; a coluna é NOT NULL. Linhas zero são rejeitadas e não criam movimento.

## 6.4 Operação crítica: confirmação de entrada

- validar produto, quantidade, local, apresentação e conversão
- normalizar para unidade-base
- inserir registo em `movimentos_estoque`
- inserir registos em `movimento_linhas` com origem NULL e destino obrigatório
- validar que a localização de destino está activa e pertence ao escopo do produto/estabelecimento
- actualizar estado do lote quando aplicável; entrada/recepção cuja validade já passou pode ser registada para preservar a realidade recebida e, na mesma transacção, mudar `ativo` para `vencido`; nunca reactivar `bloqueado` ou `fechado`;
- registrar auditoria

## 6.5 Operação crítica: confirmação de saída

- validar saldo suficiente antes de confirmar qualquer movimento que retire stock; a verificação deve ocorrer dentro da mesma transacção de escrita que confirma o movimento, depois de obter a reserva/lock de escrita, nunca numa leitura prévia fora da transacção;
- a confirmação deve recalcular o saldo canónico do balde (produto, lote NULL-safe, localização) dentro da transacção; duas saídas concorrentes não podem consumir o mesmo saldo disponível;
- **política V1.0 de saldo negativo:** rejeitar qualquer débito que deixe o balde abaixo de zero, incluindo saídas, transferências, perdas, desperdícios, ajustes negativos e reversões. Ocorrência física excedente fica registada como incidente/auditoria sem efeito no livro até investigação e reconciliação;
- se `produtos.exige_lote=1`, exigir lote em cada linha;
- sugerir/alocar por FEFO; lote escolhido fora da ordem exige autorização, motivo e auditoria;
- bloquear lote vencido (data local de confirmação posterior a `data_validade`), bloqueado ou fechado; não existe override genérico de lote vencido na V1.0;
- inserir registo em `movimentos_estoque` e linhas com origem obrigatória e destino NULL;
- validar localização activa, pertença do lote ao produto, estado/validade do lote e saldo na mesma transacção;
- se qualquer validação falhar, cancelar a transacção inteira

## 6.6 Operação crítica: perda ou desperdício

- não deve ser confundida com saída normal
- guardar motivo, categoria e referência
- manter rastreabilidade do impacto no saldo
- não confirmar qualquer débito que deixe saldo negativo; registar ocorrência física superior ao saldo como incidente pendente de investigação, sem alterar o livro;

## 6.7 Operação crítica: transferência

A proposta define a transferência como um agregado lógico, não como um saldo paralelo.

Fluxo:

1. criar `transferencias_estoque`
2. criar movimento de saída na origem (`tipo_movimento='transferencia_saida'`)
3. criar movimento de entrada no destino (`tipo_movimento='transferencia_entrada'`)
4. ligar os dois movimentos ao mesmo `transferencia_id`
5. registar `transferencia_etapas` para pedido, expedição, trânsito e recepção
6. manter o estado da transferência até recepção confirmada
7. na recepção, confirmar que a saída e entrada são os dois movimentos apontados pelo agregado, com o mesmo produto, lote e quantidade-base; exigir destino diferente da origem
8. se houver falta, excesso, lote divergente ou destino divergente, não confirmar a recepção integral: registar divergência e encaminhar para ajuste autorizado

Representação física adoptada pelo Coordenador Técnico — DEC-FIS-TRANSIT-03:

- cada estabelecimento tem um armazém lógico de sistema, único, do tipo transito_sistema e oculto das operações normais;
- cada transferência cria uma localização lógica exclusiva, tipo transito_transferencia, dentro desse armazém; a localização é ligada ao cabeçalho da transferência e não pode ser reutilizada;
- a expedição debita a localização física de origem e credita a localização transitória exclusiva; a recepção debita essa mesma localização e credita o destino físico;
- o balde é saldo do livro de movimentos, não uma tabela/saldo paralelo; fica excluído da disponibilidade física normal e é apresentado separadamente como stock em trânsito;
- recepção é integral na V1.0. Divergência de quantidade/lote/dano/rejeição bloqueia a recepção e mantém custódia em trânsito até resolução explícita; recepção parcial não está activa.

### Efeitos de saldo da expedição e da recepção — PO-02

- **Expedição confirmada:** numa única transacção, debitar cada linha da localização de origem e creditar a quantidade correspondente no balde lógico de trânsito, preservando produto, lote, quantidade-base, estabelecimento e referência da transferência.
- **Durante o trânsito:** o saldo fica sob custódia do sistema; não é saldo disponível na origem nem no destino. O livro deve permitir apurá-lo e reconciliá-lo por produto/lote.
- **Recepção confirmada:** numa única transacção, debitar do balde de trânsito a quantidade efectivamente aceite e creditar a localização de destino, mantendo a ligação à transferência e à expedição.
- **Divergência:** não alterar silenciosamente quantidades nem creditar no destino valores não confirmados. Diferenças, rejeições e devoluções exigem eventos/estados explícitos e serão detalhados em conjunto com PO-12.
- A representação física do balde está fechada pela DEC-FIS-TRANSIT-03: armazém lógico de sistema e localização exclusiva por transferência, sempre no mesmo livro de movimentos..

## 6.8 Operação crítica: recepção de transferência

- validar a transferência e o estado
- confirmar a etapa de recepção
- confirmar o movimento de entrada
- manter origem e destino vinculados ao mesmo `transferencia_id`
- manter a operação atómica e auditável

## 6.9 Operação crítica: reversão

A reversão não substitui o movimento original. A proposta usa duas camadas:

1. `movimentos_estoque`: mantém o evento original e cria um novo movimento compensatório
2. `revertes_movimento`: regista relação 1:1 entre cabeçalho original e compensação
3. `reversao_linhas`: prova a correspondência 1:1 entre cada linha original e a sua linha compensatória

Fluxo sugerido:

- criar movimento de compensação com `tipo_movimento='reversao'`
- verificar que o original está confirmado, ainda não foi revertido e não tem dependências `saldo` activas
- criar um cabeçalho `reversao` em rascunho e uma relação `revertes_movimento` do tipo `total`
- para cada linha original, criar exactamente uma linha compensatória com o mesmo produto, lote, quantidade-base, texto de quantidade, apresentação/conversão e snapshots, invertendo origem/destino
- gravar o par de linhas em `reversao_linhas`; não inferir correspondências por ordem ou semelhança
- antes da confirmação, provar que todas as linhas originais e compensatórias têm exactamente um par
- confirmar o cabeçalho e aprovar a relação na mesma transacção; resolver dependências em que o original era dependente
- bloquear reversão parcial, segunda reversão do mesmo cabeçalho e reversão com dependências activas

## 6.10 Operação crítica: fecho de inventário

A contagem permanece em `inventario_sessao` e `inventario_contagem`; não gera directamente movimento `inventario` com impacto no saldo. A sessão captura watermark do livro no início e no fecho. Cada linha fixa o seu próprio `sequencia_contagem`, `contado_em` e saldo esperado calculado até essa sequência, permitindo que movimentos continuem a ocorrer durante a contagem sem misturar momentos diferentes.

Fluxo:

1. abrir sessão e capturar `corte_inicial_sequencia` no mesmo snapshot transaccional;
2. ao registar cada quantidade física, capturar `sequencia_contagem` e calcular o esperado do livro até essa sequência na mesma transacção;
3. calcular `diferenca_escala = quantidade_contada_escala - quantidade_esperada_escala` e validar a contagem;
4. diferença zero não gera divergência; diferença não-zero gera uma única `inventario_divergencia` com o mesmo delta;
5. rever e autorizar a divergência; não ajustar stock automaticamente;
6. no fecho, capturar `corte_final_sequencia` e exigir que todas as contagens/divergências estejam em estados finais.

Contagens validadas e snapshots são imutáveis. Sessão fechada não é reaberta para editar ou apagar contagens/ajustes; nova verificação usa nova sessão.

## 6.11 Operação crítica: aplicação de ajuste

- só depois de revisão/autorização registada em `ajustes_estoque`;
- delta positivo gera `ajuste_pos` com destino e quantidade absoluta; delta negativo gera `ajuste_neg` com origem e quantidade absoluta;
- revalidar saldo corrente na transacção de confirmação, mas aplicar apenas o delta da contagem, nunca substituir o saldo corrente pelo valor físico antigo;
- movimentos posteriores à sequência da contagem permanecem no livro e no saldo;
- o movimento de ajuste contém exactamente uma linha, ligada explicitamente em `ajustes_estoque.movimento_linha_id`, com produto/lote/localização idênticos à contagem e quantidade absoluta igual ao delta;
- confirmar movimento, aprovar ajuste, resolver divergência e auditar na mesma transacção;
- rejeição da divergência não produz movimento nem altera stock.

## 6.12 Operação crítica: alteração de permissões

- autenticar e validar que o actor está activo;
- validar autorização específica para gerir utilizadores, perfis e permissões, sem inferir poderes pelo rótulo `admin`;
- executar alteração e evento append-only de auditoria na mesma transacção;
- registar actor, utilizador-alvo, permissões/perfis afectados, valores anteriores e novos, resultado e motivo quando aplicável;
- impedir alteração silenciosa, auto-elevação ou remoção de controlos críticos; autoaprovação fica desactivada e a segunda aprovação segue a política de risco PO-05;
- se a auditoria ou qualquer validação falhar, fazer rollback integral;
- não permitir editar/apagar eventos de auditoria através desta operação.

## 6.12A Autorização de operações críticas

- obter o actor da sessão autenticada e revalidar estado activo e permissão no instante da confirmação;
- validar o escopo operacional (estabelecimento/armazém/localização) assim que o modelo de escopo for definido; até lá, não presumir acesso universal;
- exigir autorização positiva inequívoca; conflitos de concessões/negações não podem ser resolvidos por suposição;
- para ajustes, reversões, override FEFO/validade, gestão de permissões, backup/restauro e exportação, registar a autorização efectivamente avaliada e o resultado;
- quando houver aprovação separada, identificar solicitante e aprovador distintos, impedir que o solicitante aprove a própria operação e confirmar operação, aprovação e auditoria atomicamente;
- a segunda aprovação segue os casos de risco PO-05; não activar autoaprovação nem bypass de emergência na V1.0.

## 6.13 Riscos e mitigação

### Atomicidade

- usar `BEGIN IMMEDIATE` em casos críticos
- confirmar no final da transação

### Consistência

- validação de dados e de estado antes da gravação
- constraints no SQLite e validações em camada de domínio

### Integridade referencial

- `ON DELETE RESTRICT` ou equivalente
- registos históricos nunca apagados sem registo explícito

### Idempotência e eventos offline

- `offline_eventos.external_id` identifica o evento lógico e permanece igual em todas as repetições; `envelope_sha256` cobre external_id, dispositivo, sequência, entidade, acção, versão, payload e metadados originais source_clock/created_at.
- mesma chave e mesmo hash devolvem o resultado anterior; mesma chave com hash diferente ou sequência local colidida gera `offline_eventos_conflitos`, sem reaplicar efeitos.
- preservar evento e ack original se já estiver `processado`; se ainda não foi processado, marcar o original `suspeito` e bloquear a fila do dispositivo.
- `referencia_externa` é metadado de origem, não idempotency key; não deduplicar apenas por esse campo.
- cada instalação mantém `dispositivo_id` e `sequencia_local` monotónica; processar em ordem dentro do dispositivo, sem inferir ordem global a partir do relógio.
- alterações locais de negócio e inserção do evento de sincronização são uma única transacção Room.
- worker usa lease exclusiva, token, tentativas e backoff; lease expirada pode ser recuperada sem duplicar efeitos; token antigo não pode finalizar.
- processar sequência N+1 apenas depois de N estar `processado`; estado `falhou` ou `suspeito` bloqueia eventos posteriores do mesmo dispositivo até revisão.
- sincronização remota futura exige o mesmo contrato idempotente no servidor; resposta perdida deve poder ser repetida com a mesma chave/hash e devolver o resultado já aceite.
- movimentos confirmados não podem ser actualizados/apagados por replay; usar reversão/ajuste explícito.

### Ciclo de backup

1. autenticar actor e exigir permissão específica;
2. capturar snapshot SQLite consistente usando API/procedimento de backup compatível com WAL;
3. gerar DEK aleatória exclusiva para o backup;
4. para exportação SAF, exigir palavra-passe própria do backup (nunca o PIN de login), derivar KEK de 32 bytes por PBKDF2-HMAC-SHA256 e envolver a DEK com AES-256-GCM; salt e nonce de wrapping são aleatórios e próprios; para cópia local/pré-restauro, envolver a DEK com chave não exportável Android Keystore;
5. cifrar o snapshot com AES-256-GCM usando nonce distinto; autenticar cabeçalho binário canónico versionado por AAD, com rótulos de domínio separados para wrapping e payload; tag candidata de 128 bits;
6. escrever envelope para destino temporário, fechar o ficheiro e calcular SHA-256 sobre os bytes finais;
7. validar tag GCM, AAD, formato, tamanho, hash, versão de schema/aplicação e, após decifragem em staging protegido, `PRAGMA integrity_check` e `PRAGMA foreign_key_check`;
8. só depois promover o ficheiro ao destino final e marcar manifesto como validado;
9. registar resultado e auditoria; falha não promove ficheiro parcial nem elimina backup anterior válido.

### Ciclo de restauração

1. exigir permissão específica e confirmação reforçada; registar actor e origem;
2. para backup SAF, solicitar a palavra-passe própria e validar derivação, envelope, AAD e tags GCM sem tocar na base activa;
3. para cópia local, obter a chave não exportável Android Keystore; se a chave estiver indisponível, bloquear sem alterar a base activa;
4. criar e verificar cópia pré-restauro local cifrada com Android Keystore;
5. decifrar para staging protegido e validar hash, formato, versão/compatibilidade, `integrity_check` e `foreign_key_check`;
6. apresentar resumo e exigir confirmação explícita antes da troca;
7. fechar conexões, gerir WAL/SHM e efectuar substituição controlada/atómica;
8. reabrir a base, validar novamente e confirmar o resultado;
9. manter a cópia pré-restauro e o manifesto original; registar sucesso/falha e permitir recuperação da base anterior.

### Recuperação após falha

- transação incompleta não persiste parcialmente;
- eventos offline permanecem em `offline_eventos` e não são descartados por uma restauração sem política explícita de reconciliação;
- base original só deve ser substituída depois de validação explícita do staging e preservação da cópia pré-restauração;
- falha em qualquer etapa antes da confirmação mantém a base activa anterior e não marca a restauração como concluída;
- uma cópia local no mesmo dispositivo não é considerada protecção contra perda, roubo ou avaria desse dispositivo.

## 6.14 Reconciliacao do saldo

A tabela de saldo ou projeção deve ser cache derivado e reconcilável.

O processo recorre a:

- histórico de movimentos confirmados
- estados de transferências
- ajustes confirmados
- divergências resolvidas

Se houver divergência entre cache e histórico, o histórico permanece a fonte de verdade.


## 6.15 Escopo de propriedade e transferência V1.0

### Regra de estabelecimento único por operação

Cada movimento confirmado opera dentro de um único estabelecimento. O produto de cada linha e a localização preenchida (origem ou destino) devem resolver para o mesmo estabelecimento. Se um movimento tiver várias linhas, todas devem resolver para esse mesmo estabelecimento; misturar produtos ou localizações de estabelecimentos diferentes é proibido.

O lote é sempre subordinado ao produto. O estoque inicial e o inventário são subordinados a um armazém que pertence ao estabelecimento da sessão. A localização de cada item/contagem deve estar nesse armazém; uma localização de outro armazém nunca pode ser usada, mesmo que pertença ao mesmo estabelecimento.

### Cardinalidade de transferência

Na V1.0, um agregado de transferência contém um único produto, mas pode conter vários lotes e linhas distribuídas por várias localizações do mesmo armazém. A saída usa um único armazém de origem e a entrada um único armazém de destino. Os armazéns devem ser diferentes e pertencer ao mesmo estabelecimento do produto.

A quantidade do agregado é a soma das linhas do produto. Na recepção, comparar saída e entrada por lote, quantidade-base exacta e apresentação/conversão/snapshot, além da soma total. Não compensar falta de um lote com excesso de outro. Qualquer divergência bloqueia a confirmação integral da recepção.

Transferência multi-produto e transferência entre estabelecimentos ficam fora da V1.0. Uma necessidade futura dessas operações exige modelagem própria, incluindo linhas de transferência ou mapeamento de produtos entre estabelecimentos, e nova revisão de integridade.


### Reversão de transferência

Uma transferência é uma operação de duas pernas e não pode ser desfeita parcialmente. A reversão cria dois cabeçalhos compensatórios, um para a saída e outro para a entrada, ambos associados ao mesmo `transferencia_id`, com relação e mapa de linhas próprios. As duas reversões, a aprovação das relações e a mudança do agregado para `revertida` ocorrem numa única transacção Room. Até o agregado chegar a `revertida`, as linhas compensatórias das pernas de transferência não entram no cálculo do saldo. Qualquer falha faz rollback de toda a operação.

Antes de reverter, ambas as pernas devem estar sem dependências `saldo` activas. Os movimentos dependentes são revertidos primeiro, em ordem inversa; não há cascata automática.


### Formação de dependências de saldo

Ao confirmar um movimento normal (não `reversao`), a mesma transacção procura movimentos já confirmados com intersecção em pelo menos um balde de stock: mesmo produto, lote comparado com `IS` e mesma localização efectiva (origem ou destino). Para cada cabeçalho anterior que intersecte qualquer linha nova, regista uma relação `movimento_dependencias` de tipo `saldo` e estado `ativa`. A política é deliberadamente conservadora: basta uma intersecção para bloquear a reversão do cabeçalho anterior. Quando um movimento dependente é integralmente revertido, as relações em que ele é `movimento_dependente_id` passam a `resolvida`. Assim, a reversão avança do evento mais recente para o mais antigo, sem cascata.


### Ordem e conflitos entre dispositivos

A sequência local só é comparável dentro do mesmo `dispositivo_id`. Eventos de dispositivos diferentes podem chegar fora de ordem; o serviço remoto futuro deve atribuir ordem de aceitação e validar o saldo corrente na transacção do servidor. Se o movimento ficar inválido por concorrência ou saldo insuficiente, marcar como `suspeito` para reconciliação; nunca sobrescrever com last-write-wins. O transporte/servidor de sincronização não é declarado implementado nesta fase.


### Política FEFO e lotes sem validade

A consulta de alocação considera apenas lotes com saldo positivo na origem e estado elegível. Ordena primeiro lotes com `data_validade` preenchida pela menor data; lotes sem validade ficam depois. Empates são resolvidos pela primeira sequência positiva do livro para o lote (FIFO) e, por fim, pelo ID do lote. A sugestão FEFO não mistura lotes: cada lote gera linha própria. Override manual fica registado no mesmo movimento/auditoria com utilizador, motivo e permissão.


- `sequencia_local` da outbox é por dispositivo; `sequencia_livro` é a ordem de confirmação na base local. São domínios de sequência distintos e não comparáveis.

- Evento outbox e conflito são históricos: não apagar eventos; após `processado`, preservar imutavelmente o ack e instante. Conflitos guardam envelope recebido e só admitem resolução auditada.


## 6.16 Abertura inicial — PO-03

A sessão de abertura é um rascunho único até confirmação. Cada linha contabilística tem quantidade estritamente positiva, produto válido e localização activa pertencente ao armazém da sessão; se houver sector definido na sessão, a localização tem de pertencer a esse sector. Linha com zero é rejeitada e omitida; quantidade negativa é proibida. A sessão sem pelo menos uma linha positiva não confirma. A confirmação revalida todos os itens e, numa única transacção, cria o movimento saldo_inicial, as linhas, os vínculos 1:1 item→linha e a auditoria. Falha em qualquer validação faz rollback integral. Correcções após confirmação são novos movimentos autorizados, nunca reabertura da sessão.

## 6.17 Autorização e segunda aprovação — PO-04/PO-05

A permissão é calculada por actor activo + capacidade explícita + escopo de estabelecimento e, quando aplicável, armazém/sector. A negação explícita prevalece sobre concessões directas e por perfil. A decisão é revalidada dentro da transacção imediatamente antes de escrever. Operações protegidas exigem solicitante e aprovador distintos; a aprovação vincula-se ao payload congelado e qualquer alteração material exige nova aprovação. Sem actor autorizado, escopo demonstrável ou aprovação exigida, não há efeito contabilístico. Não se inventam limiares numéricos.


## 6.18 Contenção de saldo negativo — baseline V1.0

Antes de confirmar qualquer débito, a transacção de escrita recalcula o saldo canónico do balde produto/lote/localização. Se o resultado ficar abaixo de zero, rejeitar toda a operação sem confirmar cabeçalho, linhas ou sequência de livro. A regra aplica-se a saída, transferência expedida, perda, desperdício, ajuste negativo e reversão. Uma ocorrência física que exceda o saldo contabilístico é registada como incidente/auditoria sem efeito no livro, até investigação; a regularização posterior limita-se ao saldo contabilístico demonstrado e não fabrica quantidade negativa.

## 6.19 Lote vencido — baseline V1.0

A data de validade é inclusiva até ao fim do dia local. Depois desse dia, o lote não pode ser seleccionado para saída ou transferência normal e não existe override genérico na V1.0. A escolha manual fora da ordem FEFO só é permitida entre lotes ainda elegíveis, com permissão, motivo e auditoria. Perdas e reversões preservam o histórico, mas continuam sujeitas à regra de saldo não negativo.


## 6.20 Fluxo de custódia, divergência e devolução — DEC-FIS-TRANSIT-03/04

### Criação e expedição

1. Criar `transferencias_estoque` em `agendada`, validando produto, origem/destino distintos e mesmo estabelecimento. Ainda não existe movimento nem localização transitória; cancelamento neste estado não afecta stock.
2. Ao expedir, iniciar transacção de escrita, recalcular saldo por produto/lote/localização e validar quantidade suficiente.
3. Na mesma transacção, criar localização transitória exclusiva no armazém de sistema, criar o cabeçalho/linhas de saída, preencher os vínculos do agregado, confirmar o movimento e atribuir sequência do livro.
4. A linha confirmada debita a localização física de origem e credita a localização transitória. Registar etapa `expedicao` e auditoria. Qualquer falha faz rollback integral.
5. A transferência pode passar de `expedida` a `em_transito`; esta mudança é operacional e não produz novo efeito no livro.

### Recepção integral

6. Antes de receber, validar que não existe divergência aberta e que todas as quantidades/lotes observados coincidem exactamente com a expedição.
7. Criar o cabeçalho/linhas de entrada apenas nesta fase. Na mesma transacção, debitar a localização transitória, creditar a localização física de destino, confirmar o movimento, atribuir sequência, fechar o agregado como `recebida`, registar etapa e auditoria.
8. Não existe recepção parcial na V1.0. Se qualquer quantidade/lote divergir, não criar movimento de entrada nem alterar saldo.

### Divergência e recontagem

9. Registar `transferencia_divergencias` e todas as `transferencia_divergencia_itens` por produto/lote, com quantidades enviadas e observadas, motivo e actor. Uma divergência aberta muda a transferência para `em_divergencia`; toda a quantidade contabilística continua na localização transitória.
10. A recontagem integral só fecha a divergência se todos os lotes e quantidades coincidirem exactamente com o livro da expedição e não existir avaria. Divergência documental pode fechar por correcção documental com evidência auditável, desde que a contagem física integral coincida. Registar evento append-only; depois, permitir o fluxo normal de recepção integral.
11. Se a diferença persistir, manter a divergência aberta. Não criar perda, ajuste, crédito parcial ou baixa automática. A V1.0 não encerra diferenças sem reconciliação física integral ou devolução integral.

### Devolução/rejeição após expedição

12. Pedido de devolução muda a transferência para `devolucao_pendente`; o stock permanece no trânsito e não pode ser cancelado nem debitado novamente.
13. Confirmar fisicamente o retorno integral à origem. Na mesma transacção, criar movimento `reversao` que inverte exactamente a perna de saída (trânsito→origem), criar relação `revertes_movimento`, preencher `movimento_devolucao_id`, fechar eventual divergência como `devolucao_integral`, mudar o agregado para `rejeitada`, registar etapa e auditoria.
14. Se a mercadoria não regressar integralmente, a transferência permanece em divergência/devolução pendente; não confirmar rejeição nem inventar saldo.

### Reversão após recepção

15. Depois de `recebida`, não usar rejeição nem cancelamento. Uma reversão exige aprovação e compensação integral das duas pernas originais, na ordem inversa: destino→trânsito (reversão da entrada), depois trânsito→origem (reversão da saída).
16. As duas compensações, relações 1:1, estado `revertida` e auditoria são atómicas. Qualquer falha faz rollback de ambas; o movimento original permanece no histórico.

### Regras invariantes

- Cancelamento só em `agendada`; depois da expedição, apenas recepção integral, devolução integral ou reversão integral pós-recepção.
- O destino nunca recebe saldo antes da recepção integral confirmada.
- A localização transitória é imutável e exclusiva da transferência.
- Etapas, divergências e itens de divergência não são apagados; a trilha é append-only.
- Uma divergência aberta bloqueia recepção, devolução parcial e qualquer ajuste automático.
- Cada transição revalida actor/permissão/escopo, estado anterior, movimentos, quantidades, lotes e saldo dentro da transacção de escrita.



A especificação técnica do perfil candidato, envelope, AAD, codificação de palavra-passe, benchmark e limites de streaming encontra-se em `14-validacao-tecnica-criptografia-backup.md`; os valores numéricos ainda não estão congelados.
