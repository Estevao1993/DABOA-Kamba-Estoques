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
