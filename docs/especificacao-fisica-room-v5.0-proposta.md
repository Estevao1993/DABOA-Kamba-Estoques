# Especificação Física Room v5.0 — Proposta Técnica v0.1

**Projeto:** DABOA Kamba Estoques  
**Estado:** proposta técnica em elaboração — NÃO aprovada para implementação  
**Base de código inspecionada:** branch `feat/backup-restore-v1`, commit `5bc56f1986c3fb5065a26143f26c72ecf36b57a9`  
**Schema de origem:** Room v4, `AppDatabase`, exportado em `app/schemas/com.daboa.kamba.estoques.data.local.AppDatabase/4.json`  
**Objetivo:** especificar a evolução segura do Room v4 para v5, preservando a fundação existente e preparando o núcleo transacional de stock.

> Este documento é uma proposta de modelação. Não altera código, não cria tabelas e não autoriza executar a migração. A matriz de decisões operacionais v1.0 prevalece sobre qualquer detalhe desta proposta.

---

## 1. Evidência da estrutura atual

O Room v4 contém seis entidades:

| Tabela | Responsabilidade | Preservação |
|---|---|---|
| `auth_users` | utilizadores e credenciais | manter |
| `auth_audit_events` | auditoria de autenticação | manter |
| `auth_security_state` | proteção local contra tentativas | manter |
| `stock_categories` | categorias | manter |
| `stock_sectors` | setores | manter, sem conversão automática |
| `stock_products` | cadastro mestre de produtos | manter e evoluir de forma compatível |

O produto atual já tem `base_unit` e `quantity_type` (`CONTAVEL` ou `MENSURAVEL`). As unidades aceites atualmente são `un`, `kg`, `g`, `L`, `mL` e `m`. O produto referencia categoria com FK RESTRICT. Não existe ainda ledger, saldo, localização, lote, transferência ou inventário no esquema v4.

O backup V1 atual serializa utilizadores, auditoria de autenticação, categorias, setores e produtos. O snapshot é capturado numa transação. O contrato terá de evoluir para incluir todas as novas entidades e manter compatibilidade/versionamento.

## 2. Regras físicas obrigatórias

1. O ledger de movimentos confirmados é a fonte oficial da verdade.
2. Saldos são projeções derivadas e reconstruíveis; nunca são editados diretamente.
3. A identidade do stock é produto + localização + lote, quando aplicável.
4. Movimentos confirmados são imutáveis; correções por movimentos/eventos compensatórios.
5. Stock negativo é proibido por padrão.
6. O saldo inicial é um movimento `SALDO_INICIAL`, não um campo editável.
7. Trânsito é um bucket contabilístico próprio, não uma localização física normal.
8. Quarentena não integra stock disponível.
9. Transferência: expedição retira disponibilidade da origem e cria trânsito; receção coloca quantidade no destino.
10. Receções parciais e ocorrências têm de ser rastreáveis.
11. Inventário não altera stock pela contagem; divergência exige revisão e aprovação.
12. Operações críticas são transacionais, idempotentes e auditadas na mesma transação.
13. Autorização é validada no serviço/repositório, não apenas na interface.
14. Nenhum dado v4 pode ser descartado nem convertido em movimento histórico fictício.

## 3. Modelo proposto — entidades e relações

### 3.1 Cadastro e configuração

#### `stock_locations`
Localizações físicas independentes de setores.

Campos propostos:
- `id TEXT PRIMARY KEY`
- `name TEXT NOT NULL`
- `name_normalized TEXT NOT NULL`
- `parent_location_id TEXT NULL` — FK para a própria tabela, RESTRICT
- `location_type TEXT NOT NULL` — por exemplo `WAREHOUSE`, `STORE`, `ROOM`, `OTHER`
- `is_active INTEGER NOT NULL`
- `created_at_utc_millis INTEGER NOT NULL`
- `updated_at_utc_millis INTEGER NOT NULL`

Índices: único em `name_normalized` dentro do âmbito hierárquico a decidir; índice em `parent_location_id`; índice em `is_active`. A regra de unicidade global ou por pai ainda precisa de ser fechada.

#### Evolução proposta de `stock_products`
Preservar os campos e a FK atuais. Acrescentar, após decisão:
- `tracks_lot INTEGER NOT NULL`
- `tracks_expiry INTEGER NOT NULL`
- `fefo_enabled INTEGER NOT NULL`
- `quantity_precision INTEGER NOT NULL` ou outra representação de precisão aprovada.

Regras:
- `tracks_expiry=1` implica controlo de lote ou outra chave de rastreio de validade definida.
- FEFO só pode estar ativo para produtos com validade controlada.
- A unidade-base e a precisão não podem ser alteradas depois de existirem movimentos, salvo migração controlada e auditada.
- Produtos v4 não devem receber regras de lote/validade inferidas automaticamente.

#### `stock_product_units`
Conversões de unidades por produto, se a interface permitir unidades de entrada diferentes da unidade-base.

Campos propostos:
- `id TEXT PRIMARY KEY`
- `product_id TEXT NOT NULL` FK `stock_products`
- `unit_code TEXT NOT NULL`
- `factor_numerator INTEGER NOT NULL`
- `factor_denominator INTEGER NOT NULL`
- `is_base_unit INTEGER NOT NULL`
- `is_active INTEGER NOT NULL`
- `created_at_utc_millis INTEGER NOT NULL`

Restrição: numerador e denominador positivos; par produto/unidade único. O fator efetivamente usado será copiado para cada linha de movimento, para preservar o histórico mesmo que a configuração mude.

### 3.2 Lotes e validade

#### `stock_lots`
- `id TEXT PRIMARY KEY`
- `product_id TEXT NOT NULL` FK para produto, RESTRICT
- `lot_code TEXT NOT NULL`
- `lot_code_normalized TEXT NOT NULL`
- `expires_at_utc_millis INTEGER NULL` — data de validade normalizada segundo política temporal a definir
- `manufactured_at_utc_millis INTEGER NULL`
- `created_at_utc_millis INTEGER NOT NULL`
- `updated_at_utc_millis INTEGER NOT NULL`

Índices: produto + código normalizado único; produto + validade; validade para consultas. Produto sem controlo de lote pode usar `lot_id NULL` nas linhas de stock. Não criar lote fictício para produto que não o exige.

### 3.3 Ledger imutável

#### `stock_movements` — cabeçalho do evento confirmado
- `id TEXT PRIMARY KEY`
- `movement_type TEXT NOT NULL` — enumeração fechada em contrato
- `status TEXT NOT NULL` — apenas eventos confirmados entram no ledger
- `occurred_at_utc_millis INTEGER NOT NULL`
- `recorded_at_utc_millis INTEGER NOT NULL`
- `actor_user_id TEXT NULL` FK `auth_users`, RESTRICT
- `reason_code TEXT NULL`
- `notes TEXT NULL`
- `source_document_ref TEXT NULL`
- `operation_id TEXT NOT NULL` — referência de idempotência
- `reverses_movement_id TEXT NULL` — FK para movimento anterior, quando compensatório
- `created_at_utc_millis INTEGER NOT NULL`

Índices: tipo + data; data; utilizador + data; operação; movimento revertido. Movimento confirmado não é atualizado nem apagado.

#### `stock_movement_lines` — pernas contabilísticas
- `id TEXT PRIMARY KEY`
- `movement_id TEXT NOT NULL` FK `stock_movements`, CASCADE apenas se a política permitir eliminar rascunhos; para ledger confirmado usar RESTRICT e nunca apagar
- `line_number INTEGER NOT NULL`
- `product_id TEXT NOT NULL` FK `stock_products`, RESTRICT
- `location_id TEXT NULL` FK `stock_locations`, RESTRICT
- `lot_id TEXT NULL` FK `stock_lots`, RESTRICT
- `stock_bucket TEXT NOT NULL` — `AVAILABLE`, `IN_TRANSIT`, `QUARANTINE`
- `transfer_line_id TEXT NULL` — ligação à linha de transferência para trânsito
- `quantity_delta_atoms INTEGER NOT NULL` — quantidade assinada na unidade-base e escala contratual
- `quantity_scale INTEGER NOT NULL` — escala efetivamente usada, snapshot imutável
- `input_quantity_text TEXT NULL` — valor original introduzido, se necessário para rastreabilidade
- `input_unit_code TEXT NULL`
- `conversion_numerator INTEGER NULL`
- `conversion_denominator INTEGER NULL`
- `created_at_utc_millis INTEGER NOT NULL`

Invariantes:
- Quantidade delta nunca é zero.
- `AVAILABLE` e `QUARANTINE` exigem localização; `IN_TRANSIT` exige ligação a uma linha de transferência e não representa localização física normal.
- O par produto/lote tem de ser compatível.
- Cada movimento contém pernas equilibradas quando o tipo de operação assim o exige (por exemplo, transferência).
- O saldo disponível não pode ficar negativo após validação dentro da transação.

**Nota crítica:** os nomes finais dos buckets e a estrutura de trânsito precisam de ser validados contra o fluxo de transferência antes de congelar o schema.

### 3.4 Projeções de saldo

#### `stock_balance_projection`
Projeção reconstruível do ledger; não é fonte da verdade.

Campos propostos:
- `product_id TEXT NOT NULL`
- `location_id TEXT NULL`
- `lot_id TEXT NULL`
- `stock_bucket TEXT NOT NULL`
- `transfer_line_id TEXT NULL` — preenchido apenas para trânsito
- `quantity_atoms INTEGER NOT NULL`
- `updated_at_utc_millis INTEGER NOT NULL`

A chave única deve representar exatamente a identidade do bucket:
- disponível/quarentena: produto + localização + lote + bucket;
- trânsito: produto + linha de transferência + lote + bucket.

A projeção pode ser apagada e reconstruída a partir das linhas de movimentos confirmados. Deve existir teste automatizado que compare projeção e soma integral do ledger. Nunca aceitar escrita direta pela UI.

### 3.5 Transferências e receções

#### `stock_transfers`
Cabeçalho: origem, destino, estado, criador, datas de criação/expedição/conclusão, motivo e referência.

Campos-chave:
- `id TEXT PRIMARY KEY`
- `source_location_id TEXT NOT NULL`
- `destination_location_id TEXT NOT NULL`
- `status TEXT NOT NULL`
- `created_by_user_id TEXT NOT NULL`
- `dispatched_at_utc_millis INTEGER NULL`
- `completed_at_utc_millis INTEGER NULL`
- `created_at_utc_millis INTEGER NOT NULL`
- `updated_at_utc_millis INTEGER NOT NULL`

Origem e destino têm de ser diferentes.

#### `stock_transfer_lines`
Uma linha por produto/lote expedido, com quantidade expedida e fator/unidade snapshot. Estado por linha deve permitir receção parcial e saldo em trânsito. A quantidade expedida não pode ser reescrita depois da expedição.

#### `stock_transfer_receipts`
Um evento por tentativa/etapa de receção:
- transferência, utilizador, data/hora, estado e observações.

#### `stock_transfer_receipt_lines`
Quantidade recebida por linha/lote, bucket de destino (`AVAILABLE` ou `QUARANTINE`), condição e referência da ocorrência, quando aplicável. Receções parciais acumulam; não substituem receções anteriores.

#### `stock_transfer_occurrences`
Regista falta, excesso, dano, lote/validade divergente, produto divergente e receção incompleta; inclui quantidade afetada, estado de investigação, responsável, decisão e regularização. Divergência não é perda automaticamente. Quantidade não reconciliada permanece identificada em trânsito/sob investigação até regularização autorizada.

### 3.6 Inventário e ajustes

#### `stock_inventories`
Cabeçalho do inventário: localização, estado, corte temporal, criado por, datas, motivo e aprovador.

#### `stock_inventory_lines`
Snapshot do produto/lote/localização e quantidade esperada no corte, quantidade física contada, diferença calculada, estado de revisão e observações. A quantidade esperada é snapshot informativo; não substitui o ledger.

#### `stock_inventory_count_events`
Contagens e recontagens imutáveis por linha, operador, data/hora e quantidade observada. Permite preservar múltiplas contagens sem sobrescrever a anterior.

#### `stock_adjustment_approvals`
Pedido, autor, aprovador, decisão, motivo, data/hora e referência ao movimento compensatório criado após aprovação. O ajuste efetivo é sempre um movimento do ledger.

### 3.7 Idempotência, auditoria e permissões

#### `operation_requests`
- `id TEXT PRIMARY KEY`
- `operation_key TEXT NOT NULL`
- `phase_key TEXT NOT NULL`
- `request_hash TEXT NOT NULL`
- `status TEXT NOT NULL`
- `result_reference TEXT NULL`
- `created_at_utc_millis INTEGER NOT NULL`
- `completed_at_utc_millis INTEGER NULL`

Índice único em `operation_key + phase_key`. Mesma chave e mesmo hash devolvem o resultado anterior; mesma chave e hash diferente é conflito. A reserva da chave e a operação de domínio ocorrem na mesma transação.

#### `stock_audit_events`
Auditoria de domínio: ator, ação, entidade, identificador, instante, resultado, motivo e referência da operação. Deve ser inserida na mesma transação da ação crítica. Não guardar segredos ou credenciais.

#### `user_role_assignments`
Atribuição de papéis a utilizadores existentes, com FK RESTRICT, papel, estado, autor e datas. A matriz de permissões por ação deve ser definida antes de implementar a autorização. Perfis previstos: Administrador, Gerente, Operador e Auditor.

## 4. Representação exata de quantidades — decisão ainda não fechada

É proibido usar `Float` ou `Double` para quantidades de stock.

Alternativas a comparar antes de fechar:
1. Inteiro escalado (`Long`) com escala fixa global ou escala fixa por produto.
2. Decimal canónico em texto, processado com `BigDecimal` na camada de domínio.

A primeira alternativa facilita somas e índices SQL, mas exige fechar escala, limites máximos e comportamento de overflow. A segunda preserva decimal arbitrário, mas não permite agregação SQL decimal segura sem extensão; pode tornar dashboard e reconstrução mais caros.

**Proposta para avaliação:** inteiro escalado com escala imutável por produto, fator de conversão racional (numerador/denominador), rejeição de conversões que não representem exatamente a precisão permitida e verificação de overflow. A escala e os limites não estão aprovados nesta versão. Não codificar até a decisão ser fechada.

## 5. Migração Room v4 → v5 — estratégia segura

1. Fazer backup validado antes da atualização e testar restauração.
2. Preservar integralmente as seis tabelas v4 e respetivas chaves/índices.
3. Criar as novas tabelas sem apagar nem renomear dados existentes.
4. Adicionar apenas colunas compatíveis a `stock_products`, com defaults tecnicamente seguros e documentados; defaults finais ainda dependem da decisão de precisão e rastreio.
5. Não converter `stock_sectors` em `stock_locations`; não há equivalência semântica aprovada.
6. Não criar movimentos `SALDO_INICIAL` fictícios para produtos v4: não existe histórico de stock no esquema v4 que permita inferir quantidades.
7. Produtos v4 entram no v5 sem saldo. O saldo inicial real será registado por fluxo explícito de abertura de stock, com ator, data e aprovação conforme permissões.
8. Executar a migração numa transação Room/SQLite e deixar falhar integralmente se qualquer constraint ou validação falhar.
9. Atualizar o schema exportado v5 e manter os JSON v1–v4 versionados.
10. Criar teste instrumentado v4→v5 com dados representativos em todas as tabelas existentes, incluindo códigos nulos, categorias e setores; comparar todos os campos antes/depois.
11. Testar `PRAGMA integrity_check`, `PRAGMA foreign_key_check`, índices únicos e abertura subsequente da base.
12. Só remover qualquer compatibilidade futura através de migração explícita e aprovada.

## 6. Contrato de Backup/Restore

O snapshot V1 atual não inclui nenhuma entidade de stock. A evolução deve:
- versionar o formato do snapshot, sem reinterpretar silenciosamente a versão 1;
- incluir localizações, unidades/conversões, lotes, ledger, projeções (ou declarar reconstrução), transferências, receções, ocorrências, inventários, contagens, aprovações, idempotência e auditoria de domínio;
- manter a captura consistente numa única transação de leitura;
- validar relações, unicidade, limites, tipos e hashes antes de restaurar;
- restaurar todas as tabelas geridas numa única transação, verificando contagens e integridade;
- reconstruir ou validar projeções após restore;
- preservar o estado de segurança local do dispositivo se essa continuar a ser a política aprovada;
- testar falha antes do commit, rollback, ficheiro truncado, versão desconhecida, FK inválida, duplicados e backup de grandes dimensões.

A compatibilidade entre versões antigas e novas do backup terá política explícita (restauro de versão antiga com migração ou rejeição segura com mensagem clara).

## 7. Índices e constraints transversais

- FK com RESTRICT por padrão para entidades referenciadas por histórico.
- Índices nas FKs usadas em joins e filtros.
- Índices compostos alinhados com consultas reais: produto/localização/lote/bucket; data/tipo de movimento; localização/estado de inventário; transferência/estado.
- Unicidade de códigos e nomes normalizados conforme escopo definido.
- CHECK constraints para quantidades não nulas/positivas onde aplicável, estados válidos e coerência de buckets.
- Não depender apenas de validação Kotlin para invariantes que possam ser garantidas também no SQLite.
- Nunca permitir UPDATE/DELETE em ledger confirmado por fluxos normais da aplicação.

## 8. Plano mínimo de testes

### Migração
- Base v4 vazia e base v4 preenchida.
- Preservação byte a byte dos valores relevantes, incluindo hashes/salts de autenticação.
- Nenhum saldo/movimento inventado.
- FK, índices, constraints e schema Room v5.

### Ledger e saldos
- Entradas, saídas, saldo inicial e ajustes.
- Stock negativo rejeitado.
- Reconstrução total da projeção igual ao ledger.
- Imutabilidade de movimento confirmado.
- Reversão compensatória sem apagar histórico.

### Concorrência e idempotência
- Duas saídas concorrentes para o mesmo stock.
- Duplo toque/retry com a mesma chave.
- Mesma chave com payload diferente.
- Falha no meio da operação sem escrita parcial.
- Auditoria e ledger commitados atomicamente.

### Transferências
- Expedição e trânsito.
- Receção integral e parcial.
- Múltiplos produtos/lotes.
- Falta, excesso, dano e divergência de lote.
- Quarentena e regularização.
- Repetição idempotente de cada fase.

### Inventário
- Snapshot de corte, contagem, recontagem, revisão e aprovação.
- Divergência sem ajuste automático.
- Ajuste aprovado gera movimento rastreável.
- Segregação de funções/permissões.

### Backup/restore
- Round-trip completo.
- Falha antes do commit e rollback integral.
- Relações inválidas e versões desconhecidas.
- Reconstrução das projeções e verificação de integridade.

## 9. Decisões que ainda exigem fecho técnico

| ID | Tema | Proposta atual | Estado |
|---|---|---|---|
| V5-01 | Escala decimal e limites de quantidade | inteiro escalado por produto; comparar com BigDecimal em texto | Pendente |
| V5-02 | Precisão de conversões | fração numerador/denominador e rejeição de arredondamento implícito | Pendente |
| V5-03 | Unicidade de localização | nome único global ou por localização-pai | Pendente |
| V5-04 | Validade | instante UTC vs data civil local (recomendação: data civil, sem fuso) | Pendente |
| V5-05 | Trânsito | bucket com chave por linha de transferência | Pendente de validação detalhada |
| V5-06 | Papéis e permissões | matriz por ação e segregação de funções | Pendente |
| V5-07 | Retenção de auditoria | histórico imutável com política de exportação/backup | Pendente |
| V5-08 | Backup V2 | migração de snapshot antigo ou rejeição segura | Pendente |

## 10. Critério de aceitação da especificação

A especificação só poderá ser marcada como **aprovada para implementação** quando:
- todos os campos e tipos finais estiverem definidos;
- todas as relações, constraints e índices estiverem definidos;
- a representação de quantidades e conversões estiver fechada;
- o fluxo de trânsito e receções parciais estiver formalmente coerente;
- a migração v4→v5 e o contrato de backup estiverem completos;
- o plano de testes cobrir integridade, concorrência, idempotência e rollback;
- a revisão cruzada não encontrar contradições com a matriz de decisões v1.0.

**Conclusão v0.1:** a estrutura proposta cobre os domínios necessários e preserva a fundação v4, mas ainda não é um contrato físico final. Não iniciar implementação de entidades ou migrações com base nesta versão.


---

## 11. Aprofundamento técnico v0.2 — quantidades, conversões, ledger e trânsito

**Estado desta secção:** proposta técnica para revisão; não autoriza implementação. As regras abaixo fecham a semântica matemática e contabilística proposta, mas os limites operacionais e a política de configuração continuam sujeitos à aprovação do produto.

### 11.1 V5-01 — representação canónica da quantidade

**Proposta preferencial: inteiro escalado por produto (Long/SQLite INTEGER)**, sem Float ou Double em qualquer fronteira de domínio, persistência, cálculo ou serialização.

Cada produto terá uma quantity_scale imutável depois do primeiro movimento confirmado. A quantidade física é armazenada em átomos inteiros:

quantidade = quantity_atoms / 10^quantity_scale

Exemplo meramente ilustrativo: escala 3 significa que 1 unidade-base corresponde a 1 000 átomos; 12,375 unidades correspondem a 12 375 átomos. A escala não é global: é uma propriedade contratual do produto, copiada para as linhas históricas. Para produtos CONTAVEL, a escala deve ser zero, salvo decisão explícita em contrário; para MENSURAVEL, a escala é escolhida no cadastro segundo a precisão operacional necessária. **Não fixar ainda um máximo universal de casas decimais** sem validar os produtos e instrumentos de medição reais.

Campos a consolidar no modelo:
- stock_products.quantity_scale INTEGER NOT NULL: escala ativa do produto, imutável após o primeiro movimento;
- stock_movement_lines.quantity_atoms INTEGER NOT NULL: delta assinado em átomos;
- stock_movement_lines.quantity_scale INTEGER NOT NULL: snapshot da escala usada;
- stock_transfer_lines.dispatched_atoms INTEGER NOT NULL: quantidade expedida imutável;
- stock_transfer_receipt_lines.received_atoms INTEGER NOT NULL: quantidade aceite naquela receção;
- stock_balance_projection.quantity_atoms INTEGER NOT NULL: soma na escala contratual do produto.

A escala tem de ser validada como valor inteiro não negativo e limitada por uma constante técnica documentada, para que a potência de dez seja calculável e para que a entrada não crie quantidades impraticáveis. O valor máximo concreto permanece pendente de ensaios e decisão.

**Limites e overflow**
- O armazenamento final em SQLite INTEGER e Kotlin Long é limitado a -9 223 372 036 854 775 808 até 9 223 372 036 854 775 807.
- Nunca calcular multiplicações, somas de agregação ou conversões diretamente em Long sem verificação prévia.
- Fazer cálculos intermédios com BigInteger (e decimais de entrada com BigDecimal); converter para Long apenas por operação exata equivalente a longValueExact().
- Qualquer overflow, valor fora dos limites, escala incompatível ou resultado fracionário não representável rejeita a operação integralmente, antes de gravar movimentos, projeções ou auditoria de sucesso.
- Somas da projeção devem usar acumulação verificada. Uma projeção que exceda o limite é erro de integridade, nunca saturação, wraparound ou arredondamento.
- Não aceitar NaN, infinito, notação locale-dependente, separadores ambíguos nem números negativos em campos de entrada que representem quantidades positivas.

A escolha de Long é adequada apenas se os limites de negócio forem formalmente definidos e testados. Se a operação exigir quantidades fora desse domínio, a alternativa é rever o modelo antes de produção — não trocar silenciosamente para Double.

### 11.2 V5-02 — conversões racionais exatas

Cada conversão de unidade será uma fração positiva reduzida:
- factor_numerator > 0;
- factor_denominator > 0;
- gcd(numerator, denominator) = 1;
- unidade de origem e produto identificados;
- unidade-base do produto não pode ter conversão diferente de 1/1.

Exemplo: 1 caixa = 12 unidades é guardado como 12/1; 1 unidade de uma embalagem que corresponda a 0,75 kg pode ser 3/4 kg, se o domínio permitir essa conversão e a precisão do produto representar o resultado.

**Algoritmo normativo proposto**
1. Interpretar a entrada decimal como texto canónico e construir BigDecimal, nunca Double.
2. Converter a entrada para uma fração decimal exata (inteiro não escalado / potência de dez).
3. Multiplicar numerador pelo fator de conversão, mantendo o denominador; reduzir a fração por MDC.
4. Multiplicar pela potência de dez da escala-base do produto.
5. Exigir que a divisão pelo denominador tenha resto zero.
6. Exigir que o resultado esteja no intervalo Long; só então persistir os átomos.
7. Guardar na linha do movimento a unidade de entrada, texto decimal original normalizado, numerador e denominador efetivamente usados e a escala. A alteração futura da tabela de conversões não reescreve movimentos antigos.

Se o resultado não for inteiro em átomos, rejeitar e explicar que a quantidade não é representável na precisão configurada. **Não arredondar, truncar, aproximar nem distribuir restos automaticamente.** Uma futura função explícita de arredondamento exigiria regra de negócio, modo de arredondamento, autorização e registo auditável próprios; não faz parte desta proposta.

A fração deve ser validada e reduzida no serviço de domínio e protegida por CHECK/constraints sempre que SQLite o permita. Para evitar overflow ao multiplicar fatores, usar BigInteger no cálculo. Os campos persistidos da fração podem ser INTEGER positivos apenas se o limite máximo dos fatores for definido; caso contrário, avaliar texto decimal canónico para numerador/denominador, com validação de domínio. Não assumir que Long é suficiente para fatores sem validar embalagens e conversões reais.

### 11.3 Regras de contabilização do ledger

Uma linha do ledger é uma alteração assinada num bucket de stock para um produto/lote. A quantidade de uma linha nunca é zero. Os movimentos de entrada/saída externos alteram o total físico; transferências internas apenas deslocam quantidade entre buckets.

| Operação confirmada | Bucket origem | Bucket destino | Efeito |
|---|---|---|---|
| Entrada/receção externa | externo (não é stock) | AVAILABLE ou QUARANTINE | aumenta stock |
| Saída/consumo externo | AVAILABLE | externo (não é stock) | diminui stock |
| Saldo inicial aprovado | externo (não é stock) | AVAILABLE ou QUARANTINE | abre saldo real |
| Transferência expedida | AVAILABLE na origem | IN_TRANSIT da linha | desloca para trânsito |
| Receção aceite | IN_TRANSIT da linha | AVAILABLE no destino | desloca para disponível |
| Receção em quarentena | IN_TRANSIT da linha | QUARANTINE no destino | desloca para quarentena |
| Libertação de quarentena | QUARANTINE | AVAILABLE na mesma localização | reclassifica |
| Rejeição/perda aprovada | bucket afetado | externo/perda | reduz stock por evento autorizado |
| Ajuste aprovado positivo/negativo | externo ou AVAILABLE | AVAILABLE ou externo | corrige por movimento explícito |

As pernas externas são conceptuais e não precisam de ser persistidas como bucket de stock. O movimento deve, contudo, guardar tipo, motivo, referência e linhas suficientes para explicar a variação. Para transferência e reclassificação interna, a soma algébrica das pernas internas do mesmo produto/lote deve ser zero. Para entrada/saída/ajuste, o movimento declara explicitamente a natureza externa e a quantidade total alterada.

**Invariantes do ledger**
- Só movimentos confirmados são contabilizados; rascunhos e pedidos não alteram saldo.
- Cabeçalho e todas as linhas, atualização das projeções, reserva/conclusão de idempotência e auditoria de sucesso são gravados na mesma transação.
- Movimento confirmado e linhas correspondentes são imutáveis. Correção cria movimento compensatório ligado ao original.
- Uma compensação não apaga nem altera o evento original; deve impedir compensação duplicada acima da quantidade ainda reversível.
- O saldo de cada bucket é a soma de todos os deltas confirmados aplicáveis à sua chave.
- Não pode haver saldo AVAILABLE negativo. Regras para QUARANTINE e IN_TRANSIT também impedem saldo negativo.
- A validação de disponibilidade e a gravação têm de ocorrer dentro da mesma transação serializável/efetivamente exclusiva no SQLite, para impedir duas saídas concorrentes de consumirem o mesmo saldo.
- O ledger é a fonte de verdade; reconstruir a projeção deve produzir exatamente os mesmos saldos, por produto, localização, lote e bucket.

### 11.4 Identidade e projeção dos buckets

A identidade lógica proposta é:
- AVAILABLE e QUARANTINE: (product_id, location_id, lot_id, stock_bucket);
- IN_TRANSIT: (product_id, transfer_line_id, lot_id, stock_bucket).

Não depender de índice único com colunas nullable para garantir esta regra: em SQLite, valores NULL em índices únicos podem permitir duplicados. Duas alternativas seguras:
1. tabela de projeção com location_id NOT NULL e transfer_line_id NOT NULL em todas as linhas, usando um identificador técnico reservado para a dimensão não aplicável; ou
2. dois índices únicos parciais, um para buckets locais (stock_bucket IN ('AVAILABLE','QUARANTINE')) e outro para trânsito (stock_bucket='IN_TRANSIT'), cada um com as colunas obrigatórias correspondentes.

**Preferência:** índices únicos parciais, se a versão SQLite efetivamente suportada pelo minSdk/Room os aceitar e os testes de migração confirmarem. Caso contrário, usar tabelas separadas de projeção local e trânsito, ou chave técnica não nula com constraints explícitas. Não usar strings vazias ou IDs sentinela sem contrato e validação.

### 11.5 V5-05 — trânsito e receções parciais

O trânsito é propriedade de uma linha de transferência expedida, não uma localização genérica. A quantidade em trânsito de uma linha é:

em_transito = expedido - soma(receções aceites) - soma(regularizações finais aprovadas)

As receções são eventos incrementais e imutáveis. Cada receção indica, por linha, a quantidade efetivamente apresentada e a quantidade aceite, podendo dividir a quantidade aceite entre AVAILABLE e QUARANTINE. A soma aceite numa receção não pode exceder a quantidade ainda em trânsito. Excesso físico observado é uma ocorrência, não uma receção acima do expedido sem autorização.

**Fluxo formal**
1. Antes da expedição, a transferência é rascunho e não reserva nem movimenta stock, salvo se uma futura decisão aprovar reserva separada.
2. A confirmação da expedição valida disponibilidade, regista movimento de transferência e, na mesma transação, debita AVAILABLE na origem e credita IN_TRANSIT na linha de transferência.
3. Cada receção parcial cria um evento de receção e movimento que debita IN_TRANSIT e credita AVAILABLE e/ou QUARANTINE no destino. A soma de todas as receções não pode exceder o expedido.
4. O remanescente continua IN_TRANSIT e a transferência permanece parcialmente recebida.
5. A conclusão só ocorre quando a quantidade em trânsito for zero e todas as ocorrências obrigatórias estiverem resolvidas ou formalmente encerradas segundo a política aprovada.
6. Falta ou dano não reduz trânsito automaticamente. Até decisão, a quantidade não reconciliada continua em trânsito/estado sob investigação.
7. Uma perda confirmada exige decisão autorizada e movimento explícito que debita IN_TRANSIT para uma conta externa de perda, mantendo ocorrência, responsável, motivo e prova/referência.
8. Uma devolução à origem é outra transferência/evento rastreável; não editar a expedição original.
9. A mesma operação/fase repetida com a mesma chave e payload devolve o resultado original; chave igual com payload diferente é conflito.

**Exemplo de controlo (não é regra de escala):** expedem-se 100 unidades; a primeira receção aceita 60; ficam 40 em trânsito. A segunda aceita 35 e coloca 5 em quarentena; ficam 0 em trânsito, com 95 recebidas no destino e 5 sob quarentena. Se apenas 35 fossem apresentadas e aceites na segunda receção, 5 continuariam em trânsito até investigação/regularização; não se consideram perda automaticamente.

### 11.6 Constraints e testes adicionais obrigatórios

- quantity_scale >= 0; quantity_atoms <> 0 nas linhas de movimento.
- Numerador e denominador da conversão estritamente positivos; conversão-base 1/1; fator reduzido validado no domínio.
- IN_TRANSIT exige transfer_line_id; buckets locais exigem location_id; trânsito não pode ser associado a localização física.
- Linha de trânsito referencia uma linha expedida e o mesmo produto/lote; transferência não pode ter origem igual ao destino.
- Quantidade recebida não negativa; quantidade aceite acumulada não excede expedido; estas verificações exigem transação e consulta agregada, não apenas CHECK local.
- Receção e expedição têm chave de idempotência por fase; duas fases distintas podem pertencer à mesma operação global.
- Testar limites Long.MIN_VALUE/Long.MAX_VALUE, overflow de soma, produto de fatores grandes, denominador não divisível, decimal com zeros finais, entrada com vírgula/ponto conforme locale, escala zero, escala alta e conversão que produz fração de átomo.
- Testar duas saídas concorrentes, duas receções concorrentes para a mesma linha, repetição após timeout e crash antes/depois do commit.
- Testar reconstrução integral do ledger incluindo trânsito parcial, quarentena, perdas aprovadas e compensações.
- Testar índices únicos parciais no SQLite real usado pelo Android API mínimo suportado, não apenas numa base SQLite de desktop.

### 11.7 Atualização do estado das decisões

| ID | Estado após aprofundamento v0.2 |
|---|---|
| V5-01 | **Proposta preferencial definida:** inteiro escalado por produto, cálculo intermédio BigInteger/BigDecimal, overflow rejeitado. Escala máxima e limites operacionais ainda pendentes. |
| V5-02 | **Semântica definida:** conversões racionais exatas, sem arredondamento implícito. Limites de armazenamento dos fatores ainda pendentes. |
| V5-05 | **Fluxo formalizado:** bucket por linha expedida, receção parcial incremental, remanescente permanece em trânsito, perda só por regularização autorizada. Requer revisão contra a matriz operacional. |

**Conclusão v0.2:** o modelo matemático e o fluxo contabilístico ficam suficientemente definidos para revisão técnica, mas não para implementação. Permanecem pendentes os limites numéricos de produto/fator, a escolha final de índices compatíveis com a SQLite mínima, e as decisões V5-03, V5-04, V5-06, V5-07 e V5-08. A proposta continua em rascunho.


---

## 12. Propostas para fechar as decisões V5-03, V5-04, V5-06, V5-07 e V5-08

Esta secção apresenta recomendações para revisão. Nenhuma destas políticas deve ser tratada como decisão aprovada até ser confrontada com a operação real e registada na matriz normativa.

### 12.1 V5-03 — unicidade e hierarquia de localizações

**Proposta preferencial: nome normalizado único entre irmãos, não global.**

Razão: nomes como “Armazém”, “Loja” ou “Frio” podem repetir-se legitimamente em instalações diferentes. A identidade é o ID; o nome é único apenas dentro do mesmo pai. Localizações de topo (sem pai) formam um único conjunto de irmãos.

Contrato proposto:
- guardar name como apresentação e name_normalized para comparação;
- normalizar com Unicode NFC, trim, colapso de espaços internos e regra de comparação case-insensitive estável;
- definir explicitamente se acentos são significativos; proposta: preservar acentos, ignorar apenas diferenças de maiúsculas/minúsculas;
- impedir parent_location_id = id;
- impedir ciclos na hierarquia, incluindo ciclos indiretos, no serviço transacional;
- impedir desativar uma localização que tenha stock disponível/quarentena, trânsito associado ou operações abertas, salvo fluxo explícito de transferência/encerramento;
- não apagar localizações referenciadas por movimentos ou inventários;
- mudança de nome não altera snapshots históricos que precisem de reproduzir documentos antigos.

No SQLite, a unicidade de raízes e filhos pode ser protegida por índices únicos parciais:
- índice único em name_normalized para parent_location_id IS NULL;
- índice único em (parent_location_id, name_normalized) para parent_location_id IS NOT NULL.

A criação de hierarquia deve validar ciclos no domínio dentro da transação. FK e índice não bastam para detetar ciclos arbitrários.

### 12.2 V5-04 — validade como data civil

**Proposta preferencial: armazenar validade como data civil, sem hora e sem fuso horário.**

A validade de lote é normalmente uma data de calendário impressa na embalagem; converter para instante UTC pode deslocar o dia conforme o fuso do dispositivo.

Contrato proposto:
- expires_on_epoch_day INTEGER NULL, número de dias desde 1970-01-01 segundo calendário ISO/Gregoriano;
- manufactured_on_epoch_day INTEGER NULL, com a mesma semântica, quando aplicável;
- camada Kotlin usa LocalDate e converte com toEpochDay()/ofEpochDay();
- não usar meia-noite UTC nem timestamp local para validade;
- preservar o texto original do rótulo apenas se houver necessidade operacional de auditoria;
- validar expires_on >= manufactured_on quando ambos existirem, salvo exceção documentada;
- política FEFO ordena primeiro lotes com validade conhecida mais próxima; lotes sem validade ficam depois dos lotes datados e a política de utilização deve ser explícita;
- produto sem controlo de validade mantém expires_on NULL; não inventar datas.

Datas de criação, atualização, expedição e auditoria continuam a ser instantes UTC em epoch millis. Data civil e instante são conceitos distintos e não devem partilhar a mesma coluna/semântica.

### 12.3 V5-06 — papéis, permissões e segregação de funções

**Proposta preferencial:** autorização centralizada no serviço de domínio, com permissões por ação e contexto, e não condicionada apenas pelo nome do ecrã ou botão.

Matriz inicial proposta para revisão:

| Ação | Administrador | Gerente | Operador | Auditor |
|---|---:|---:|---:|---:|
| Consultar stock e histórico | Sim | Sim | Sim | Sim |
| Gerir utilizadores e papéis | Sim | Não | Não | Não |
| Gerir categorias e localizações | Sim | Sim | Não | Não |
| Criar/editar rascunho de operação | Sim | Sim | Sim | Não |
| Confirmar entrada/saída normal | Sim | Sim | Sim, dentro do limite atribuído | Não |
| Expedir transferência | Sim | Sim | Sim, se autorizado | Não |
| Confirmar receção | Sim | Sim | Sim, se autorizado | Não |
| Abrir ocorrência/divergência | Sim | Sim | Sim | Não |
| Aprovar ajuste de stock | Sim, sem aprovar o próprio | Sim, sem aprovar o próprio | Não | Não |
| Encerrar perda/regularização | Sim, com segregação | Sim, com segregação | Não | Não |
| Iniciar/rever inventário | Sim | Sim | Sim, para contagem | Consulta |
| Aprovar divergência de inventário | Sim, sem aprovar a própria contagem | Sim, sem aprovar a própria contagem | Não | Não |
| Consultar/exportar auditoria | Sim | Sim | Não, salvo permissão | Sim |
| Executar backup/restauro | Sim | Não por padrão | Não | Não |

Regras obrigatórias:
- o autor de um ajuste não pode aprovar o próprio ajuste;
- o operador que efetuou a contagem não aprova a divergência dessa mesma contagem;
- a segregação deve ser verificada no serviço, usando identidade autenticada atual;
- permissões específicas podem ser restringidas por localização, valor/quantidade e tipo de operação, mas os limites ainda precisam de decisão;
- papel desconhecido, utilizador desativado ou sessão inválida resulta em negação;
- alterações de papéis são auditadas e não reescrevem a autoria histórica;
- se não existir segundo utilizador autorizado, o sistema deve bloquear a aprovação segregada e apresentar o procedimento de exceção aprovado; não deve permitir autoaprovação silenciosa.

A tabela user_role_assignments deve ter estado e intervalo de validade quando necessário. O papel efetivo resulta das atribuições ativas; não duplicar um campo role em auth_users sem uma estratégia de migração e compatibilidade.

### 12.4 V5-07 — retenção e integridade da auditoria

**Proposta preferencial: não eliminar automaticamente eventos de auditoria operacional.**

Sem requisito legal/contratual confirmado para prazos menores, a aplicação não deve apagar auditoria por idade, limite de armazenamento ou limpeza automática. A auditoria deve ser exportável e incluída no backup integral.

Contrato proposto:
- eventos append-only, sem UPDATE/DELETE pela aplicação;
- guardar ator, ação, entidade, ID, instante UTC, resultado, motivo, operation_id e referências relevantes;
- não guardar PIN, password, hash de credenciais, tokens, segredos ou conteúdo pessoal desnecessário;
- correção de erro de auditoria é novo evento de retificação, nunca alteração retroativa;
- exportação deve incluir intervalo, filtros, contagem, versão do formato e integridade verificável;
- backups devem preservar ordem lógica e IDs; a restauração não pode duplicar eventos se for repetida;
- política de arquivo externo e proteção do ficheiro exportado deve ser definida antes de produção;
- qualquer futura retenção limitada exige requisito legal/operacional, aprovação, exportação verificável, trilho de eliminação e testes de recuperação.

A auditoria de autenticação existente (auth_audit_events) e a auditoria de domínio (stock_audit_events) devem manter responsabilidades separadas, ainda que os relatórios possam apresentá-las numa visão unificada.

### 12.5 V5-08 — compatibilidade entre versões do backup

**Proposta preferencial: importadores versionados e migração explícita; nunca reinterpretar um snapshot silenciosamente.**

Política proposta:
- cada ficheiro declara format_version, app/database schema version, versão do codec e metadados de integridade;
- o importador valida a versão antes de ler os dados;
- snapshot V1 (sem ledger/localizações) pode ser importado numa aplicação V5 através de adaptador V1→modelo atual, preservando utilizadores, auditoria de autenticação, categorias, setores e produtos;
- esse adaptador não cria stock, localizações, lotes ou movimentos históricos que não existam no snapshot;
- após importação V1, a base V5 mantém-se sem saldo até ser executada abertura explícita e aprovada de stock;
- snapshot V2/V5 não pode ser restaurado por uma aplicação antiga que não reconheça o formato; deve ser rejeitado antes de alterar a base, com mensagem de versão incompatível;
- não fazer downgrade automático de backup V5 para V1, porque isso perderia ledger, transferências, inventários e auditoria;
- validação completa do ficheiro, hashes, estrutura, limites e relações ocorre antes de iniciar a transação de restauro;
- restauro aplica-se integralmente ou não aplica nada; falha reverte todas as alterações;
- preservar auth_security_state local do dispositivo, conforme política V1, salvo decisão de produto futura e explícita;
- após restauro, reconstruir/validar projeções a partir do ledger e executar verificações de integridade;
- o formato deve permitir migração sequencial (por exemplo V1→V2→V3) com testes próprios para cada adaptador suportado.

A matriz de compatibilidade deve declarar, por versão de aplicação e formato, se a operação é suportada, migrável ou rejeitada. Não confiar apenas no número da versão da base de dados Room para inferir a versão do ficheiro de backup.

### 12.6 Quadro de decisões para revisão

| ID | Recomendação | Risco se não for fechado | Estado |
|---|---|---|---|
| V5-03 | nome normalizado único por localização-pai | duplicados ambíguos e hierarquia inconsistente | Proposta |
| V5-04 | validade em LocalDate/epoch day | alteração de dia por fuso horário | Proposta |
| V5-06 | matriz por ação e segregação de funções | autoaprovação e operações não autorizadas | Proposta |
| V5-07 | auditoria append-only sem eliminação automática | perda de rastreabilidade | Proposta |
| V5-08 | adaptadores versionados; V5 rejeitado por app antiga | perda silenciosa ou corrupção de dados | Proposta |

**Conclusão v0.3:** as cinco decisões têm agora uma recomendação concreta e respetiva justificação técnica. Continuam pendentes de aprovação formal e de validação cruzada com a matriz de decisões operacionais. A especificação não deve ser marcada como aprovada nem convertida em código antes dessa revisão.


---

## 13. Contrato físico preliminar — tabelas, chaves e constraints (v0.4)

**Estado:** proposta para revisão. Não constitui ainda SQL aprovado para migração nem entidades Kotlin implementadas.

### 13.1 Princípios Room/SQLite

1. IDs de negócio são TEXT NOT NULL gerados pela aplicação; não depender de rowid como identidade.
2. Instantes de evento são INTEGER em epoch millis UTC; fabrico/validade são INTEGER epoch day.
3. Quantidades são INTEGER em átomos. Cálculos intermédios usam BigInteger/BigDecimal e persistem apenas resultados exatos dentro do intervalo Long.
4. FKs usam ON UPDATE RESTRICT; entidades com histórico usam ON DELETE RESTRICT. Desativar em vez de apagar.
5. Estados têm vocabulário fechado validado no domínio e CHECK quando estável.
6. Projeções são reconstruíveis; o ledger é a fonte de verdade.
7. FKs e CHECK protegem invariantes locais. Saldos não negativos, receções acumuladas, segregação e ciclos hierárquicos exigem serviço transacional e testes concorrentes.

### 13.2 Evolução de stock_products

Preservar a tabela v4 e os seus IDs, códigos, categoria, unidade-base, tipo de quantidade e timestamps.

Colunas adicionais propostas:
- quantity_scale INTEGER NOT NULL DEFAULT 0 CHECK(quantity_scale >= 0);
- lot_tracking_enabled INTEGER NOT NULL DEFAULT 0 CHECK(lot_tracking_enabled IN (0,1));
- expiry_tracking_enabled INTEGER NOT NULL DEFAULT 0 CHECK(expiry_tracking_enabled IN (0,1)).

Produtos existentes recebem escala zero, pois não existem movimentos históricos que justifiquem inferir casas decimais. Escala configurável antes do primeiro movimento confirmado e imutável depois. CONTAVEL exige escala zero. Não criar lotes nem saldos fictícios na migração. Preservar os índices existentes de categoria, nome e código normalizado.

### 13.3 Dicionário de tabelas v5

| Tabela | Finalidade | Relações essenciais |
|---|---|---|
| stock_locations | hierarquia de locais | parent_location_id autorreferente |
| stock_product_units | conversões por produto | stock_products |
| stock_lots | lote, fabrico e validade | stock_products |
| stock_movements | cabeçalho imutável do evento | auth_users, movimento compensado |
| stock_movement_lines | pernas assinadas do ledger | movimento, produto, lote, local ou trânsito |
| stock_balance_projection | saldo derivado por bucket | produto, lote, local ou trânsito |
| stock_transfers | cabeçalho de transferência | locais e utilizadores |
| stock_transfer_lines | quantidade expedida por produto/lote | transferência, produto, lote |
| stock_transfer_receipts | eventos de receção parcial | transferência, utilizador |
| stock_transfer_receipt_lines | quantidades apresentadas/aceites | receção, linha expedida |
| stock_transfer_occurrences | falta, dano e investigação | transferência, linha, receção |
| stock_inventories | sessão de inventário | localização e responsáveis |
| stock_inventory_lines | snapshot contado | inventário, produto, lote |
| stock_inventory_count_events | contagens/recontagens imutáveis | linha, contador |
| stock_adjustment_approvals | aprovação segregada | operação, solicitante, aprovador |
| operation_requests | idempotência por operação/fase | ator e resultado |
| stock_audit_events | auditoria append-only | ator, entidade, operação |
| user_role_assignments | papéis e âmbito | utilizador e localização opcional |

### 13.4 SQL de referência — localizações, unidades e lotes

O SQL é ilustrativo. A ordem de criação, os índices e a validação Room ainda precisam de testes na versão SQLite realmente suportada.

```sql
CREATE TABLE stock_locations (
  id TEXT NOT NULL PRIMARY KEY,
  parent_location_id TEXT,
  name TEXT NOT NULL,
  name_normalized TEXT NOT NULL,
  location_type TEXT NOT NULL,
  is_active INTEGER NOT NULL CHECK (is_active IN (0,1)),
  created_at_utc_millis INTEGER NOT NULL,
  updated_at_utc_millis INTEGER NOT NULL,
  FOREIGN KEY(parent_location_id)
    REFERENCES stock_locations(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (parent_location_id IS NULL OR parent_location_id <> id)
);

CREATE UNIQUE INDEX ux_stock_locations_root_name
  ON stock_locations(name_normalized)
  WHERE parent_location_id IS NULL;

CREATE UNIQUE INDEX ux_stock_locations_child_name
  ON stock_locations(parent_location_id, name_normalized)
  WHERE parent_location_id IS NOT NULL;

CREATE TABLE stock_product_units (
  id TEXT NOT NULL PRIMARY KEY,
  product_id TEXT NOT NULL,
  unit_code TEXT NOT NULL,
  unit_name TEXT NOT NULL,
  factor_numerator TEXT NOT NULL,
  factor_denominator TEXT NOT NULL,
  is_base_unit INTEGER NOT NULL CHECK (is_base_unit IN (0,1)),
  is_active INTEGER NOT NULL CHECK (is_active IN (0,1)),
  created_at_utc_millis INTEGER NOT NULL,
  FOREIGN KEY(product_id) REFERENCES stock_products(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  UNIQUE(product_id, unit_code),
  CHECK (length(factor_numerator) > 0),
  CHECK (length(factor_denominator) > 0)
);

CREATE UNIQUE INDEX ux_stock_product_units_one_base
  ON stock_product_units(product_id)
  WHERE is_base_unit = 1;

CREATE TABLE stock_lots (
  id TEXT NOT NULL PRIMARY KEY,
  product_id TEXT NOT NULL,
  lot_code TEXT NOT NULL,
  lot_code_normalized TEXT NOT NULL,
  manufactured_on_epoch_day INTEGER,
  expires_on_epoch_day INTEGER,
  created_at_utc_millis INTEGER NOT NULL,
  FOREIGN KEY(product_id) REFERENCES stock_products(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  UNIQUE(product_id, lot_code_normalized),
  CHECK (
    manufactured_on_epoch_day IS NULL OR
    expires_on_epoch_day IS NULL OR
    expires_on_epoch_day >= manufactured_on_epoch_day
  )
);
```

### 13.5 SQL de referência — ledger

```sql
CREATE TABLE stock_movements (
  id TEXT NOT NULL PRIMARY KEY,
  movement_type TEXT NOT NULL,
  status TEXT NOT NULL,
  occurred_at_utc_millis INTEGER NOT NULL,
  created_at_utc_millis INTEGER NOT NULL,
  created_by_user_id TEXT NOT NULL,
  reason_code TEXT NOT NULL,
  reference_text TEXT,
  reverses_movement_id TEXT,
  operation_request_id TEXT NOT NULL,
  FOREIGN KEY(created_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(reverses_movement_id) REFERENCES stock_movements(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (status IN ('DRAFT','CONFIRMED','CANCELLED')),
  CHECK (movement_type IN (
    'OPENING_BALANCE','RECEIPT','ISSUE','TRANSFER_DISPATCH',
    'TRANSFER_RECEIPT','QUARANTINE_RELEASE','LOSS','ADJUSTMENT',
    'REVERSAL'
  ))
);

CREATE UNIQUE INDEX ux_stock_movements_one_reversal
  ON stock_movements(reverses_movement_id)
  WHERE reverses_movement_id IS NOT NULL;

CREATE TABLE stock_movement_lines (
  id TEXT NOT NULL PRIMARY KEY,
  movement_id TEXT NOT NULL,
  product_id TEXT NOT NULL,
  lot_id TEXT,
  location_id TEXT,
  transfer_line_id TEXT,
  bucket_type TEXT NOT NULL,
  quantity_atoms INTEGER NOT NULL,
  quantity_scale INTEGER NOT NULL CHECK (quantity_scale >= 0),
  input_unit_code TEXT,
  input_quantity_text TEXT,
  conversion_numerator TEXT,
  conversion_denominator TEXT,
  created_at_utc_millis INTEGER NOT NULL,
  FOREIGN KEY(movement_id) REFERENCES stock_movements(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(product_id) REFERENCES stock_products(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(lot_id) REFERENCES stock_lots(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(location_id) REFERENCES stock_locations(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (quantity_atoms <> 0),
  CHECK (bucket_type IN ('AVAILABLE','QUARANTINE','IN_TRANSIT')),
  CHECK (
    (bucket_type = 'IN_TRANSIT' AND transfer_line_id IS NOT NULL
      AND location_id IS NULL)
    OR
    (bucket_type IN ('AVAILABLE','QUARANTINE')
      AND location_id IS NOT NULL AND transfer_line_id IS NULL)
  )
);
```

**Dependência circular identificada:** movement_lines referencia transfer_lines para identificar trânsito, enquanto transfer_lines poderá precisar de referenciar o movimento de expedição. A implementação deve quebrar o ciclo com uma tabela de referência de trânsito independente ou removendo a FK inversa do cabeçalho da transferência. Não aceitar FK circular como detalhe incidental.

### 13.6 SQL de referência — transferências e receções

```sql
CREATE TABLE stock_transfers (
  id TEXT NOT NULL PRIMARY KEY,
  origin_location_id TEXT NOT NULL,
  destination_location_id TEXT NOT NULL,
  status TEXT NOT NULL,
  created_at_utc_millis INTEGER NOT NULL,
  created_by_user_id TEXT NOT NULL,
  dispatched_at_utc_millis INTEGER,
  dispatched_by_user_id TEXT,
  FOREIGN KEY(origin_location_id) REFERENCES stock_locations(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(destination_location_id) REFERENCES stock_locations(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(created_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(dispatched_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (origin_location_id <> destination_location_id),
  CHECK (status IN (
    'DRAFT','DISPATCHED','PARTIALLY_RECEIVED','RECEIVED',
    'UNDER_INVESTIGATION','CLOSED','CANCELLED'
  ))
);

CREATE TABLE stock_transfer_lines (
  id TEXT NOT NULL PRIMARY KEY,
  transfer_id TEXT NOT NULL,
  product_id TEXT NOT NULL,
  lot_id TEXT,
  dispatched_atoms INTEGER NOT NULL CHECK (dispatched_atoms > 0),
  quantity_scale INTEGER NOT NULL CHECK (quantity_scale >= 0),
  created_at_utc_millis INTEGER NOT NULL,
  FOREIGN KEY(transfer_id) REFERENCES stock_transfers(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(product_id) REFERENCES stock_products(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(lot_id) REFERENCES stock_lots(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT
);

CREATE TABLE stock_transfer_receipts (
  id TEXT NOT NULL PRIMARY KEY,
  transfer_id TEXT NOT NULL,
  received_at_utc_millis INTEGER NOT NULL,
  received_by_user_id TEXT NOT NULL,
  reference_text TEXT,
  operation_request_id TEXT NOT NULL,
  FOREIGN KEY(transfer_id) REFERENCES stock_transfers(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(received_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT
);

CREATE TABLE stock_transfer_receipt_lines (
  id TEXT NOT NULL PRIMARY KEY,
  receipt_id TEXT NOT NULL,
  transfer_line_id TEXT NOT NULL,
  presented_atoms INTEGER NOT NULL CHECK (presented_atoms >= 0),
  accepted_available_atoms INTEGER NOT NULL CHECK (accepted_available_atoms >= 0),
  accepted_quarantine_atoms INTEGER NOT NULL CHECK (accepted_quarantine_atoms >= 0),
  quantity_scale INTEGER NOT NULL CHECK (quantity_scale >= 0),
  FOREIGN KEY(receipt_id) REFERENCES stock_transfer_receipts(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(transfer_line_id) REFERENCES stock_transfer_lines(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (
    accepted_available_atoms + accepted_quarantine_atoms
      <= presented_atoms
  )
);

CREATE TABLE stock_transfer_occurrences (
  id TEXT NOT NULL PRIMARY KEY,
  transfer_id TEXT NOT NULL,
  transfer_line_id TEXT,
  receipt_id TEXT,
  occurrence_type TEXT NOT NULL,
  status TEXT NOT NULL,
  reported_atoms INTEGER,
  reason_text TEXT NOT NULL,
  reported_at_utc_millis INTEGER NOT NULL,
  reported_by_user_id TEXT NOT NULL,
  resolved_at_utc_millis INTEGER,
  resolved_by_user_id TEXT,
  resolution_reference TEXT,
  FOREIGN KEY(transfer_id) REFERENCES stock_transfers(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(transfer_line_id) REFERENCES stock_transfer_lines(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(receipt_id) REFERENCES stock_transfer_receipts(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(reported_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(resolved_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT
);
```

A soma aceite por linha expedida deve ser verificada dentro de transação: SUM(accepted_available_atoms + accepted_quarantine_atoms) não pode exceder dispatched_atoms. Excesso físico apresentado gera ocorrência e não crédito automático. A soma deve ser calculada com proteção contra overflow; não confiar numa agregação SQLite sem limites formais.

### 13.7 Projeção de saldos e chaves nullable

A projeção tem de representar produto, lote opcional, bucket e localização ou linha de trânsito. SQLite permite múltiplas linhas com NULL em índices UNIQUE; logo, índice simples com lot_id nullable não garante unicidade para produtos sem lote.

Alternativas a validar:
1. índices únicos por expressão IFNULL(lot_id, token reservado), separados por buckets locais e trânsito;
2. dimensão explícita de lote não rastreado com ID reservado e FK;
3. duas tabelas de projeção: local e trânsito.

A opção 1 é compacta, mas índices por expressão podem exigir criação manual e validação específica no Room. A opção 2 exige contrato rigoroso para o ID reservado. A opção 3 é mais explícita, mas duplica parte da estrutura. A decisão fica aberta até testes com a versão SQLite mínima.

### 13.8 Índices mínimos candidatos

- Localizações: unicidade parcial de raízes/irmãos; índice por parent_location_id.
- Unidades: UNIQUE(product_id, unit_code), um registo-base por produto.
- Lotes: UNIQUE(product_id, lot_code_normalized), índice (product_id, expires_on_epoch_day) para FEFO.
- Movimentos: occurred_at_utc_millis; (movement_type, occurred_at_utc_millis); (created_by_user_id, occurred_at_utc_millis).
- Linhas: movement_id; (product_id, lot_id); (location_id, product_id, bucket_type); (transfer_line_id, bucket_type).
- Transferências: (status, created_at_utc_millis), (origin_location_id, status), (destination_location_id, status).
- Receções: (transfer_id, received_at_utc_millis); linhas por transfer_line_id.
- Ocorrências: (transfer_id, status).
- Inventários: localização/estado; linhas por inventário/produto; contagens por linha/instante.
- Auditoria: instante, ator e entidade.
- Idempotência: chave de operação e fase únicas.

Cada índice deverá corresponder a uma consulta real e ser revisto contra redundância.

### 13.9 Migração v4→v5 — sequência segura

1. Validar integridade e FKs da base v4 antes da migração.
2. Capturar contagens e IDs das seis tabelas existentes em testes de migração.
3. Adicionar colunas de configuração em stock_products com defaults seguros; reconstruir a tabela apenas se necessário e com cópia/verificação integral.
4. Criar novas tabelas sem inserir localizações, lotes, movimentos ou saldos artificiais.
5. Criar FKs e índices numa ordem que evite dependências circulares.
6. Não gerar movimentos SALDO_INICIAL automaticamente.
7. Executar PRAGMA foreign_key_check e PRAGMA integrity_check.
8. Atualizar Room para versão 5 apenas quando schema exportado corresponder às entidades e índices reais.
9. Testar base vazia e base representativa, códigos nulos, categorias, produtos inativos, CONTAVEL e MENSURAVEL.
10. Testar rollback e confirmar que nenhuma falha deixa migração parcial.
11. Não usar fallbackToDestructiveMigration.

**Condição de aprovação:** MigrationTestHelper v4→v5, validação de todas as FKs/índices, preservação de dados antigos e arranque instrumentado em API mínima e Android recente.

### 13.10 Pendências encontradas nesta passagem

- Resolver a dependência circular entre linha do ledger e linha de transferência.
- Fechar estratégia da projeção para lotes nulos e unicidade.
- Definir limites máximos para numerador/denominador, ou manter TEXT canónico com limites de tamanho e parser estrito.
- Detalhar DDL de inventários, aprovações, auditoria, idempotência e papéis.
- Confirmar vocabulário final dos estados e tipos contra os serviços e decisões operacionais existentes.
- Validar suporte dos índices parciais/por expressão no SQLite real e a compatibilidade do schema exportado Room.

**Conclusão v0.4:** existe agora um primeiro contrato físico com tabelas, colunas, FKs, constraints, índices candidatos e sequência de migração. Foram registados explicitamente os riscos ainda não resolvidos. Nenhum código da aplicação ou schema Room foi alterado nesta fase.


---

## 14. Contratos físicos complementares — inventário, idempotência, auditoria e permissões (v0.5)

**Estado:** proposta de revisão. Esta secção completa os grupos de tabelas ainda sem DDL e corrige uma restrição identificada na primeira passagem.

### 14.1 Correção necessária — movimentos compensatórios

A proposta anterior indicou um índice único em reverses_movement_id. Essa unicidade é demasiado restritiva: impediria mais de uma compensação parcial do mesmo movimento, mesmo quando a soma das compensações ainda fosse inferior ou igual ao montante reversível.

**Correção:** não criar índice UNIQUE em reverses_movement_id. Criar índice normal para consulta e impor no serviço transacional que:
- todas as compensações referenciam o movimento original;
- produto, lote, bucket e dimensões coincidem com as linhas originais compensadas;
- a soma absoluta já compensada, mais a nova compensação, nunca excede o valor reversível;
- a compensação total não pode ser repetida;
- compensação de compensação segue política explícita e cria novo evento relacionado, sem editar eventos anteriores.

A validação agregada usa BigInteger e ocorre na mesma transação que insere o movimento compensatório.

### 14.2 Inventários

O inventário regista um snapshot lógico da sessão e eventos de contagem imutáveis. Não altera saldos até à aprovação e confirmação dos ajustes correspondentes.

```sql
CREATE TABLE stock_inventories (
  id TEXT NOT NULL PRIMARY KEY,
  location_id TEXT NOT NULL,
  status TEXT NOT NULL,
  scope_type TEXT NOT NULL,
  started_at_utc_millis INTEGER NOT NULL,
  started_by_user_id TEXT NOT NULL,
  closed_at_utc_millis INTEGER,
  closed_by_user_id TEXT,
  reference_text TEXT,
  FOREIGN KEY(location_id) REFERENCES stock_locations(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(started_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(closed_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (status IN (
    'DRAFT','COUNTING','REVIEW','PENDING_APPROVAL',
    'ADJUSTED','CLOSED','CANCELLED'
  )),
  CHECK (scope_type IN ('FULL_LOCATION','SELECTED_PRODUCTS','SELECTED_CATEGORIES'))
);

CREATE TABLE stock_inventory_lines (
  id TEXT NOT NULL PRIMARY KEY,
  inventory_id TEXT NOT NULL,
  product_id TEXT NOT NULL,
  lot_id TEXT,
  expected_atoms_snapshot INTEGER NOT NULL,
  quantity_scale INTEGER NOT NULL CHECK (quantity_scale >= 0),
  count_status TEXT NOT NULL,
  final_count_atoms INTEGER,
  FOREIGN KEY(inventory_id) REFERENCES stock_inventories(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(product_id) REFERENCES stock_products(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(lot_id) REFERENCES stock_lots(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (count_status IN ('PENDING','COUNTED','RECOUNT_REQUIRED','REVIEWED'))
);

CREATE TABLE stock_inventory_count_events (
  id TEXT NOT NULL PRIMARY KEY,
  inventory_line_id TEXT NOT NULL,
  count_sequence INTEGER NOT NULL CHECK (count_sequence > 0),
  counted_atoms INTEGER NOT NULL CHECK (counted_atoms >= 0),
  counted_by_user_id TEXT NOT NULL,
  counted_at_utc_millis INTEGER NOT NULL,
  note TEXT,
  FOREIGN KEY(inventory_line_id) REFERENCES stock_inventory_lines(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(counted_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  UNIQUE(inventory_line_id, count_sequence)
);

CREATE INDEX ix_stock_inventories_location_status
  ON stock_inventories(location_id, status, started_at_utc_millis);

CREATE INDEX ix_stock_inventory_lines_inventory_product
  ON stock_inventory_lines(inventory_id, product_id);

CREATE INDEX ix_stock_inventory_count_events_line_time
  ON stock_inventory_count_events(inventory_line_id, counted_at_utc_millis);
```

Regras:
- expected_atoms_snapshot é o saldo esperado no instante de abertura/congelamento do inventário, não uma cópia mutável da projeção.
- Cada recontagem cria novo count_event; não sobrescreve o evento anterior.
- final_count_atoms é resultado consolidado de revisão e deve apontar para os eventos que o justificam (a relação de proveniência detalhada será fechada no modelo de auditoria).
- Linhas de inventário não geram movimento por si. A diferença só é aplicada após aprovação e movimento ADJUSTMENT associado.
- Um inventário fechado não pode ser reaberto para editar contagens; correções exigem nova sessão ou evento de retificação rastreável.
- O inventário precisa de definir como trata movimentos ocorridos durante a contagem: congelamento operacional, corte por instante/ledger sequence, ou contagem com reconciliação de movimentos concorrentes. Esta política é obrigatória antes de implementar.

### 14.3 Aprovação segregada de ajustes

```sql
CREATE TABLE stock_adjustment_approvals (
  id TEXT NOT NULL PRIMARY KEY,
  operation_request_id TEXT NOT NULL,
  movement_id TEXT,
  approval_status TEXT NOT NULL,
  requested_by_user_id TEXT NOT NULL,
  approved_by_user_id TEXT,
  requested_at_utc_millis INTEGER NOT NULL,
  approved_at_utc_millis INTEGER,
  reason_text TEXT NOT NULL,
  decision_note TEXT,
  FOREIGN KEY(movement_id) REFERENCES stock_movements(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(requested_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(approved_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (approval_status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
  CHECK (
    (approval_status = 'APPROVED'
      AND approved_by_user_id IS NOT NULL
      AND approved_at_utc_millis IS NOT NULL)
    OR approval_status <> 'APPROVED'
  ),
  CHECK (
    approved_by_user_id IS NULL OR
    approved_by_user_id <> requested_by_user_id
  )
);

CREATE INDEX ix_stock_adjustment_approvals_status_time
  ON stock_adjustment_approvals(approval_status, requested_at_utc_millis);
```

A constraint de não autoaprovação é repetida no serviço, usando a identidade autenticada efetiva. O registo de aprovação deve ser append-only na prática: uma decisão posterior é novo evento de decisão, não UPDATE que apaga o histórico anterior. O DDL acima é uma fotografia do estado atual e requer tabela de eventos de decisão se forem permitidas reavaliações.

### 14.4 Idempotência por operação e fase

```sql
CREATE TABLE operation_requests (
  id TEXT NOT NULL PRIMARY KEY,
  operation_key TEXT NOT NULL,
  phase_key TEXT NOT NULL,
  request_fingerprint TEXT NOT NULL,
  operation_type TEXT NOT NULL,
  status TEXT NOT NULL,
  actor_user_id TEXT NOT NULL,
  created_at_utc_millis INTEGER NOT NULL,
  completed_at_utc_millis INTEGER,
  result_entity_type TEXT,
  result_entity_id TEXT,
  failure_code TEXT,
  FOREIGN KEY(actor_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  UNIQUE(operation_key, phase_key),
  CHECK (status IN ('IN_PROGRESS','COMPLETED','REJECTED'))
);

CREATE INDEX ix_operation_requests_actor_time
  ON operation_requests(actor_user_id, created_at_utc_millis);
```

A chave de operação é criada pelo cliente uma vez por intenção lógica; phase_key identifica a fase concreta (por exemplo DISPATCH ou RECEIVE:<receipt-id>). request_fingerprint é hash canónico dos campos relevantes, não credenciais nem dados secretos.

Semântica:
- mesma chave/fase e mesmo fingerprint em estado COMPLETED devolve o resultado persistido;
- mesma chave/fase com fingerprint diferente retorna conflito e não altera dados;
- pedido IN_PROGRESS recuperado após crash exige regra de reconciliação transacional;
- movimento, projeção, estado COMPLETED e auditoria de sucesso são confirmados na mesma transação. Não deixar registo COMPLETED se a operação de stock falhar.
- erros rejeitados podem ser guardados fora da transação de stock ou como resultado de tentativa; não podem fingir que houve movimento confirmado.

### 14.5 Auditoria de domínio append-only

```sql
CREATE TABLE stock_audit_events (
  id TEXT NOT NULL PRIMARY KEY,
  occurred_at_utc_millis INTEGER NOT NULL,
  actor_user_id TEXT,
  action_code TEXT NOT NULL,
  entity_type TEXT NOT NULL,
  entity_id TEXT NOT NULL,
  operation_request_id TEXT,
  result_code TEXT NOT NULL,
  reason_text TEXT,
  details_json TEXT,
  FOREIGN KEY(actor_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(operation_request_id) REFERENCES operation_requests(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT
);

CREATE INDEX ix_stock_audit_events_time
  ON stock_audit_events(occurred_at_utc_millis);

CREATE INDEX ix_stock_audit_events_actor_time
  ON stock_audit_events(actor_user_id, occurred_at_utc_millis);

CREATE INDEX ix_stock_audit_events_entity
  ON stock_audit_events(entity_type, entity_id, occurred_at_utc_millis);
```

A aplicação não disponibiliza UPDATE/DELETE para eventos. A proteção deve existir também no desenho dos DAOs/repositórios e, se adequado, em triggers SQLite; triggers não substituem testes de autorização nem devem impedir migrações legítimas. details_json tem schema versionado, tamanho máximo e allowlist; não guardar PIN, hashes de senha, tokens, segredos ou dados pessoais desnecessários. Eventos de autenticação existentes permanecem em auth_audit_events, sem migração destrutiva ou mistura de responsabilidades.

### 14.6 Atribuições de papéis

```sql
CREATE TABLE user_role_assignments (
  id TEXT NOT NULL PRIMARY KEY,
  user_id TEXT NOT NULL,
  role_code TEXT NOT NULL,
  location_id TEXT,
  is_active INTEGER NOT NULL CHECK (is_active IN (0,1)),
  valid_from_utc_millis INTEGER NOT NULL,
  valid_until_utc_millis INTEGER,
  assigned_by_user_id TEXT NOT NULL,
  created_at_utc_millis INTEGER NOT NULL,
  FOREIGN KEY(user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(location_id) REFERENCES stock_locations(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(assigned_by_user_id) REFERENCES auth_users(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CHECK (role_code IN ('ADMIN','MANAGER','OPERATOR','AUDITOR')),
  CHECK (valid_until_utc_millis IS NULL OR
         valid_until_utc_millis > valid_from_utc_millis)
);

CREATE INDEX ix_user_role_assignments_user_active
  ON user_role_assignments(user_id, is_active, valid_from_utc_millis);

CREATE INDEX ix_user_role_assignments_location_role
  ON user_role_assignments(location_id, role_code, is_active);
```

A tabela permite múltiplas atribuições e âmbito por localização. A regra para impedir atribuições sobrepostas/contraditórias deve ser fechada no serviço e testada; índice simples não resolve intervalos temporais. Não migrar automaticamente is_initial_admin para ADMIN sem confirmar a política de bootstrap e o vínculo entre o administrador atual e a matriz de papéis. Preservar a autenticação atual; autorização v5 deve ser camada nova, não reescrita do login.

### 14.7 Inventário e concorrência — decisão obrigatória antes do código

Há três políticas possíveis para movimentos durante inventário:
1. bloquear entradas/saídas/transferências na localização durante a contagem;
2. registar um cutoff consistente no ledger e reconciliar movimentos posteriores;
3. contar com movimentos ativos e ajustar a contagem por delta temporal.

**Recomendação preliminar:** cutoff consistente com sequência monotónica de ledger e reconciliação de movimentos posteriores. Contudo, isso exige um ledger_sequence atribuído transacionalmente a cada movimento confirmado. A opção de congelamento é mais simples, mas pode parar operações reais. A decisão deve ser operacional, não escolhida apenas por facilidade de código.

### 14.8 Revisão de consistência da proposta v0.4

- Remover o índice único de compensação sugerido na secção 13.5; permitir compensações parciais múltiplas, com limite agregado verificado transacionalmente.
- Adicionar índice normal em stock_movements(reverses_movement_id).
- O SQL de stock_movement_lines ainda não define FK para transfer_line_id porque a dependência circular não está resolvida; não criar a coluna com FK até escolher o desenho final.
- A relação entre stock_adjustment_approvals e movimentos precisa de ciclo de vida definido: aprovação deve preceder confirmação do movimento, ou o pedido deve referenciar operation_request_id e o movimento ser associado após aprovação. Não permitir ajuste confirmado antes da aprovação exigida.
- O DDL de inventário requer decisão sobre cutoff/ledger_sequence antes de ser considerado fechado.
- A auditoria exige definição de canonicalização e limite para details_json e de proteção contra inserção fora dos serviços autorizados.

**Conclusão v0.5:** foram acrescentados contratos preliminares para inventários, aprovações, idempotência, auditoria e papéis. Também foi corrigida a restrição excessiva de uma compensação única por movimento. O desenho físico está mais completo, mas ainda existem decisões transacionais e de ciclo de vida que devem ser resolvidas antes de gerar entidades Room ou a migração v4→v5.


---

## 15. Resolução proposta do ciclo de trânsito e sequência do ledger (v0.6)

**Estado:** proposta corretiva para revisão. Esta secção substitui a referência direta de movement_lines para transfer_lines descrita como pendência nas secções 13 e 14.

### 15.1 Separar a identidade do trânsito da linha expedida

A linha de movimento não deve referenciar diretamente stock_transfer_lines. Introduzir uma entidade explícita stock_transit_accounts, criada para cada linha expedida e responsável pela identidade do saldo em trânsito.

Contrato proposto:
- stock_transfer_lines é criada antes da expedição e não precisa de FK para stock_movements;
- ao confirmar a expedição, criar stock_transit_accounts para as linhas expedidas;
- stock_transit_accounts referencia stock_transfer_lines por FK;
- stock_movement_lines referencia stock_transit_accounts por FK, em vez de stock_transfer_lines;
- stock_movements guarda source_entity_type/source_entity_id como referência auditável genérica à transferência/receção, sem FK polimórfica;
- stock_transfer_lines pode guardar dispatch_movement_id como FK opcional para o cabeçalho do movimento, mas a criação deve ocorrer em duas fases dentro da mesma transação: inserir movimento, depois atualizar a referência da linha. O movimento não aponta de volta para a linha, eliminando o ciclo.

DDL candidato:

```sql
CREATE TABLE stock_transit_accounts (
  id TEXT NOT NULL PRIMARY KEY,
  transfer_line_id TEXT NOT NULL,
  product_id TEXT NOT NULL,
  lot_id TEXT,
  quantity_scale INTEGER NOT NULL CHECK (quantity_scale >= 0),
  opened_atoms INTEGER NOT NULL CHECK (opened_atoms > 0),
  created_at_utc_millis INTEGER NOT NULL,
  FOREIGN KEY(transfer_line_id) REFERENCES stock_transfer_lines(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(product_id) REFERENCES stock_products(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  FOREIGN KEY(lot_id) REFERENCES stock_lots(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  UNIQUE(transfer_line_id)
);

ALTER TABLE stock_movement_lines
  ADD COLUMN transit_account_id TEXT
  REFERENCES stock_transit_accounts(id)
  ON UPDATE RESTRICT ON DELETE RESTRICT;
```

A tabela de movimento deve usar exatamente uma dimensão de destino:
- AVAILABLE/QUARANTINE: location_id obrigatório, transit_account_id nulo;
- IN_TRANSIT: transit_account_id obrigatório, location_id nulo.

A constraint CHECK correspondente deve ser ajustada para transit_account_id. Não manter simultaneamente transfer_line_id e transit_account_id como duas fontes de identidade do mesmo bucket.

A criação/expedição passa a ser:
1. criar transferência e linhas em DRAFT;
2. iniciar transação;
3. validar saldo disponível e autorização;
4. criar contas de trânsito para as linhas a expedir;
5. criar movimento confirmado com pernas negativas em AVAILABLE e positivas em IN_TRANSIT, apontando para as contas;
6. atualizar stock_transfer_lines.dispatch_movement_id, se esse campo for mantido;
7. atualizar projeções, idempotência e auditoria;
8. commit único.

A receção debita a conta de trânsito e credita os buckets locais AVAILABLE/QUARANTINE. O identificador da conta acompanha toda a cadeia de movimentos e ocorrências. Uma conta de trânsito encerrada mantém-se como registo histórico; não se apaga.

### 15.2 Sequência monotónica do ledger

Para suportar snapshots consistentes de inventário, relatórios e reconstrução determinística, cada movimento confirmado recebe ledger_sequence INTEGER NOT NULL UNIQUE.

Regras:
- a sequência é atribuída apenas na transação de confirmação;
- a atribuição ocorre na mesma transação que o movimento e as suas linhas;
- a ordem é monotónica dentro da base de dados, sem exigir que timestamps de relógio sejam monotónicos;
- rascunhos não recebem sequência;
- uma compensação recebe nova sequência; nunca reutiliza a sequência do original;
- reconstrução do saldo ordena por ledger_sequence, não por timestamp;
- a sequência não é recalculada nem renumerada após backup/restauro.

A atribuição deve ser serializada por transação de escrita SQLite. O serviço consulta o maior ledger_sequence e atribui o seguinte dentro da mesma transação; deve testar concorrência e overflow. Se o volume exigir uma tabela de contador, essa tabela será singleton, atualizada atomicamente e incluída no backup. Não usar timestamp como substituto da sequência.

### 15.3 Política recomendada para inventário com cutoff

**Recomendação técnica:** inventário por cutoff de ledger_sequence, sem bloquear globalmente a operação do armazém.

No início efetivo da contagem:
1. registar cutoff_ledger_sequence = maior sequência confirmada;
2. calcular expected_atoms_snapshot usando apenas movimentos até esse cutoff;
3. gravar o cutoff no cabeçalho do inventário;
4. contar fisicamente;
5. ao rever a contagem, considerar os movimentos posteriores ao cutoff para reconciliar o saldo esperado no instante da aprovação.

Fórmula conceptual:

saldo esperado ajustado = saldo no cutoff + movimentos líquidos posteriores ao cutoff até ao instante de reconciliação.

A contagem física representa o observado no instante real de contagem, que deve ser registado por linha/evento. Para cada linha, o serviço deve definir se a contagem é feita com pausa local de movimentação, ou se recolhe timestamp/cutoff individual. Uma sessão longa não pode assumir que todas as linhas foram contadas no mesmo instante.

Adicionar ao cabeçalho:
- cutoff_ledger_sequence INTEGER NOT NULL;
- snapshot_created_at_utc_millis INTEGER NOT NULL.

Adicionar a cada evento de contagem:
- counted_at_utc_millis INTEGER NOT NULL (já previsto);
- optional observed_ledger_sequence INTEGER, quando for possível obter o cutoff exato no momento da contagem.

A reconciliação precisa de tratar movimentos posteriores e anteriores à contagem de cada linha sem duplicar nem omitir quantidades. O cutoff global da sessão é base de snapshot; o instante de observação por linha é a referência física. Se não for possível estabelecer uma correspondência fiável entre o instante e o ledger, a aplicação deve exigir contagem numa janela controlada, em vez de produzir ajuste ambíguo.

### 15.4 Ajuste de migração ao DDL proposto

A migração v4→v5 não tem dados de ledger; por isso:
- não inserir stock_transit_accounts;
- não inserir stock_movements;
- não inserir stock_movement_lines;
- não criar ledger_sequence fictícia;
- stock_products.quantity_scale inicia em zero;
- flags de lote/validade iniciam desativadas, sem inventar rastreabilidade retroativa.

A primeira entrada de stock após migração deve ser uma operação SALDO_INICIAL explicitamente autorizada, com localização, quantidade, lote quando aplicável, autor, motivo e sequência real atribuída no commit.

### 15.5 Testes de aceitação adicionais

- Criar transferência com múltiplas linhas, gerar contas de trânsito e confirmar expedição sem FK circular.
- Verificar que cada conta de trânsito pertence a exatamente uma linha expedida e que produto/lote/escala coincidem.
- Receber parcialmente em AVAILABLE e QUARANTINE; confirmar saldo remanescente por transit_account_id.
- Impedir duas contas de trânsito para a mesma linha expedida.
- Rejeitar movimento IN_TRANSIT sem transit_account_id e movimento local com transit_account_id.
- Testar rollback integral se falhar atualização da projeção ou da idempotência após criação das pernas.
- Criar movimentos concorrentes e comprovar ledger_sequence único, crescente e sem duplicação.
- Abrir inventário no cutoff N, registar movimentos N+1 e posteriores, contar e reconciliar sem duplicar entradas/saídas.
- Restaurar backup e confirmar preservação das sequências e das contas de trânsito.

**Conclusão v0.6:** a dependência circular passa a ter uma solução estrutural proposta: conta de trânsito própria referenciada pelo ledger, sem FK direta da linha de movimento à linha de transferência. A sequência monotónica também fornece base técnica para snapshots de inventário. Ambas continuam sujeitas a validação em protótipo Room/SQLite e testes instrumentados antes de aprovação.


---

## 16. Revisão de consistência transversal e errata normativa (v0.7)

**Estado:** revisão técnica aplicada ao documento. Esta secção prevalece sobre qualquer SQL ou descrição anterior que a contradiga. Ainda não é autorização para implementar a migração nem aprovação final do modelo.

### 16.1 Resultado da revisão

A leitura integral das secções 13–15 identificou divergências que impediam tratar o contrato físico como coerente:

1. O dicionário de tabelas não incluía `stock_transit_accounts`.
2. O DDL do ledger ainda usava `transfer_line_id`, apesar de a secção 15 substituir essa identidade por `transit_account_id`.
3. A secção 15 exigia `ledger_sequence` e `source_entity_type/source_entity_id`, ausentes do DDL de `stock_movements`.
4. `dispatch_movement_id` era mencionado, mas não tinha definição física.
5. O DDL de inventário não continha o cutoff e o instante do snapshot exigidos pela própria política.
6. A proveniência de `final_count_atoms` não estava ligada a um evento de contagem identificável.
7. O índice único de reversão permanecia no SQL, embora a secção 14 já tivesse determinado que reversões parciais múltiplas são legítimas.
8. A aprovação de ajustes, a idempotência e o movimento ainda não tinham uma cadeia de FKs e estados suficientemente definida.
9. O exemplo de `ALTER TABLE ... ADD COLUMN ... REFERENCES` não era adequado como contrato de migração portátil para a FK do trânsito.
10. A projeção de saldo continuava sem DDL nem decisão de unicidade para lotes nulos.

Estas divergências são documentais e estruturais. Não significam que dados da aplicação tenham sido alterados.

### 16.2 Contrato corrigido do ledger

A tabela `stock_movements` deve incluir:

- `ledger_sequence INTEGER UNIQUE`, anulável apenas enquanto o movimento não estiver confirmado;
- `source_entity_type TEXT` e `source_entity_id TEXT`, ambos nulos ou ambos preenchidos;
- `operation_request_id TEXT NOT NULL`, com FK para `operation_requests(id)`;
- `reverses_movement_id` com índice normal, nunca índice único.

Regra de estado: DRAFT e CANCELLED têm `ledger_sequence IS NULL`; CONFIRMED tem sequência não nula. Esta regra deve ser expressa por CHECK na tabela e validada também no serviço. A atribuição da sequência, a confirmação, as linhas, a atualização da projeção e a conclusão da operação pertencem à mesma transação de escrita.

A secção 13.5 deve ser interpretada com estas alterações:

```sql
-- Campos adicionais no CREATE TABLE stock_movements:
ledger_sequence INTEGER UNIQUE,
source_entity_type TEXT,
source_entity_id TEXT,

FOREIGN KEY(operation_request_id) REFERENCES operation_requests(id)
  ON UPDATE RESTRICT ON DELETE RESTRICT,

CHECK (
  (status = 'CONFIRMED' AND ledger_sequence IS NOT NULL)
  OR
  (status IN ('DRAFT','CANCELLED') AND ledger_sequence IS NULL)
),
CHECK (
  (source_entity_type IS NULL AND source_entity_id IS NULL)
  OR
  (source_entity_type IS NOT NULL AND source_entity_id IS NOT NULL)
);

CREATE INDEX ix_stock_movements_reverses
  ON stock_movements(reverses_movement_id);
```

O fragmento acima é uma lista de alterações ao DDL original, não uma segunda criação da tabela. A FK para `operation_requests` exige que essa tabela seja criada antes de `stock_movements`. O movimento pode referenciar a operação; a operação não deve ter FK polimórfica de retorno ao movimento. O resultado é guardado em `result_entity_type/result_entity_id`, validados no serviço.

### 16.3 Contrato corrigido do trânsito

A tabela `stock_transit_accounts` passa a constar no dicionário da secção 13.3, entre transferências e movimentos. A sua criação ocorre depois de `stock_transfer_lines` e antes de `stock_movement_lines`.

A coluna `transit_account_id` deve fazer parte do CREATE TABLE inicial de `stock_movement_lines`, com FK declarada nesse momento. Não usar o ALTER TABLE ilustrativo da secção 15.2 como instrução de migração. O DDL de movimento deve remover integralmente `transfer_line_id`.

A constraint de dimensão do bucket fica:

```sql
CHECK (
  (bucket_type = 'IN_TRANSIT'
    AND transit_account_id IS NOT NULL
    AND location_id IS NULL)
  OR
  (bucket_type IN ('AVAILABLE','QUARANTINE')
    AND location_id IS NOT NULL
    AND transit_account_id IS NULL)
)
```

A tabela `stock_transfer_lines` deve declarar `dispatch_movement_id TEXT` como FK opcional para `stock_movements(id)`, com índice não único apenas se as consultas o justificarem. A referência é atualizada depois da criação do movimento, dentro da mesma transação. Não deve existir FK inversa de `stock_movements` para `stock_transfer_lines`.

A conta de trânsito deve preservar produto, lote e escala da linha expedida. A igualdade entre esses atributos e os da linha de transferência deve ser validada no serviço transacional; uma FK simples não consegue impor igualdade entre tabelas.

### 16.4 Projeções: separar buckets locais e trânsito

A proposta de uma única tabela com dimensões locais e de trânsito mistura duas chaves naturais diferentes. Para reduzir ambiguidades e evitar depender de um índice por expressão no primeiro contrato, a proposta v0.7 separa:

- `stock_local_balance_projection`: chave lógica produto + localização + bucket + lote opcional;
- `stock_transit_balance_projection`: chave lógica conta de trânsito.

Na projeção local, a unicidade de lote deve ser implementada por dois índices parciais: um para `lot_id IS NULL`, outro para `lot_id IS NOT NULL`. Assim não é necessário um token reservado nem um índice por expressão:

```sql
CREATE UNIQUE INDEX ux_local_balance_without_lot
  ON stock_local_balance_projection(product_id, location_id, bucket_type)
  WHERE lot_id IS NULL;

CREATE UNIQUE INDEX ux_local_balance_with_lot
  ON stock_local_balance_projection(product_id, location_id, bucket_type, lot_id)
  WHERE lot_id IS NOT NULL;

CREATE UNIQUE INDEX ux_transit_balance_account
  ON stock_transit_balance_projection(transit_account_id);
```

A tabela local deve ter FKs para produto, localização e lote; a tabela de trânsito deve ter FK para a conta de trânsito. Ambas guardam quantidade em átomos e escala. A projeção de trânsito não deve permitir mais de uma linha por conta.

Esta separação é uma decisão de desenho proposta, não uma alegação de que Room já a validou. A implementação deverá verificar se o schema exportado pelo Room representa os índices parciais. Se o Room não conseguir validar os índices criados manualmente sem divergência de schema, a equipa deve testar uma representação suportada pelo Room antes de aprovar o contrato. Não remover os índices para contornar uma falha de validação.

O nome antigo `stock_balance_projection` e os índices candidatos que usam `transfer_line_id` ficam supersedidos por estas duas projeções e por `transit_account_id`.

### 16.5 Inventário: cutoff, snapshot e proveniência

O cabeçalho `stock_inventories` deve incluir, obrigatoriamente:

- `cutoff_ledger_sequence INTEGER NOT NULL`;
- `snapshot_created_at_utc_millis INTEGER NOT NULL`.

A abertura do inventário captura o maior ledger confirmado e calcula o snapshot numa transação consistente. A sequência zero representa uma base sem movimentos confirmados. Não se pode capturar o cutoff numa consulta e calcular o saldo noutra transação independente.

Cada `stock_inventory_count_events` conserva `counted_at_utc_millis` e pode guardar `observed_ledger_sequence INTEGER`. A linha de inventário deve guardar `final_count_event_id TEXT` como FK para o evento escolhido na consolidação, ou uma relação equivalente que identifique inequivocamente todos os eventos que fundamentaram a contagem final. Se houver várias contagens usadas em conjunto, a relação deve ser uma tabela associativa; não concatenar IDs em texto.

A reconciliação deve calcular, por produto/lote/local, o saldo no instante físico de cada linha contada. A fórmula simplificada da secção 15.3 só é válida quando a contagem tem um instante/cutoff identificável e todos os movimentos posteriores relevantes podem ser atribuídos sem ambiguidade. Se não existir correspondência fiável entre instante e sequência, exigir janela controlada de contagem. Não gerar ajuste a partir de uma comparação entre snapshot inicial e contagem feita num instante desconhecido.

### 16.6 Aprovações e operação idempotente sem ciclo

A ordem de criação das tabelas deve ser:

1. `operation_requests`;
2. `stock_movements`;
3. `stock_adjustment_approvals`;
4. tabela de eventos de decisão de aprovação;
5. `stock_movement_lines`.

`stock_adjustment_approvals.operation_request_id` deve ter FK para `operation_requests(id)`. A aprovação é criada antes do movimento confirmado. O movimento usa a mesma operação e só pode ser confirmado se existir decisão APPROVED válida, emitida por utilizador diferente do solicitante e com autorização efetiva no instante da decisão.

Para preservar histórico, separar o pedido atual da sequência imutável de decisões. Introduzir `stock_adjustment_approval_events` com ID, approval_id, decision_code, decided_by_user_id, decided_at_utc_millis, note e referência à operação. Uma rejeição ou revogação posterior é novo evento; não sobrescreve a decisão anterior. O estado atual do pedido pode ser projeção do último evento, mas a fonte histórica são os eventos.

`stock_adjustment_approvals.movement_id` permanece opcional e é preenchido após a criação do movimento aprovado, na mesma transação. Não é necessário FK circular entre aprovação e movimento. A operação não pode ficar COMPLETED se o movimento, a projeção e a auditoria de sucesso não forem confirmados em conjunto.

Para `operation_requests`:
- COMPLETED significa que o efeito de domínio e o resultado foram confirmados;
- REJECTED significa que a tentativa foi recusada sem movimento confirmado;
- IN_PROGRESS não pode ficar abandonado sem política de recuperação;
- a recuperação deve verificar, dentro de transação, se já existe efeito confirmado para a chave/fase antes de repetir;
- uma mesma chave/fase com fingerprint diferente é conflito definitivo;
- falha técnica antes do commit não pode deixar movimento confirmado nem pedido COMPLETED.

O armazenamento de falhas técnicas e tentativas rejeitadas deve ser distinguido do registo idempotente da operação de domínio. Não reutilizar uma chave rejeitada para executar uma intenção diferente.

### 16.7 Integridade numérica e limites de SQLite

Não usar CHECK de soma como única proteção para acumulados potencialmente grandes, por exemplo `accepted_available_atoms + accepted_quarantine_atoms <= presented_atoms`. A soma pode exceder o intervalo inteiro de 64 bits. O serviço deve validar com aritmética de precisão arbitrária e limites explícitos antes de persistir. As colunas persistidas continuam limitadas ao intervalo Long.

Definir antes do código:
- limite máximo absoluto de quantidade em átomos por linha;
- limite máximo de dígitos para numerador/denominador em TEXT;
- formato decimal canónico, sem sinal positivo, zeros supérfluos ou notação científica;
- denominador estritamente positivo;
- redução da fração pelo máximo divisor comum;
- regra de overflow para soma, produto, conversão e agregação.

A validação em Kotlin não substitui constraints locais como quantidade positiva, escala não negativa e vocabulário fechado. Por outro lado, não transferir para CHECK SQLite cálculos que possam sofrer overflow.

### 16.8 Compatibilidade Room/SQLite e sequência de validação

O projeto declara `minSdk 26`, Room `2.8.3` e compile/target SDK 36 na branch de referência consultada. Isso identifica a configuração Gradle, mas não comprova o comportamento do SQLite/Room no dispositivo mínimo.

Antes de aprovar o DDL:
1. executar um protótipo isolado com as entidades e índices parciais propostos;
2. gerar o schema exportado pelo Room;
3. abrir a base com Room e verificar validação de identidade/schema;
4. executar os mesmos testes num dispositivo/emulador API 26 e num Android recente;
5. executar `PRAGMA foreign_key_check` e `PRAGMA integrity_check`;
6. testar inserção, atualização, rollback e concorrência;
7. confirmar que a migração real não depende de ALTER TABLE para adicionar FKs;
8. validar os índices reais com `EXPLAIN QUERY PLAN` nas consultas críticas.

Não afirmar compatibilidade apenas com base na versão nominal do Room ou na versão SQLite normalmente associada a uma API. A evidência aceite é o teste instrumentado no ambiente mínimo suportado.

### 16.9 Dicionário e índices supersedidos

Atualizar o dicionário da secção 13.3 para incluir:
- `stock_transit_accounts`;
- `stock_local_balance_projection`;
- `stock_transit_balance_projection`;
- `stock_adjustment_approval_events`.

Remover do dicionário o nome genérico `stock_balance_projection`, caso se adote a separação da secção 16.4. Atualizar o índice de linhas do ledger de `transfer_line_id` para `transit_account_id`. Os índices das duas projeções devem corresponder às chaves descritas na secção 16.4.

### 16.10 Pendências que continuam abertas

A revisão v0.7 corrige contradições do documento, mas não fecha decisões que exigem prova ou validação operacional:

1. Limites definitivos de quantidade, escala e conversão racional.
2. Política exata de contagem por linha quando há movimentos concorrentes.
3. Vocabulário final de estados e transições para transferências, ocorrências, inventários e aprovações.
4. Política de retenção, exportação e proteção contra adulteração da auditoria.
5. Regra de bootstrap e atribuição inicial do papel ADMIN sem conversão automática de `is_initial_admin`.
6. Representação dos índices parciais no schema validado pelo Room 2.8.3.
7. Testes instrumentados de migração v4→v5, backup/restore e concorrência em API 26 e Android recente.

**Conclusão v0.7:** a revisão identificou e registou as correções necessárias para que o contrato não mantenha simultaneamente dois modelos incompatíveis de trânsito, duas identidades de projeção ou ciclos de dependências. A secção 16 prevalece em caso de conflito com as secções 13–15. O documento continua em estado de proposta: nenhum código de produção, entidade Room, schema v5 ou migração foi criado nesta etapa.


---

## 17. Evidência do protótipo Room/SQLite — validação API 26 e API 35 (v0.8)

**Estado:** evidência experimental concluída com sucesso; não equivale à aprovação integral da especificação nem autoriza a migração da aplicação principal.

### 17.1 Execução reproduzível

- Workflow: `.github/workflows/room-v5-prototype.yml`
- Run: [49334108227](https://github.com/Estevao1993/DABOA-Kamba-Estoques/actions/runs/49334108227)
- Branch: `test/room-v5-sqlite-prototype`
- Commit testado: `b42848847073f0c37905dd6cf1bf41b69abd0e2d`
- Conclusão do workflow: `success`
- Os dois jobs — API 26 e API 35 — terminaram com `success`, incluindo compilação, execução instrumentada, impressão dos relatórios e publicação dos artefactos.

### 17.2 Resultados dos relatórios XML

Os dois artefactos foram descarregados e os ficheiros XML de instrumentação foram inspecionados diretamente.

| Ambiente | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| API 26 (Android 8.0.0) | 5 | 0 | 0 | 0 |
| API 35 (Android 15) | 5 | 0 | 0 | 0 |

Tempo reportado pelo conjunto de testes:
- API 26: 12,443 segundos.
- API 35: 54,827 segundos.

Artefactos:
- API 26: `room-v5-prototype-api-26`, ID `16779643132`, SHA-256 `8235d239c3143d401cd3026b20e267383c8d8271b1caee05d91f7946cf2ab229`.
- API 35: `room-v5-prototype-api-35`, ID `16784126308`, SHA-256 `873e6581678e6161fa20e19de8a3da1c38a78f2737d75c0a1d337753309b7597`.

Os artefactos incluem relatórios HTML/XML, logs de instrumentação e schema Room gerado. A retenção indicada pelo GitHub é de 14 dias após a publicação; conservar os artefactos fora do workflow se forem necessários como evidência de auditoria de longo prazo.

### 17.3 O que ficou demonstrado

Em ambos os ambientes, o protótipo isolado demonstrou:
1. Índice único parcial para linhas locais sem lote (`lot_id IS NULL`).
2. Índice único parcial para linhas locais com lote (`lot_id IS NOT NULL`).
3. Rejeição de duplicados em ambas as dimensões de lote.
4. Reabertura da base pelo Room depois da instalação dos índices.
5. Unicidade de uma projeção por conta de trânsito.
6. Rejeição de FK para conta de trânsito inexistente.
7. Sequência do ledger única, permitindo várias linhas de rascunho com sequência nula.
8. Rollback sem persistência do movimento quando a transação não é concluída.

### 17.4 Limites da evidência — não extrapolar

- O protótipo é uma base experimental isolada, não a base real da aplicação.
- O teste de rollback é uma prova de atomicidade SQLite numa transação controlada; não valida ainda o serviço de domínio completo, concorrência real entre operações nem idempotência ponta a ponta.
- Os índices parciais são instalados pelo callback `onCreate` do protótipo. O schema exportado pelo Room não os descreve como índices declarados nas entidades. A reabertura testada comprova que a base abre com esses índices presentes, mas não resolve por si só o ciclo de instalação em bases existentes, migrações ou futuras alterações de schema.
- Na migração real, os índices terão de ser criados explicitamente no caminho de migração v4→v5 e protegidos por testes de migração/reabertura. Não depender exclusivamente de `onCreate`, pois este callback não é executado numa base já existente.
- Não foram testados neste workflow a migração real v4→v5, dados de produção, backup/restore V1→V2, reconstrução integral de projeções, concorrência de saídas, nem todos os invariantes do ledger e das transferências.
- O resultado não fecha os limites máximos de quantidade, escala, conversões, estados, cutoff de inventário ou matriz de permissões.

### 17.5 Decisão técnica após o protótipo

**Decisão:** aceitar o resultado como prova de viabilidade dos índices parciais e das constraints específicas exercitadas em Android API 26 e API 35. Não declarar o modelo físico v5 integralmente validado.

Próximo trabalho autorizado:
1. Criar um segundo protótipo isolado para migração, usando o schema Room v4 real exportado e dados representativos das seis tabelas existentes.
2. Implementar apenas nesse protótipo a migração experimental v4→v5, incluindo criação explícita dos índices parciais no caminho de migração.
3. Testar base v4 vazia e preenchida, preservação de todos os dados e campos, FKs, `PRAGMA foreign_key_check`, `PRAGMA integrity_check`, rollback e reabertura em API 26 e API 35.
4. Confirmar que nenhuma quantidade ou movimento histórico é inventado e que `auth_security_state` permanece intacto.
5. Só depois iniciar o plano independente de Backup/Restore V1→V2 e, com evidência completa, propor a migração na aplicação principal.

**Conclusão v0.8:** o protótipo Room/SQLite passou nos dois ambientes Android testados, com 5 testes em cada um e zero falhas, erros ou testes ignorados. Esta evidência reduz o risco técnico dos índices parciais, mas a migração real e o contrato de backup continuam por validar. A aplicação principal e a branch principal não foram alteradas por esta experiência.
