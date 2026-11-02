# 05. Regras de integridade e constraints

## 5.1 Princípio geral

A base deve garantir que qualquer operação de negócio seja consistente, auditável e reversível. O sistema deve rejeitar operações que violam regras de domínio e preservar o histórico do que já foi confirmado.

## 5.2 Regras de integridade por domínio

### Quantidades e precisão

- nenhuma quantidade em stock deve ser armazenada em `FLOAT`, `DOUBLE` ou `REAL`
- a partir da V1.0, o valor decimal exacto deve ser representado em `INTEGER` escalado por `1000`, permitindo no máximo 3 casas decimais na unidade-base
- a quantidade original deve ser interpretada sem perda e convertida para inteiro escalado antes de qualquer cálculo
- caso uma conversão não produza um quociente inteiro exacto na escala permitida, a operação falha sem arredondamento ou truncamento
- os cálculos intermediários devem usar `BigInteger`; antes de persistir, validar que cada resultado cabe no intervalo SQLite `INTEGER` assinado de 64 bits (`-9223372036854775808` a `9223372036854775807`)
- o saldo nunca deve ser calculado fora do contexto do histórico de movimentos

### Conversões

- `conversoes_produto` guarda o factor directo e positivo de unidades-base por unidade de apresentação como fracção `fator_numerador / fator_denominador`
- cada conversão deve referenciar uma apresentação do mesmo produto; esta regra é garantida por FK composta `(produto_id, apresentacao_id)` para `(produto_id, id)` em `apresentacoes_produto`
- em `movimento_linhas`, apresentação e conversão são opcionais apenas em conjunto: ambas NULL para operação directa na unidade-base, ou ambas preenchidas; nunca aceitar apenas uma delas
- quando preenchidas, as FKs compostas `(produto_id, apresentacao_id)` e `(produto_id, apresentacao_id, conversao_id)` garantem a propriedade da apresentação e da conversão pelo mesmo produto da linha
- as colunas referenciadas no lado pai devem possuir chaves UNIQUE compostas na mesma ordem das colunas da FK; não basta que os IDs isolados existam
- numerador e denominador devem ser inteiros positivos e a fracção deve estar reduzida (máximo divisor comum igual a 1); a aplicação valida esta condição antes da gravação
- fórmula: `quantidade_base_escala = (quantidade_apresentacao_escala * fator_numerador) / fator_denominador`; a divisão deve ser exacta e o resultado inteiro
- exemplo: 1 caixa = 12 unidades-base corresponde a `12/1`; 1 apresentação = meia unidade-base corresponde a `1/2`
- conversões entre dimensões incompatíveis devem ser rejeitadas sem regra específica validada
- quando `conversao_id` está preenchido, o snapshot deve guardar numerador e denominador positivos e iguais ao factor efectivamente aplicado; quando `conversao_id` é NULL, ambos os campos de snapshot devem ser NULL
- a versão, o factor e os campos do snapshot usados no movimento confirmado são imutáveis

### Movimentos

- `movimentos_estoque` é a fonte principal do livro de stock
- todo cabeçalho é criado em `rascunho`; a confirmação só ocorre depois de existir pelo menos uma linha válida em `movimento_linhas`
- `movimento_linhas` detalha a parcela do movimento, mas não substitui a entidade mãe
- cabeçalhos sem linhas podem permanecer em `rascunho` ou ser cancelados, mas nunca podem ser confirmados nem participar no saldo
- linhas só podem ser inseridas, alteradas ou removidas enquanto o movimento pai estiver em `rascunho`; após sair desse estado, o detalhe é imutável e correcções são registadas por evento compensatório
- `quantidade_escala`, `fator_snapshot_numerador` e `fator_snapshot_denominador` não devem mudar após confirmação
- idempotência de cada pedido/evento é protegida por `offline_eventos.external_id` e `envelope_sha256`; `external_id` de entidades de negócio permanece único na respectiva tabela.
- `entrada`, `transferencia_entrada`, `ajuste_pos` e `saldo_inicial` exigem destino preenchido e origem NULL
- `saida`, `transferencia_saida`, `perda`, `desperdicio` e `ajuste_neg` exigem origem preenchida e destino NULL
- `inventario` fica reservado para compatibilidade histórica; novas contagens usam `inventario_sessao`/`inventario_contagem`, e só uma divergência aprovada gera movimento `ajuste_pos` ou `ajuste_neg`
- `reversao` exige movimento original confirmado e reversão total; cada linha compensatória tem de estar ligada à linha original por `reversao_linhas`, mantendo produto, lote, quantidade, apresentação/conversão e snapshots, e invertendo exactamente origem/destino

### Abertura de stock

- `estoque_inicial_item` é a origem documental da abertura, mas não pode ser somado directamente ao saldo depois de existir o movimento `saldo_inicial`.
- Vínculos referenciais candidatos definidos: estoque_inicial_sessao.movimento_id UNIQUE → movimentos_estoque.id; estoque_inicial_item.movimento_linha_id UNIQUE → movimento_linhas.id. Triggers provam que o cabeçalho é saldo_inicial e que cada linha pertence ao movimento da sessão.
- A confirmação deve validar, NULL-safe, produto e lote, localização, quantidade normalizada, estabelecimento/armazém/sector, tipo do cabeçalho e actor; rejeitar linhas extra, em falta ou duplicadas.
- Sessão, cabeçalho, linhas, vínculos e auditoria confirmam numa única transacção. Repetição idempotente devolve o resultado anterior; não cria novo movimento de abertura.
- PO-03: itens de quantidade zero são rejeitados e não são persistidos; cada item válido tem quantidade positiva e, após confirmação, movimento_linha_id NOT NULL.
- PO-03 fechada: `estoque_inicial_item.localizacao_id` é NOT NULL para toda linha positiva; zero é rejeitado e não cria movimento.

### Transferências

- a operação de transferência deve ser atómica entre origem e destino
- `transferencias_estoque` define o agrupamento lógico da operação
- o trânsito é um balde de custódia representado por localização lógica exclusiva da transferência dentro de armazém de sistema do mesmo estabelecimento; o saldo continua derivado do livro, não de tabela paralela
- origem e destino devem manter ligação explícita ao mesmo `transferencia_id`
- o cabeçalho de saída deve ser exactamente `movimento_saida_id` e ter tipo `transferencia_saida`; o cabeçalho de entrada deve ser exactamente `movimento_entrada_id` e ter tipo `transferencia_entrada`
- a recepção só pode ser confirmada se a saída correspondente estiver confirmada e as linhas coincidirem por produto, lote (incluindo NULL), quantidade-base e apresentação/conversão; a localização de destino da entrada não pode ser a mesma localização de origem da saída;
- a quantidade expedida e ainda não recebida fica na localização transitória exclusiva ligada à transferência e permanece reconciliável por produto/lote; o balde é excluído da disponibilidade física normal
- a soma das quantidades expedidas e recebidas por produto/lote deve coincidir; não permitir recepção superior nem inferior sem processo explícito de divergência e ajuste

### Inventário

- contagem, divergência e ajuste são eventos distintos
- a contagem não deve reescrever o saldo histórico nem ser lançada como movimento `inventario` com impacto directo no saldo
- o ajuste deve preservar o corte da sessão e revalidar movimentos posteriores
- diferenças positivas aprovadas geram `ajuste_pos` com destino; diferenças negativas aprovadas geram `ajuste_neg` com origem

### Localizações por tipo de movimento

- A regra depende de `movimentos_estoque.tipo_movimento`, embora as localizações estejam em `movimento_linhas`; por isso, não pode ser garantida por `CHECK` simples na tabela filha.
- Para `entrada`, `transferencia_entrada`, `ajuste_pos` e `saldo_inicial`, exigir origem NULL e destino não-NULL.
- Para `saida`, `transferencia_saida`, `perda`, `desperdicio` e `ajuste_neg`, exigir origem não-NULL e destino NULL.
- Para `reversao`, validar por linha a inversão exacta através de `reversao_linhas`; não inferir pares por ordem, produto ou semelhança de valores e não aceitar localização arbitrária.
- Rejeitar localizações inactivas no momento da confirmação e validar que produto, armazém e localização pertencem ao mesmo estabelecimento/escopo operacional.
- `inventario` não é um movimento de stock confirmado em novos registos; a contagem fica nas tabelas de inventário e o ajuste aprovado usa `ajuste_pos`/`ajuste_neg`.

### Lotes e validade

- `produtos.exige_lote=1` exige `lote_id` em novas linhas de entrada, saída, transferência, estoque inicial e inventário; quando 0, o lote continua opcional. A regra é aplicada na confirmação, não retroactivamente sobre movimentos históricos.
- Antes de alterar `exige_lote` de 0 para 1, verificar saldo positivo sem lote; se existir, bloquear a alteração até reconciliação explícita, para não deixar stock sem rastreabilidade.
- `data_validade` usa ISO `YYYY-MM-DD` e é inclusiva até ao fim do dia; lote é vencido quando a data local no momento de confirmação for posterior à validade. Não confiar apenas em `estado='vencido'`, pois a data pode ter passado sem actualização do estado.
- Lote vencido, bloqueado ou fechado bloqueia `saida` e `transferencia_saida` normais. Não existe override genérico para lote vencido na V1.0; lote bloqueado/fechado também não admite override normal. Perdas, desperdícios, ajustes e reversões continuam sujeitos à disponibilidade do saldo e à autorização própria.
- Entrada de lote já vencido pode ser registada para não perder a realidade recebida, mas o lote deve ficar `vencido`/indisponível para saída normal. Lote bloqueado mantém o bloqueio após entrada/transferência.
- FEFO é a ordem padrão de sugestão/alocação: menor `data_validade` primeiro; lotes sem validade depois dos datados; desempate FIFO pela primeira sequência positiva do livro e depois `lotes_produto.id`. Se o utilizador escolher outro lote elegível, exigir autorização de override, motivo e auditoria.
- Linhas com lotes diferentes permanecem separadas; nunca compensar falta de um lote com excesso de outro.
- `quantidade_ativa_escala` em `lotes_produto` é cache/projecção; o livro confirmado continua a ser a fonte de verdade e a cache deve ser reconciliável.

### Concorrência e saldo disponível

- Toda confirmação que debite stock deve obter a transacção de escrita antes de ler o saldo; calcular novamente o saldo canónico do balde dentro da mesma transacção que insere linhas e confirma o cabeçalho.
- Não aceitar validação de saldo feita apenas na UI, num ViewModel ou numa leitura anterior à transacção.
- Confirmações concorrentes para o mesmo balde devem ser serializadas pelo mecanismo de escrita SQLite/Room; a segunda confirmação reavalia o saldo já actualizado pela primeira.
- Se o saldo disponível for insuficiente, rejeitar a confirmação integralmente, sem sequência de livro, linhas confirmadas, actualização de cache ou evento de auditoria de sucesso.
- A atribuição de `sequencia_livro` e a confirmação do cabeçalho devem ocorrer na mesma transacção; UNIQUE protege colisões de sequência, mas não substitui a validação concorrente de saldo.

### Saldo negativo

- Política V1.0: nenhum movimento de débito pode produzir saldo negativo, incluindo saída, transferência expedida, perda, desperdício, ajuste negativo ou reversão. A confirmação que exceda o saldo disponível é rejeitada integralmente dentro da transacção. Uma ocorrência física superior ao saldo contabilístico é registada como incidente/auditoria sem efeito no livro até investigação e reconciliação; nunca se usa saldo negativo para representar a diferença.
- Qualquer futura excepção exige decisão específica, tipos de movimento abrangidos, permissões, limites, motivo, actor, auditoria e regras de aprovação/reconciliação; não faz parte da V1.0.

### Usuários e permissões

- `admin` não concede poderes críticos por omissão; o nome/código do perfil nunca substitui uma permissão explícita.
- Validar autorização no ponto de confirmação, dentro da mesma transacção que grava a operação crítica; não confiar apenas em menus, UI, ViewModel ou permissões carregadas anteriormente.
- O utilizador tem de estar activo; a permissão tem de existir e estar activa; qualquer perfil usado na decisão tem de estar activo. Utilizador bloqueado/inactivo, permissão inactiva ou perfil inactivo não autoriza a operação.
- Aplicar princípio fail-closed: ausência de autorização positiva inequívoca significa rejeição. Não inferir permissões a partir do cargo, nome de perfil ou comportamento visual da aplicação.
- **Precedência ainda por decidir:** `usuario_permissoes.valor=0`, concessões directas e concessões herdadas de vários perfis podem entrar em conflito. Não assumir que uma negação directa substitui uma concessão de perfil, nem o inverso, antes de existir regra formal de precedência e testes.
- **Escopo ainda por decidir:** `usuario_permissoes` não contém estabelecimento/armazém/sector. Não assumir que uma permissão global autoriza automaticamente todos os estabelecimentos ou localizações; definir o âmbito e a forma de o persistir antes da aprovação física.
- Alterações a permissões/perfis e acções críticas devem registar actor, alvo, autorização avaliada, resultado, motivo quando aplicável e contexto suficiente em auditoria append-only.
- A operação de negócio e o respectivo evento de auditoria devem confirmar na mesma transacção; se a auditoria obrigatória falhar, a operação também faz rollback.
- Nenhum evento de auditoria pode ser actualizado ou apagado por operações normais. Eventos autenticados exigem actor válido; eventos sem utilizador devem identificar explicitamente origem de sistema/recuperação.
- Nunca incluir credenciais, PIN, hashes de senha, tokens ou segredos em payloads de auditoria.

## 5.3 Constraints recomendadas

### Quantidades

- `CHECK(quantidade_escala >= 0)` para valores de stock em movimento normal, salvo casos explícitos de diferença positiva/negativa
- `CHECK(precisao_decimal BETWEEN 0 AND 3)`
- `CHECK(fator_numerador > 0)`
- `CHECK(fator_denominador > 0)`
- `CHECK(fator_snapshot_numerador IS NULL OR fator_snapshot_numerador > 0)`
- `CHECK(fator_snapshot_denominador IS NULL OR fator_snapshot_denominador > 0)`
- em `movimento_linhas`, exigir o par de snapshot completo: `CHECK((conversao_id IS NULL AND fator_snapshot_numerador IS NULL AND fator_snapshot_denominador IS NULL) OR (conversao_id IS NOT NULL AND fator_snapshot_numerador IS NOT NULL AND fator_snapshot_denominador IS NOT NULL))`

### Estados

- `CHECK(estado IN ('rascunho','confirmado','cancelado','pendente_revisao','revertido'))` em `movimentos_estoque`
- `movimentos_estoque.estado` deve ter `DEFAULT 'rascunho'`; rejeitar INSERT com `estado = 'confirmado'` por trigger `BEFORE INSERT`
- trigger `BEFORE UPDATE OF estado` deve rejeitar a transição para `confirmado` quando não existir qualquer linha em `movimento_linhas` com `movimento_id = OLD.id`; abortar com `RAISE(ABORT, 'movimento_sem_linhas')`
- permitir cabeçalhos sem linhas apenas enquanto `rascunho` ou quando cancelados; nenhum cabeçalho sem linhas pode chegar a `confirmado`
- triggers `BEFORE INSERT`, `BEFORE UPDATE` e `BEFORE DELETE` em `movimento_linhas` devem rejeitar a escrita quando o movimento pai não estiver em `rascunho`, usando `RAISE(ABORT, 'movimento_fechado')`; no UPDATE, verificar tanto o movimento pai antigo como o novo
- a confirmação e a gravação de todas as linhas devem ocorrer na mesma transacção de escrita; a transição final do cabeçalho para `confirmado` é o último passo dessa transacção
- `CHECK(estado IN ('agendada','expedida','em_transito','recebida','cancelada','rejeitada'))` em `transferencias_estoque`
- `CHECK(estado IN ('aberta','em_contagem','fechada','reaberta','cancelada'))` em `inventario_sessao`; `reaberta` fica reservado/legado e é proibido nos novos fluxos V1.0.
- `aberta` corresponde ao rascunho e `em_contagem` à recolha activa; `submetida` e `em_revisao` são estados operacionais derivados das contagens/divergências, não valores desta coluna.
- A transição para `fechada` é terminal na V1.0: triggers devem rejeitar qualquer tentativa posterior de alterar estado ou snapshots da sessão; nova conferência cria nova sessão. `cancelada` também é terminal.

### Relacionamentos

- `CHECK((apresentacao_id IS NULL AND conversao_id IS NULL) OR (apresentacao_id IS NOT NULL AND conversao_id IS NOT NULL))` em `movimento_linhas`
- A identidade lógica única de `movimento_linhas` é `(movimento_id, produto_id, lote_id, localizacao_origem_id, localizacao_destino_id, apresentacao_id, conversao_id)`; todos os componentes são comparados também quando NULL.
- Não usar `UNIQUE` simples sobre esta combinação para garantir unicidade NULL-safe: no SQLite, NULLs são considerados distintos em constraints e índices UNIQUE.
- Criar trigger `BEFORE INSERT` e trigger `BEFORE UPDATE OF movimento_id, produto_id, lote_id, localizacao_origem_id, localizacao_destino_id, apresentacao_id, conversao_id`; ambos procuram outra linha com igualdade NULL-safe (`coluna_existente IS NEW.coluna`) em todos os sete componentes e abortam com `RAISE(ABORT, 'movimento_linha_duplicada')` se houver correspondência.
- No trigger de UPDATE, excluir a própria linha usando `id <> NEW.id`; a verificação deve abranger qualquer outra linha, independentemente do seu estado, para não permitir duplicação por alteração posterior.
- `UNIQUE(produto_id, id)` em `apresentacoes_produto`, para suportar a FK composta de propriedade do produto
- `UNIQUE(produto_id, apresentacao_id, id)` em `conversoes_produto`, para suportar a FK composta de propriedade do produto
- FK composta `conversoes_produto(produto_id, apresentacao_id) -> apresentacoes_produto(produto_id, id)`
- FK composta `movimento_linhas(produto_id, apresentacao_id) -> apresentacoes_produto(produto_id, id)`
- FK composta `movimento_linhas(produto_id, apresentacao_id, conversao_id) -> conversoes_produto(produto_id, apresentacao_id, id)`
- as FKs compostas devem usar a mesma ordem de colunas das chaves UNIQUE referenciadas; manter índices nas colunas filhas para suportar verificações e joins
- Triggers `BEFORE INSERT` e `BEFORE UPDATE` em `movimento_linhas` devem consultar o cabeçalho pai e rejeitar combinações de origem/destino incompatíveis com `tipo_movimento`; aplicar a matriz descrita na secção 5.2 e abortar com `RAISE(ABORT, 'localizacoes_incompativeis_com_movimento')`.
- A confirmação de cabeçalho `inventario` deve ser rejeitada para novos movimentos; contagem e divergência permanecem no domínio de inventário.
- A confirmação de `transferencia_entrada` deve validar a relação `transferencias_estoque`: `NEW.id = movimento_entrada_id`, o movimento de saída indicado tem tipo `transferencia_saida`, ambos pertencem ao mesmo `transferencia_id`, e a saída está confirmada.
- Antes de confirmar a entrada de transferência, comparar todas as linhas de saída e entrada por produto, lote NULL-safe, quantidade-base, apresentação/conversão; exigir igualdade de quantidades agregadas e destino diferente da origem. Qualquer diferença deve suspender recepção e seguir para divergência/ajuste autorizado, nunca ser aceite silenciosamente.
- A confirmação de `reversao` exige exactamente uma relação `revertes_movimento` do tipo `total`, original confirmado e não anteriormente revertido, e correspondência um-para-um completa em `reversao_linhas`. Validar produto, lote com `IS`, quantidade_escala, quantidade_original, apresentação, conversão, numerador/denominador snapshot e inversão exacta de origem/destino. Rejeitar qualquer linha original ou compensatória sem par. O original permanece no estado `confirmado`; a compensação aprovada é outro evento confirmado e ambos participam no livro, produzindo efeito líquido zero.
- `CHECK(movimento_saida_id <> movimento_entrada_id)` em `transferencias_estoque`
- `CHECK(movimento_original_id <> movimento_reversao_id)` em `revertes_movimento`
- `CHECK((estado = 'confirmado' AND usuario_id IS NOT NULL) OR estado <> 'confirmado')` em movimentos e sessões críticas

## 5.4 Índices críticos

- `(produto_id, data_operacao)` em `movimentos_estoque`
- `(transferencia_id)` em `movimentos_estoque`
- `(lote_id)` em `movimentos_estoque`
- `(estado)` em `transferencias_estoque`
- `(sessao_id, produto_id)` em `inventario_contagem`
- `(entidade, entidade_id, data_evento)` em `auditoria_eventos`
- `(status)` em `offline_eventos`

## 5.5 Regras de unicidade e idempotência

- `offline_eventos.external_id` é a chave idempotente do evento e não muda entre tentativas; `envelope_sha256` detecta reutilização indevida da mesma chave com conteúdo diferente.
- `external_id` nas entidades de negócio é um identificador externo estável, único dentro da respectiva tabela; não presumir unicidade global entre tabelas diferentes.
- `referencia_externa` é referência de negócio/importação, não chave idempotente. Não aplicar UNIQUE isolado nem assumir que valores iguais de origens diferentes representam a mesma operação. Uma futura integração que precise de deduplicar referências exige namespace `origem_externa` e constraint composta.
- Calcular `envelope_sha256` sobre identidade completa e conteúdo imutável do evento, não apenas sobre `payload_json`.
- Para o mesmo `external_id` e mesmo envelope hash, devolver resultado/ack anterior sem reaplicar efeitos. Se a chave for igual com hash diferente, ou `(dispositivo_id, sequencia_local)` colidir com outro evento, inserir `offline_eventos_conflitos`; nunca substituir envelope/resultado original.
- Se evento conflitante ainda não foi processado, marcar o evento original `suspeito`; se já foi `processado`, preservar estado e ack e anexar apenas o conflito.
- Alocar `sequencia_local` a partir de `dispositivos_local.ultima_sequencia + 1` e inserir evento/incrementar contador na mesma transacção Room.
- Worker só pode finalizar com `lease_token` actual. Lease expirada pode ser reclamada; worker antigo não pode confirmar resultado.
- Processar em ordem por dispositivo. Não iniciar N+1 enquanto N não estiver `processado`; `falhou`/`suspeito` bloqueia a fila desse dispositivo até resolução explícita.
- `sequencia_local` (outbox por dispositivo) é distinta de `sequencia_livro` (ordem do livro local); nunca comparar nem usar uma como substituta da outra.
- Criar a alteração local de negócio e o respectivo evento de sincronização na mesma transacção Room; `external_id`, hash e sequência são imutáveis após criação.
- Worker deve adquirir lease exclusiva por transacção, incrementar `tentativas`, processar eventos em sequência por dispositivo e recuperar leases expiradas. Falha transitória usa backoff; conflito de payload/stock requer revisão.
- O servidor futuro deve persistir a mesma chave idempotente, hash e resultado atomicamente. Se a resposta de rede se perder após aceitação remota, a repetição da mesma chave/hash devolve o resultado anterior.
- Movimentos confirmados são append-only: `update`/`delete` offline não podem alterar histórico confirmado; correcção exige evento de reversão/ajuste. Não usar last-write-wins para saldo.

## 5.6C Integridade de backup e restauração

- Uma cópia só pode ser marcada `validado` depois de a escrita terminar, o ficheiro ser fechado e o SHA-256 ser recalculado sobre os bytes finais.
- A cópia tem de representar um snapshot SQLite consistente. Não copiar apenas o ficheiro principal enquanto a base estiver em modo WAL; usar mecanismo de backup SQLite suportado ou procedimento documentado que inclua correctamente WAL/checkpoint e impeça omissão de transacções confirmadas.
- A validação inclui formato/versão suportados, tamanho, SHA-256, `PRAGMA integrity_check` com resultado `ok` e `PRAGMA foreign_key_check` sem violações. Verificar também que o schema é compatível com a aplicação e migrações disponíveis.
- Nunca restaurar directamente sobre a única base activa. Restaurar primeiro para ficheiro temporário/staging, validar integralmente e preservar cópia de segurança da base activa antes da substituição.
- A troca da base activa deve ser controlada e recuperável: fechar instâncias/conexões, tratar ficheiros auxiliares `-wal` e `-shm`, substituir atomicamente quando suportado e reabrir/verificar a base antes de declarar sucesso. Se falhar, manter ou recuperar a base anterior.
- Backup inválido, incompleto, incompatível, com hash divergente ou FKs inválidas nunca substitui a base activa.
- Registar tentativa, actor/origem, ficheiro, hash, versão, resultado, erro técnico redigido e cópia preservada antes da restauração. Não guardar credenciais ou chaves em logs.
- Todo o conteúdo é cifrado com AES-256-GCM. A exportação usa DEK aleatória por backup, envolvida por KEK derivada da palavra-passe via PBKDF2-HMAC-SHA256; salt, parâmetros KDF, nonce e DEK envolvida integram o envelope versionado.
- O cabeçalho/manifesto canónico e os metadados críticos são autenticados como AAD; qualquer alteração deve fazer falhar a verificação GCM antes de disponibilizar dados ou iniciar restauro.
- Cópia local e cópia pré-restauro usam chave não exportável Android Keystore, sem depender da palavra-passe portátil. Não exportar nem registar essa chave.
- SHA-256 continua a detectar corrupção dos bytes finais, mas não substitui a autenticação GCM. Nunca guardar palavra-passe, KEK ou DEK em claro em logs, base de metadados ou telemetria.
- Perfil candidato e gate técnico seguem `14-validacao-tecnica-criptografia-backup.md`: PBKDF2-HMAC-SHA256 baseline 600 000 iterações (não congelada), salt 16 bytes; AES-GCM nonce 12 bytes/tag 16 bytes; cabeçalho binário canónico versionado e AAD com separação de domínio. Exigir validação de limites, codificação Unicode, streaming, compatibilidade API 26+, benchmark e vectores antes de implementar. Perda da palavra-passe exportada ou da chave Keystore correspondente pode tornar a cópia irrecuperável.
- Nunca apagar automaticamente a única cópia conhecida nem eliminar a cópia pré-restauração antes de validação pós-restauro e período de segurança definido.

## 5.6A Integridade da auditoria

- Criar triggers SQLite `BEFORE UPDATE` e `BEFORE DELETE` em `auditoria_eventos`, abortando qualquer alteração ou remoção.
- Operações críticas devem inserir o evento de auditoria na mesma transacção Room/SQLite da alteração de negócio; falha ao inserir auditoria aborta a operação inteira.
- O actor de uma acção autenticada deve ser resolvido da sessão autenticada no momento da confirmação, não aceite livremente de um campo enviado pela UI.
- A auditoria deve distinguir sucesso, rejeição e falha técnica, sem gravar dados secretos nem transformar tentativa rejeitada em operação de negócio confirmada.
- A política de retenção, exportação e acesso à auditoria precisa de definição própria; não conceder permissão de apagar ou editar logs a administradores operacionais.

## 5.6B Regra de preservação histórica

Nenhuma linha de histórico comprovado deve ser alterada em operação normal. A correção passa pela criação de um novo evento associado ao original ou pela compensação explícita.

## 5.7 Risco principal de integridade

O principal risco é ausência de ligação clara entre cabeçalho e detalhe, ou entre movimento e reversão. Isso cria cópias de realidade em tabelas diferentes. A proposta mitiga isso garantindo:

- um livro central em `movimentos_estoque`
- detalhe em `movimento_linhas`
- contexto adicional em `transferencias_estoque`, `revertes_movimento`, `ajustes_estoque`, `movimento_dependencias`
- histórico imutável e ações compensatórias com vínculo explícito


## 5.8 Integridade de propriedade e escopo operacional

As regras desta secção são obrigatórias e complementam as constraints e triggers anteriores.

### Chaves e FKs compostas

- Declarar UNIQUE (estabelecimento_id, id) em armazens, categorias e produtos; UNIQUE (armazem_id, id) em sectores e localizacoes; UNIQUE (produto_id, id) em lotes_produto.
- Em localizacoes, usar FK composta (armazem_id, sector_id) → sectores(armazem_id, id); sector_id NULL continua a representar localização geral.
- Em produtos, usar FK composta (estabelecimento_id, categoria_id) → categorias(estabelecimento_id, id); categoria_id NULL continua permitido.
- Em estoque_inicial_sessao, usar também FK composta (armazem_id, sector_id) → sectores(armazem_id, id) quando sector_id não é NULL.
- Em estoque_inicial_sessao e inventario_sessao, usar FK composta (estabelecimento_id, armazem_id) → armazens(estabelecimento_id, id).
- Em movimento_linhas, estoque_inicial_item e inventario_contagem, usar FK composta (produto_id, lote_id) → lotes_produto(produto_id, id). lote_id NULL é permitido.
- Em transferencia_etapas, usar FKs compostas (armazem_id, sector_id) → sectores(armazem_id, id) e (armazem_id, localizacao_id) → localizacoes(armazem_id, id); complementar com trigger para combinações opcionais em que a FK composta não impõe a regra.
- Não usar ON DELETE CASCADE nas relações históricas; usar RESTRICT/NO ACTION.

### Triggers de pertença entre produto, estabelecimento e localização

Criar triggers BEFORE INSERT e BEFORE UPDATE nas tabelas movimento_linhas, estoque_inicial_item e inventario_contagem:

1. movimento_linhas: obter estabelecimento do produto por produtos.estabelecimento_id; obter estabelecimento das localizações preenchidas por localizacoes.armazem_id → armazens.estabelecimento_id; exigir igualdade. Todas as linhas de um mesmo movimento_id têm de pertencer ao mesmo estabelecimento, mesmo quando cada linha usa uma localização diferente.
2. estoque_inicial_item: produto do mesmo estabelecimento_id da sessão; localização opcional no armazem_id da sessão; se a sessão limitar sector_id, a localização deve pertencer a esse sector. Lote é protegido pela FK composta produto/lote.
3. inventario_contagem: produto do mesmo estabelecimento da sessão; localização obrigatória no armazem_id da sessão. Lote é protegido pela FK composta produto/lote.
4. Os triggers de escrita em rascunho validam propriedade/escopo, mas não devem rejeitar antecipadamente uma localização apenas por estar inactiva; o estado activo é obrigatório e deve ser revalidado na transacção de confirmação, para evitar bloquear a edição de rascunhos e evitar corrida de estado.

Os triggers devem abortar com códigos estáveis, por exemplo produto_localizacao_estabelecimento_incompativel, item_fora_armazem_sessao, contagem_fora_armazem_sessao e localizacao_inactiva. A implementação deve consultar os pais pela chave primária e não confiar em IDs fornecidos pela UI.

## 5.9 Cardinalidade e integridade de transferência V1.0

Decisão técnica desta etapa: um agregado transferencias_estoque movimenta um único produto, com suporte a vários lotes e várias localizações internas em cada armazém. Transferência multi-produto fica fora da V1.0.

- Todas as linhas dos movimentos de saída e entrada devem ter produto_id = transferencias_estoque.produto_id. Triggers BEFORE INSERT/UPDATE em movimento_linhas verificam esta igualdade sempre que o movimento pai já está ligado ao agregado; a confirmação do agregado repete a validação sobre o conjunto completo.
- O produto deve pertencer ao mesmo estabelecimento dos armazéns de origem e destino.
- Todas as localizações de origem usadas na saída devem pertencer a um único armazém de origem; todas as localizações de destino usadas na entrada devem pertencer a um único armazém de destino.
- Os armazéns devem ser diferentes e pertencer ao mesmo estabelecimento. A transferência entre estabelecimentos é rejeitada na V1.0.
- A soma exacta de quantidade_escala no movimento de saída deve igualar transferencias_estoque.quantidade_escala e a soma do movimento de entrada. Validar também igualdade por lote (lote_id IS ...), quantidade e apresentação/conversão/snapshot; não aceitar lote divergente compensado por outro lote.
- O cabeçalho de saída/entrada deve ser exactamente o ID indicado no agregado, com tipos e transferencia_id correspondentes. Recepção só após saída confirmada.
- Se qualquer validação falhar, rejeitar a confirmação da recepção sem alterar saldos parcialmente; a divergência segue o fluxo explícito de tratamento.

## 5.10 Integridade de transferencia_etapas

- Se armazem_id estiver preenchido, qualquer sector_id tem de pertencer a esse armazém.
- Se localizacao_id estiver preenchida, tem de pertencer ao mesmo armazem_id indicado na etapa.
- Se sector_id e localizacao_id estiverem ambos preenchidos, a localização tem de pertencer ao sector indicado.
- Quando uma etapa de expedição/recepção representa uma ponta da transferência, o armazém/localização deve corresponder respectivamente ao armazém de origem/destino validado nos movimentos.
- A validação é feita também por triggers SQLite, pois as referências opcionais e a relação entre três tabelas não são cobertas por FKs simples.


Complemento de escopo: categorias devem declarar UNIQUE (estabelecimento_id, id), e produtos devem usar FK composta (estabelecimento_id, categoria_id) → categorias(estabelecimento_id, id). Em estoque_inicial_sessao, o sector opcional deve usar FK composta (armazem_id, sector_id) → sectores(armazem_id, id), impedindo sessão limitada a sector de outro armazém.


## 5.11 Unicidade NULL-safe das identidades operacionais

Não confiar apenas nas constraints UNIQUE de localizacoes, estoque_inicial_item e inventario_contagem, porque uma ou mais colunas da identidade são anuláveis e SQLite aceita múltiplas linhas quando qualquer componente da chave é NULL.

Criar pares de triggers BEFORE INSERT e BEFORE UPDATE OF colunas de identidade:

- localizacoes: comparar armazem_id, sector_id e codigo; sector_id deve ser comparado com IS.
- estoque_inicial_item: comparar sessao_id, produto_id, lote_id e localizacao_id; lote_id e localizacao_id devem ser comparados com IS.
- inventario_contagem: comparar sessao_id, produto_id, lote_id e localizacao_id; lote_id deve ser comparado com IS.

No UPDATE, excluir a própria linha por id <> NEW.id. Rejeitar colisões com RAISE(ABORT, ...) e os códigos definidos na secção 3.34. Quantidade não participa na identidade. As constraints UNIQUE existentes continuam úteis para casos totalmente preenchidos, mas os triggers são necessários para a semântica NULL-safe completa.


### Unicidade NULL-safe de permissões directas

Em usuario_permissoes, perfil_id NULL representa atribuição directa da permissão ao utilizador. A UNIQUE (usuario_id, perfil_id, permissao_id) não impede duplicados quando perfil_id é NULL. Criar TR_USUARIO_PERMISSOES_UNICA_BI e TR_USUARIO_PERMISSOES_UNICA_BU, comparando usuario_id, perfil_id e permissao_id com IS no perfil. No UPDATE, excluir a própria linha. Rejeitar colisão com RAISE(ABORT, 'usuario_permissao_duplicada'). Permissões iguais em perfis diferentes continuam permitidas; a mesma permissão directa não pode ser repetida.


## 5.12 Correspondência integral de reversões e dependências

- `movimento_linhas` deve declarar `UNIQUE(movimento_id, id)` como chave candidata para as FKs compostas de `reversao_linhas`.
- `revertes_movimento` é 1:1: `UNIQUE(movimento_original_id)` e `UNIQUE(movimento_reversao_id)`. O original não pode ser revertido mais de uma vez; o cabeçalho compensatório não pode servir duas relações.
- V1.0 aceita apenas `tipo_reversao='total'`. Remover `quantidade_escala` do cabeçalho de relação: a quantidade total é derivada das linhas mapeadas e não representa uma única unidade quando o movimento contém vários produtos/linhas.
- Criar `reversao_linhas` com FKs compostas para a relação de cabeçalhos e para as linhas pertencentes a cada cabeçalho; UNIQUE individual em `linha_original_id` e `linha_reversao_id`.
- Triggers BEFORE INSERT/UPDATE em `reversao_linhas` verificam que original e reversão pertencem à relação, original está confirmado, reversão está em rascunho, têm o mesmo `transferencia_id` e que todos os valores operacionais são idênticos com excepção da inversão exacta das localizações. Comparar `lote_id` com `IS` e preservar os snapshots.
- Trigger BEFORE UPDATE de `revertes_movimento.estado` para `aprovada` exige cabeçalho compensatório confirmado e mapa completo. Depois de o cabeçalho compensatório sair de `rascunho`, os campos da relação não podem ser editados nem a relação apagada; só se permite a transição controlada `pendente` → `aprovada` (rejeitada/cancelada também ficam bloqueadas). Mapas não podem ser alterados ou apagados depois da confirmação do cabeçalho compensatório.
- No trigger de confirmação da reversão, exigir contagem de mapas = contagem de linhas do original = contagem de linhas da reversão; rejeitar qualquer linha sem par. Relação e mapas tornam-se imutáveis depois da confirmação.
- O original permanece `confirmado` no livro. Não alterar o estado original para `revertido`, porque isso poderia removê-lo do cálculo do saldo e duplicar o efeito da compensação. A relação aprovada é o indicador de que foi integralmente compensado; `revertido` no cabeçalho fica reservado para compatibilidade/uso futuro expressamente definido.
- Uma reversão não pode ser feita se existir qualquer dependência `saldo` activa cujo `movimento_origem_id` seja o original. Primeiro devem ser revertidos os movimentos dependentes, em ordem inversa, e as relações correspondentes passam a `resolvida`. Não executar cascata automática.
- Ao confirmar um movimento normal, a transacção cria dependências `saldo` para movimentos previamente confirmados que partilhem produto, lote NULL-safe e localização de stock com qualquer linha nova. A detecção é conservadora ao nível do cabeçalho: qualquer intersecção de balde cria uma dependência. Ao aprovar a reversão de um movimento dependente, resolver as dependências em que ele é `movimento_dependente_id`.
- Movimento de tipo `reversao` não cria novas dependências `saldo`; a relação explícita de reversão governa a sua linhagem. Movimentos normais futuros continuam a considerar os eventos confirmados do livro.
- Transferência só pode ser revertida como agregado: criar uma reversão integral para a perna de saída e outra para a perna de entrada, ambas com o mesmo `transferencia_id`, cada uma com seu `revertes_movimento` e `reversao_linhas`. Confirmar as duas e alterar `transferencias_estoque.estado` para `revertida` na mesma transacção Room.
- A transferência só passa a `revertida` quando ambos os cabeçalhos de reversão estão confirmados e ambos os mapas são completos. A consulta de saldo só inclui as linhas de reversão de transferência quando o agregado está `revertida`; assim, uma perna confirmada isoladamente não altera o saldo antes da conclusão do par. Falha em qualquer passo deve provocar rollback integral.
- Bloquear reversão das duas pernas se qualquer uma tiver dependência `saldo` activa. A operação de reversão de transferência nunca pode reverter apenas saída ou apenas entrada.


## 5.13 Integridade temporal de inventário e aplicação de delta

### Sequência do livro local

- `movimentos_estoque.sequencia_livro` é NULL apenas em rascunhos/cancelados e é preenchida na mesma transacção da confirmação, como próximo inteiro monotónico do livro local. Criar índice UNIQUE parcial para valores não NULL.
- A atribuição usa a transacção de escrita Room/SQLite; não usar `data_operacao`, `created_at` nem relógio do dispositivo para ordenar saldo.
- Depois de atribuída, a sequência não pode ser alterada nem removida. Movimentos confirmados permanecem append-only.
- A sequência é local à base SQLite. Não é uma ordem global entre instalações; eventos recebidos de outras instalações exigem política futura de aceitação/ordenação do servidor.

### Corte e contagem

- Ao abrir sessão, capturar `corte_inicial_sequencia = MAX(sequencia_livro)` confirmado no mesmo snapshot transaccional.
- Cada contagem física captura `sequencia_contagem` e calcula `quantidade_esperada_escala` do livro até essa sequência, no mesmo acto transaccional. Guardar `contado_em` apenas como informação auditável; a sequência é a referência de ordenação.
- Exigir `corte_inicial_sequencia <= sequencia_contagem <= corte_final_sequencia` quando a sessão fechar. `corte_final_sequencia` é capturado no fecho.
- Validar `diferenca_escala = quantidade_contada_escala - quantidade_esperada_escala`; contagem física não pode ser negativa. O saldo esperado nunca é negativo na V1.0, porque qualquer movimento que o produzisse é rejeitado.
- Contagem validada e seus campos de snapshot são imutáveis. Uma divergência só existe quando a diferença é diferente de zero; no máximo uma divergência por contagem e a quantidade da divergência tem de ser igual ao delta da contagem.

### Aprovação e aplicação do ajuste

- Diferença positiva: criar movimento `ajuste_pos`, com destino e quantidade `ABS(delta)`. Diferença negativa: criar `ajuste_neg`, com origem e quantidade `ABS(delta)`. Nunca guardar quantidade de movimento negativa.
- O ajuste aplica o delta ao saldo corrente no momento da confirmação, não substitui o saldo corrente por `quantidade_contada_escala` nem reescreve o snapshot esperado. Assim, movimentos confirmados depois de `sequencia_contagem` permanecem no livro e não são apagados pelo inventário.
- Um registo de ajuste aponta para uma divergência e um movimento únicos. A aprovação do ajuste, a confirmação do movimento, a resolução da divergência e o registo de auditoria ocorrem numa única transacção; falha em qualquer validação provoca rollback.
- `inventario_divergencia` só passa a `resolvida` se existir ajuste aprovado com movimento confirmado e delta exacto; divergência rejeitada não altera stock.
- Fecho da sessão exige que todas as contagens estejam `valida` ou `rejeitada` e todas as divergências estejam `resolvida` ou `rejeitada`. Não fechar com contagens pendentes nem divergências abertas/em revisão.
- Sessão fechada não é reaberta para editar snapshots ou apagar ajustes. Para nova verificação, criar nova sessão; correcções posteriores são novos movimentos auditáveis. O estado legado `reaberta` fica reservado e não deve ser usado na V1.0.

- Para `ajustes_estoque` de inventário, a FK composta `(movimento_id, movimento_linha_id)` prova que a linha pertence ao cabeçalho indicado. Exigir exactamente uma linha no movimento de ajuste; a linha deve corresponder ao produto/lote/localização da contagem, com lote comparado por `IS`, origem/destino conforme o sinal e `quantidade_escala = ABS(delta)`. Rejeitar linhas extra, produto/lote/localização divergentes ou cabeçalho de outro tipo.

- `offline_eventos` não pode ser apagado. Depois de `processado`, estado, `processed_at` e `resultado_json` são imutáveis; não remover nem substituir ack já confirmado.
- `offline_eventos_conflitos` é append-only: impedir UPDATE de `evento_existente_id`, chave recebida, hash, envelope, motivo e `created_at`; permitir apenas transição controlada do estado de resolução, com actor/instante, e impedir DELETE.
- O envelope hash inclui `source_clock` e `created_at` originais, que são capturados uma vez e não mudam em retries; não incluir status, lease, tentativas, erro ou resultado.


## 5.18 Invariantes vinculativas PO-03 a PO-05

### Abertura inicial
- Cada item contabilístico de estoque_inicial_item tem quantidade_escala > 0 e localizacao_id NOT NULL.
- A localização é activa e pertence ao armazém da sessão; se a sessão definir sector, a localização pertence ao mesmo sector.
- Produto, lote e localização têm de pertencer ao estabelecimento/armazém da sessão, validados por FKs compostas e triggers quando a FK não for suficiente.
- Zero é rejeitado como linha de abertura; nenhuma linha zero cria movimento. A sessão não confirma sem pelo menos uma linha positiva.
- Cada item positivo liga-se a exactamente uma linha de movimento saldo_inicial; cada sessão tem no máximo um cabeçalho de abertura confirmado. Correspondência de produto/lote/localização/quantidade é validada NULL-safe e atomicamente.

### Autorização
- A decisão de permissão é fail-closed e exige actor, capacidade e escopo activos.
- Atribuições directas e por perfil podem agregar concessões, mas negação explícita aplicável prevalece sempre.
- Escopo de estabelecimento é obrigatório; armazém/sector restringem o alcance quando definidos. Ausência de escopo não significa acesso global.
- A autorização é revalidada na transacção de confirmação; conflito ou escopo não comprovado implica rejeição.

### Separação de funções
- O solicitante não pode ser o aprovador de um pedido protegido.
- A aprovação fica ligada a uma versão/hash imutável do payload; qualquer alteração material invalida a aprovação.
- Pedido pendente não altera stock, permissões ou estado contabilístico.
- Limites numéricos não configurados não podem ser substituídos por constantes inventadas; os fluxos que dependem deles permanecem bloqueados/revistos.


## 5.19 Constraints de escopo e aprovação

- usuario_permissoes exige estabelecimento_id; armazem_id e sector_id são opcionais e só restringem, nunca ampliam, o escopo.
- sector_id preenchido exige armazem_id preenchido e relação válida ao mesmo armazém; armazem_id preenchido tem de pertencer ao estabelecimento indicado.
- A decisão de autorização agrega concessões aplicáveis, mas qualquer negação explícita aplicável prevalece. Falta de concessão, actor/perfil/permissão inactivo ou escopo não comprovado implica negação.
- A identidade de usuario_permissoes é NULL-safe nas colunas opcionais; triggers BEFORE INSERT/UPDATE rejeitam duplicados.
- aprovacoes_operacao impede solicitante_id = aprovador_id; pedido pendente não pode confirmar operação protegida.
- O payload aprovado é congelado por payload_sha256 + payload_versao; mudança de entidade/linhas/quantidades/lote/localização/motivo/escopo invalida a aprovação.
- tipo_operacao e entidade_tipo devem pertencer a uma lista fechada V1.0; triggers validam a existência da entidade-alvo. Para operações transaccionais, execução e auditoria são atómicas com a transição para executada; restauro de backup segue staging/journal/rollback e regista fases auditáveis sem presumir atomicidade SQLite através da troca do ficheiro.


## 5.20 Constraints do balde de trânsito e ciclo de transferência — DEC-FIS-TRANSIT-03/04

- Criar no máximo um armazém `transito_sistema` por estabelecimento, com `is_system_managed=1`; utilizadores não podem criar, editar, desactivar ou seleccionar este armazém em operações normais.
- Cada transferência expedida tem uma localização transitória exclusiva, `is_system_managed=1`, `tipo_localizacao=transito_transferencia`, `sector_id NULL`, pertencente ao armazém de trânsito do mesmo estabelecimento; UNIQUE impede reutilização.
- `armazem_origem_id` e `armazem_destino_id` são distintos e pertencem ao mesmo estabelecimento; `armazem_transito_id` pertence ao mesmo estabelecimento e não pode ser origem/destino físico.
- A transferência nasce `agendada`, sem localização transitória nem cabeçalhos de movimento. Cancelamento só é permitido neste estado e não produz efeitos no livro.
- A expedição cria, na mesma transacção, a localização transitória exclusiva e o cabeçalho/linhas de saída; confirma a perna física→trânsito e grava os vínculos no agregado. Falha em qualquer passo faz rollback integral.
- A recepção cria o cabeçalho/linhas de entrada apenas depois de validar a totalidade do envio; confirma trânsito→destino na mesma transacção. Os dois lados coincidem por produto, lote NULL-safe, quantidade-base e snapshots de conversão.
- Recepção parcial está desactivada na V1.0. Divergência bloqueia a recepção, mantém toda a custódia no trânsito e exige recontagem integral ou devolução integral; nunca creditar destino por quantidade não aceite.
- A localização de trânsito não participa em inventário físico normal, contagem, FEFO de saída nem disponibilidade de armazém. Relatórios apresentam-na separadamente como stock em trânsito.

### Estados permitidos e efeitos

| Estado | Condição de entrada | Efeito no livro | Próximas transições |
|---|---|---|---|
| `agendada` | Transferência criada e validada | Nenhum | `expedida`, `cancelada` |
| `expedida` | Perna de saída confirmada; quantidade está no trânsito | Origem debitada; trânsito creditado | `em_transito`, `em_divergencia`, `devolucao_pendente`, `recebida` |
| `em_transito` | Transporte em curso, custódia mantida | Nenhum efeito adicional | `em_divergencia`, `devolucao_pendente`, `recebida` |
| `em_divergencia` | Receptor regista falta, sobra, lote divergente, avaria ou divergência documental | Nenhum; saldo permanece no trânsito | `em_transito` após recontagem integral exacta; `devolucao_pendente` |
| `devolucao_pendente` | Devolução integral solicitada | Nenhum; saldo permanece no trânsito até confirmação física do retorno | `rejeitada` após reversão integral da saída |
| `recebida` | Quantidade total e lotes coincidem exactamente; entrada confirmada | Trânsito debitado; destino creditado | `revertida` apenas por reversão total das duas pernas |
| `rejeitada` | Totalidade da expedição regressou à origem e reversão da saída foi confirmada | Trânsito debitado; origem creditada por compensação | Terminal |
| `revertida` | Após recepção, ambas as pernas originais foram integralmente compensadas | Efeito líquido da transferência anulado | Terminal |
| `cancelada` | Cancelamento antes da expedição | Nenhum | Terminal |

### Regras de divergência e devolução

- `transferencia_divergencias` regista a ocorrência e `transferencia_divergencia_itens` regista quantidades esperadas/observadas por produto/lote. Só pode existir uma divergência aberta por transferência.
- Abrir divergência muda o agregado para `em_divergencia`, acrescenta etapa append-only e não cria movimento de entrada, perda ou ajuste.
- `recontagem_integral` só resolve a divergência se todas as quantidades observadas coincidirem exactamente com as linhas expedidas, por lote e incluindo o lote NULL, sem avaria. `correcao_documental` só resolve quando a contagem física integral coincide e a documentação foi corrigida com evidência auditável. Depois, a recepção integral pode ser confirmada normalmente.
- `devolucao_integral` exige retorno físico de toda a quantidade expedida. A confirmação cria um movimento `reversao` trânsito→origem, ligado 1:1 ao movimento de saída por `revertes_movimento`; preenche `movimento_devolucao_id` e fecha a transferência como `rejeitada`.
- Falta, sobra ou lote não reconciliado mantém a divergência aberta. Não existe baixa automática, recepção parcial, crédito provisório ao destino nem ajuste silencioso na V1.0. Um fluxo futuro de perda parcial exige decisão funcional própria.
- Após `recebida`, uma reversão integral exige compensar primeiro a entrada (destino→trânsito) e depois a saída (trânsito→origem), ambas aprovadas, confirmadas e na mesma transacção; só então o agregado passa a `revertida`.
- As etapas são append-only. UPDATE/DELETE são bloqueados; cada solicitação, expedição, trânsito, recepção, divergência, recontagem, resolução, pedido de devolução e devolução cria novo evento com actor, instante, escopo e motivo.
- Triggers validam transições permitidas, existência/estado da divergência, correspondência dos movimentos e localização de custódia; não aceitar alteração directa de estado sem a operação transaccional correspondente.

### Correspondência relacional da abertura

- estado confirmado em estoque_inicial_sessao exige movimento_id NOT NULL e cabeçalho tipo saldo_inicial confirmado.
- cada item de sessão confirmada exige movimento_linha_id NOT NULL; UNIQUE impede reutilização da linha.
- trigger valida que movimento_linha_id pertence ao movimento_id da sessão e que produto, lote NULL-safe, localização e quantidade são idênticos.
- a soma de linhas do movimento tem de corresponder exactamente aos itens positivos da sessão; rejeitar linhas extra, itens sem linha e duplicações.
- confirmação da sessão, movimento, linhas, vínculos e auditoria ocorre numa transacção; qualquer falha faz rollback.


## 5.21 Integridade canónica da auditoria — DEC-FIS-AUDIT-01

- auditoria_eventos é append-only; triggers bloqueiam UPDATE/DELETE.
- Cada evento identifica actor_type, actor, origem técnica quando sistema, acção, resultado, entidade, instante UTC, escopo e correlation_id.
- Acções autenticadas exigem actor activo; eventos de sistema exigem origem técnica explícita.
- Motivo é obrigatório nos eventos críticos definidos; snapshots before/after são estruturados e minimizados.
- Auditoria de operação transaccional ocorre na mesma transacção do efeito; falha de auditoria provoca rollback. Restauro usa journal de fases e registos antes/depois.
- A aprovação associada é referenciada por FK; correlação agrupa pedido, decisão e execução sem permitir alteração de eventos anteriores.
- Não persistir dados de autenticação sensíveis nem payload pessoal desnecessário em snapshots.


## 5.22 Integridade do manifesto de backup

- Manifesto identifica formato/schema/app/instalação, tamanho, corte do livro quando aplicável, destino, hash e estado de validação/restauro.
- SHA-256 é calculado sobre os bytes finais fechados; hash não substitui autenticação do manifesto nem cifragem.
- Estado validado exige verificado_em; estado restaurado exige restaurado_em; transições são auditadas e controladas.
- backup_pre_restauro_id referencia cópia válida da base activa antes da troca; não pode apontar para o próprio registo.
- A última cópia válida não pode ser apagada automaticamente; retenção antiga só por acção explícita após nova cópia validada.
- Restauro valida staging, hash, tamanho, formato, versão, integrity_check e foreign_key_check antes da troca; falha deve recuperar a cópia pré-restauro.
- Política criptográfica aprovada em DEC-FIS-BACKUP-01: AES-256-GCM; PBKDF2-HMAC-SHA256 para proteger DEK aleatória nos backups SAF; Android Keystore para cópia local. Parâmetros numéricos, biblioteca/API, serialização canónica/AAD e testes continuam gate pré-implementação.


## 5.23 Ciclo de vida de aprovacoes_operacao

- Pedido nasce pendente, com payload/hash/versão congelados e solicitante autenticado.
- A decisão exige actor aprovador activo, com permissão e escopo compatíveis, diferente do solicitante.
- Alteração material da operação invalida o pedido anterior; não actualizar o payload aprovado.
- Só estado aprovada pode avançar para executada, após revalidar hash, actor, permissões, escopo e condições operacionais dentro da transacção.
- Rejeitada, cancelada ou invalidada nunca executa. Pedido pendente não produz efeito.
- Operações transaccionais gravam efeito, estado executada e auditoria atomicamente; backup/restauro mantém journal próprio de fases.
- Limiares numéricos não definidos ficam desactivados; não criar defaults de risco sem decisão explícita.


## 5.24 Integridade de divergências e devoluções de transferência — DEC-FIS-TRANSIT-04

- No máximo uma `transferencia_divergencias.estado='aberta'` por transferência, via índice único parcial.
- Divergência só pode ser criada após saída confirmada e antes da entrada; exige actor activo, motivo e itens para todos os lotes expedidos, incluindo lote NULL.
- Cada item valida produto igual ao produto do agregado, quantidade enviada igual à soma das linhas de saída daquele lote (zero para lote inesperado), pelo menos uma das quantidades enviada/observada positiva e diferença igual a observada−enviada; lote compara NULL-safe.
- Abertura de divergência e transição do agregado para `em_divergencia` são atómicas; não criar movimento nem alterar saldo. Lote inesperado pode ser registado com quantidade enviada zero e observada positiva.
- Resolução `recontagem_integral` exige igualdade exacta de todas as quantidades por lote e ausência de avaria; `correcao_documental` exige quantidades exactas e evidência de correcção documental. Ambas permitem recepção integral. `devolucao_integral` exige retorno físico total e reversão integral da saída.
- Não existe resolução por perda parcial, sobra não aceite ou recepção parcial na V1.0; divergência sem reconciliação mantém custódia e bloqueia fecho.
- Devolução após expedição cria um único movimento `reversao` que inverte a saída; UNIQUE e `revertes_movimento` impedem repetição. Estado `rejeitada` só após movimento compensatório confirmado.
- Reversão pós-recepção exige duas relações totais e duas pernas compensatórias confirmadas na mesma transacção; estado `revertida` só muda no commit conjunto.
- `transferencia_etapas`, cabeçalho de divergência e itens ficam append-only após registo; correcções criam novos eventos/resoluções auditáveis, nunca UPDATE/DELETE do histórico.
