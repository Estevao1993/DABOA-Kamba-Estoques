# 10. Pendências e decisões dependentes de aprovação

## 10.1 Decisões técnicas fechadas por delegação do Product Owner

As decisões abaixo fecham ambiguidades técnicas/documentais ao abrigo da delegação explícita do Product Owner para escolher a alternativa mais segura para a V1.0. Não aprovam o modelo físico global nem autorizam implementação.

### DEC-FIS-TRANSFER-01 — Cardinalidade de transferência

- Um agregado `transferencias_estoque` representa um único produto.
- Permite várias linhas, lotes e localizações internas, desde que pertençam ao mesmo produto e aos mesmos armazéns de origem/destino.
- Transferência multi-produto fica fora da V1.0 e exigirá entidade própria de linhas de transferência e revisão específica.

### DEC-FIS-TRANSFER-02 — Transferência entre estabelecimentos

- V1.0 bloqueia transferência entre estabelecimentos.
- Só permite transferência entre dois armazéns distintos do mesmo estabelecimento, com produto pertencente a esse estabelecimento.
- Cruzamento entre estabelecimentos exige modelo próprio de propriedade, catálogo, autorização, auditoria e consolidação.

### DEC-FIS-SCOPE-03 — Integridade de propriedade

- Categorias e produtos pertencem ao mesmo estabelecimento; lotes pertencem ao produto; sectores e localizações pertencem ao armazém; armazéns pertencem ao estabelecimento.
- Estoque inicial e inventário ficam limitados ao armazém da respectiva sessão.
- Cada movimento confirmado fica dentro de um único estabelecimento.
- Garantir por FKs compostas sempre que possível e triggers SQLite para regras entre tabelas.

### DEC-FIS-UNIQUE-04 — Unicidade NULL-safe em permissões

- `perfil_id IS NULL` representa permissão directa atribuída ao utilizador.
- A identidade `(usuario_id, perfil_id, permissao_id)` é comparada NULL-safe por triggers SQLite.
- A mesma permissão directa não pode ser duplicada; a mesma permissão em perfis diferentes continua permitida.

### DEC-FIS-REVERSAL-01 — Correspondência explícita e reversão integral

- V1.0 permite apenas reversão integral, nunca parcial.
- Cada cabeçalho original só pode ter uma reversão; cada cabeçalho de reversão só pode corresponder a um original.
- Cada linha original tem exactamente uma linha compensatória e vice-versa, persistidas em `reversao_linhas` com FKs compostas.
- A compensação preserva produto, lote, quantidade, apresentação/conversão e snapshots, invertendo origem/destino.
- O original permanece `confirmado` no livro; a relação aprovada assinala que foi integralmente compensado.
- Movimentos posteriores no mesmo balde produto/lote/localização geram dependências `saldo`; devem ser revertidos primeiro. Não existe cascata automática.
- Transferências são revertidas pelas duas pernas na mesma transacção e só passam a `revertida` quando ambos os mapas e cabeçalhos estão completos.
- A quantidade total da reversão é derivada das linhas; não se guarda quantidade agregada redundante em `revertes_movimento`.

### DEC-FIS-INVENTORY-02 — Corte temporal e aplicação de delta

- Cada movimento confirmado recebe `sequencia_livro` monotónica e imutável na base SQLite local.
- Sessão guarda watermark inicial/final; cada contagem guarda sequência própria, instante de registo e saldo esperado derivado até essa sequência.
- `diferenca_escala = quantidade_contada_escala - quantidade_esperada_escala`.
- Diferença positiva gera `ajuste_pos`; negativa gera `ajuste_neg`; quantidade do movimento é sempre absoluta.
- Ajuste aprovado aplica apenas delta ao saldo corrente. Movimentos posteriores à contagem não são apagados nem substituídos pelo snapshot antigo.
- Divergência e ajuste têm cardinalidade 1:0..1; o mesmo ajuste/movimento não pode ser aplicado duas vezes.
- Fecho exige contagens e divergências em estados finais. Sessão fechada não é reaberta para alterar histórico; nova contagem exige nova sessão.
- Sequência só ordena a base local; não representa ordem global entre dispositivos offline.

### DEC-FIS-LOT-03 — Lote obrigatório, validade e FEFO (baseline V1.0)

- `exige_lote=1` torna o lote obrigatório nas novas operações de stock, abertura e inventário; reversão histórica preserva o lote original.
- Activar a obrigatoriedade é bloqueado enquanto existir saldo positivo sem lote.
- Validade é inclusiva até ao fim de `data_validade`; bloqueio ocorre quando a data local de confirmação for posterior.
- FEFO ordena por validade ascendente, lotes sem validade no fim, desempate FIFO pela primeira sequência positiva e ID.
- Saída/transferência normal de lote vencido, bloqueado ou fechado é bloqueada. Não existe override genérico para lote vencido na V1.0. Perda, desperdício, ajustes autorizados e reversão continuam possíveis conforme as respectivas políticas.
- A data local é uma limitação offline, não uma fonte de tempo inviolável.
- A baseline funcional foi adoptada por delegação do Product Owner no fecho operacional E–M; a representação física continua sujeita à revisão do modelo global.

### DEC-FIS-OFFLINE-04 — Envelope idempotente e fila ordenada por instalação

- `envelope_sha256` cobre a identidade semântica completa do evento e o payload canónico, incluindo metadados originais imutáveis.
- Repetição idêntica devolve ack; reutilização de chave/sequência com envelope diferente gera `offline_eventos_conflitos` append-only.
- Conflito não sobrescreve evento/ack já processado; evento ainda não processado fica `suspeito`.
- Worker usa lease/token e não ultrapassa sequência anterior não processada; falha definitiva/suspeita bloqueia a fila da instalação.
- `sequencia_local` é por instalação e não define ordem global entre dispositivos; `sequencia_livro` é outra sequência, apenas local à base.
- Sincronização remota e deduplicação no servidor não estão implementadas; este contrato é especificação documental.

## 10.2 Registo histórico de pendências — estado superado em 2026-11-01

Os achados AUD-GLOBAL-AUTH-07, AUTH-SCOPE-08 e SOD-10 foram superados pelos fechos PO-03 a PO-05; AUD-GLOBAL-AUDIT-09 foi superado pelo contrato DEC-FIS-AUDIT-01. As pendências actuais estão exclusivamente na secção 10.8. Os restantes achados de backup/migração mantêm-se como requisitos técnicos ou gates de implementação, não como decisões de produto em aberto.

1. Fechar a semântica de permissões (negação, precedência entre atribuição directa/perfis e conflitos) e o âmbito por estabelecimento/armazém/sector.
2. Aprovar a revisão funcional de lotes, validade, FEFO e excepções/override.
3. Definir política de relógio offline e ordenação entre instalações; a outbox actual garante apenas ordem local por dispositivo.
4. Definir correcção, desactivação e eventual eliminação lógica de produtos sem perder histórico.
5. Definir segunda aprovação, autoaprovação, último administrador e recuperação de emergência.
6. Decidir se a V1.0 precisa de custos/valorização de stock; não existem campos nem snapshots de custo/preço no modelo actual.
7. Decidir excepções à precisão máxima de 3 casas decimais, se existirem.
8. Definir a representação de stock em trânsito e a política de cancelamento depois da expedição.
9. Resolver a localização obrigatória/stock não alocado e a regra para itens de abertura com quantidade zero.
10. Concluir o gate técnico de backup em `14-validacao-tecnica-criptografia-backup.md`: benchmark PBKDF2, codificação Unicode/política de palavra-passe, envelope binário/AAD/vectores, limites/streaming e testes Keystore em dispositivos API 26+.
11. Completar o manifesto físico de backup (versão, tamanho, corte, origem/destino, resultado e relação pré-restauro).
12. Fixar versão final do schema Room, schemas exportados, entidades/DAOs e cadeia de migrações após aprovação do modelo.
13. Definir reconciliação segura de histórico legado quando a ordem temporal não puder ser comprovada.
14. Aprovar critérios de homologação e executar testes instrumentados Room/SQLite e CI na implementação real.
15. Definir a matriz de transições/cancelamento para movimentos, transferências e operações críticas, sobretudo depois de expedição/confirmacão.



### AUD-GLOBAL-AUTH-07 — Precedência e âmbito das permissões não definidos

- **Achado:** `usuario_permissoes` aceita atribuições directas (`perfil_id IS NULL`) e por perfil, com `valor IN (0,1)`, mas não define a semântica de negação, a precedência entre atribuição directa e perfis múltiplos, nem o efeito de conflitos.
- **Risco:** utilizadores diferentes podem obter decisões distintas para a mesma operação; um `admin` pode receber poderes implícitos por interpretação do nome do perfil.
- **Contenção:** autorização fail-closed; exigir concessão positiva inequívoca e actor activo. Não inferir precedência de `valor=0` ou de perfis sem decisão formal.
- **Decisão reservada ao Product Owner:** definir se `0` significa negação explícita, como prevalecem concessões directas/perfis e como se resolvem conflitos.
- **Estado:** pendente de decisão funcional.

### AUD-GLOBAL-AUTH-SCOPE-08 — Permissões sem escopo de estabelecimento/armazém

- **Achado:** a associação de permissões não inclui estabelecimento, armazém ou sector; não existe regra que delimite onde o utilizador pode executar uma operação.
- **Risco:** uma permissão aparentemente válida pode ser interpretada como autorização global para todos os estabelecimentos e stocks.
- **Decisão reservada ao Product Owner:** definir se utilizadores têm acesso global ou limitado por estabelecimento/armazém/sector e aprovar a estrutura de atribuição do escopo.
- **Contenção:** não assumir acesso universal nem implementar filtragem por escopo inventada.
- **Estado:** lacuna estrutural e funcional aberta.

### AUD-GLOBAL-AUDIT-09 — Auditoria insuficiente e sem imutabilidade declarada

- **Achado:** `auditoria_eventos` tem actor anulável, tipo, entidade, descrição, payload livre e data, mas não define imutabilidade, resultado, motivo, correlação, contexto de aprovação ou snapshots before/after.
- **Risco:** logs podem ser alterados/apagados ou não provar quem tentou/aprovou uma operação, o que mudou e se a operação foi concluída.
- **Correcção técnica documental:** eventos append-only, triggers contra UPDATE/DELETE, actor obrigatório em acções autenticadas, origem técnica explícita para eventos de sistema e auditoria na mesma transacção da operação crítica.
- **Decisão técnica pendente de modelagem:** definir estrutura canónica dos campos de resultado, motivo, aprovação, correlação e before/after; não depender exclusivamente de texto livre.
- **Estado:** SUPERADO pelo contrato canónico DEC-FIS-AUDIT-01; a estrutura física foi detalhada no dicionário, ERD, constraints, matriz e plano de testes. Execução Room permanece pendente.

### AUD-GLOBAL-SOD-10 — Separação de funções e autoaprovação sem política

- **Achado:** `ajustes_estoque` guarda solicitante e aprovador, mas não impede solicitante=aprovador; a reversão e a alteração de permissões também não têm política fechada de segunda aprovação.
- **Risco:** o mesmo actor pode criar e autorizar uma alteração crítica sem controlo independente.
- **Contenção:** não activar autoaprovação por defeito; quando houver aprovação separada, exigir actor aprovador distinto do solicitante.
- **Decisão reservada ao Product Owner:** definir operações que exigem segunda aprovação, limites, excepções de emergência e protecção do último administrador.
- **Estado:** pendente de decisão funcional.

## 10.3 Recomendações e achados históricos — prevalência da baseline consolidada

As recomendações desta secção foram incorporadas, limitadas ou bloqueadas pelos fechos A–D, PO-03 a PO-05 e E–M. Não devem ser interpretadas como decisões ainda pendentes; consultar a secção 10.8 para o estado vigente.

### Permissões e aprovações

- Separar permissões de leitura, escrita, ajuste, reversão, exportação e restauração.
- Exigir autorização explícita para operações críticas.
- Não conceder poderes críticos ao perfil admin por omissão.
- Definir separação de funções e segunda aprovação para acções críticas; não assumir autoaprovação sem decisão do Product Owner.

### Lotes e validade

- Implementar e testar a baseline DEC-FIS-LOT-03 já adoptada; não reabrir decisão funcional sem evidência nova ou risco concreto.
- Não permitir override genérico para lote vencido; escolha manual fora de FEFO só entre lotes elegíveis, com permissão, motivo e auditoria.
- Não permitir que a cache `quantidade_ativa_escala` substitua o livro de movimentos.

### Offline

- Preservar `source_clock` e `created_at` para auditoria, sem os usar como ordem global.
- Sinalizar anomalias do relógio local; sincronização multi-dispositivo futura exige ordenação/aceitação no servidor.
- Não declarar servidor de sincronização implementado nesta fase.

### Backup e restauro

- Validar SHA-256, `PRAGMA integrity_check`, `PRAGMA foreign_key_check`, formato e compatibilidade antes de disponibilizar/restaurar cópia.
- Criar e validar cópia pré-restauração da base actual antes de qualquer substituição.
- Restaurar em staging; só substituir base activa depois de validação completa e com estratégia recuperável para WAL/SHM.
- Exigir confirmação reforçada, permissão específica e registo auditável para restauração.
- Definir política de destino externo: cópia no mesmo telefone não protege contra perda, roubo ou avaria do dispositivo.
- Definir retenção, rotação, quantidade mínima de cópias e comportamento quando o armazenamento está cheio.
- Política DEC-FIS-BACKUP-01 aprovada e investigação inicial documentada em `14-validacao-tecnica-criptografia-backup.md`: JCA PBKDF2-HMAC-SHA256 (API 26+ documentada), AES-GCM e Android Keystore; baseline de 600 000 iterações ainda não congelada. Permanecem benchmark físico, codificação Unicode, política de palavra-passe, bytes canónicos/AAD/vectores, limites/streaming e testes de compatibilidade.
- Definir tratamento de eventos offline e operações locais criadas depois do backup que será restaurado, para evitar perda silenciosa ou replay duplicado.
- Definir compatibilidade entre versões da aplicação/schema, restauração após downgrade e migrações futuras.
- Definir recuperação se o processo terminar entre troca de ficheiros, abertura da base e confirmação final.
- Definir política para cópias automáticas sem actor humano e acesso/exportação por utilizadores autorizados.

### AUD-GLOBAL-BACKUP-11 — Manifesto de backup incompleto

- **Achado:** `backup_metadados` guarda caminho, SHA-256, tipo, estado, actor e datas, mas não identifica versão de schema/formato, tamanho, corte consistente, instalação/base, resultado detalhado nem relação com cópia pré-restauração.
- **Risco:** cópia pode ser íntegra em bytes mas incompatível, incompleta ou impossível de recuperar; caminho local não prova durabilidade.
- **Correcção documental:** definir hash sobre ficheiro final fechado e exigir metadados/versionamento e validações SQLite antes da promoção/restauração.
- **Estado:** SUPERADO no plano documental pelo dicionário 3.30, constraints 5.22 e decisão DEC-FIS-BACKUP-02; a implementação e os testes reais de validação/restauro permanecem pendentes.

### AUD-GLOBAL-BACKUP-12 — Segurança de snapshot SQLite e WAL

- **Achado:** o fluxo anterior não explicava como obter snapshot consistente quando WAL contém transacções confirmadas ainda não incorporadas no ficheiro principal.
- **Risco:** cópia feita por simples cópia do ficheiro principal pode perder transacções confirmadas.
- **Correcção documental:** exigir API/procedimento SQLite compatível com WAL e testar transacções activas/confirmadas no corte.
- **Estado:** requisito técnico documentado; validação Room/Android pendente.

### AUD-GLOBAL-RESTORE-13 — Substituição e recuperação não suficientemente especificadas

- **Achado:** havia apenas regra genérica de validar hash e criar cópia da base activa, sem staging, verificações de integridade/FKs, gestão de WAL/SHM ou recuperação após falha na troca.
- **Risco:** corrupção, perda da base actual ou mistura de ficheiros de gerações diferentes.
- **Correcção documental:** staging, validação integral, cópia pré-restauração e substituição controlada/recuperável.
- **Estado:** fluxo reforçado documentalmente; implementação e testes reais pendentes.

### AUD-GLOBAL-BACKUP-14 — Retenção, destino externo e encriptação por decidir

- **Achado:** não existe política fechada para destino fora do dispositivo, retenção/rotação, armazenamento cheio, encriptação, chaves ou autenticidade do manifesto.
- **Risco:** cópias locais podem desaparecer com o dispositivo; SHA-256 não impede adulteração conjunta do ficheiro e hash; chaves mal geridas podem tornar cópias irrecuperáveis.
- **Registo histórico superado:** a decisão do Product Owner foi posteriormente fechada em PO-09/PO-10 e DEC-FIS-BACKUP-01. V1.0 usa exportação manual SAF com palavra-passe própria, cópia local Keystore e retenção que nunca elimina automaticamente a última cópia válida; não assumir cloud ou serviço pago.
- **Estado actual:** política funcional/criptográfica aprovada; parâmetros e interoperabilidade continuam sujeitos ao gate técnico de `14-validacao-tecnica-criptografia-backup.md`.



## 10.4 Conclusão da fase documental — registo histórico

As decisões técnicas acima estão registadas por delegação explícita do Product Owner. A proposta física continua **NÃO APROVADA**, sujeita a revisão independente, validação de coerência integral e aprovação formal do Product Owner.

Foram executados protótipos SQL isolados em SQLite 3.46.1: reversões (21/21 verificações), inventário temporal/aplicação de delta (17/17), correspondência da linha de ajuste (9/9), lote obrigatório/validade/FEFO (9/9) e envelope idempotente/lease/conflitos offline (18/18). São protótipos mínimos; não constituem schema completo, implementação, migração real, teste instrumentado Room/Android, CI ou homologação.

Nenhum código Kotlin, Entity/DAO Room, migração, APK, workflow, PR ou merge foi criado/alterado por esta fase documental.


### AUD-GLOBAL-INV-STATE-01 — Reconciliação do ciclo de vida da sessão

- **Achado:** a política operacional apresentava `submetida`, `em_revisao` e `reaberta` como estados da sessão, enquanto o dicionário/constraints persistiam `aberta`, `em_contagem`, `fechada`, `reaberta`, `cancelada`; a regra de integridade e o plano de testes já proibiam reabrir uma sessão fechada na V1.0.
- **Correcção documental aplicada:** `aberta` corresponde a rascunho; `em_contagem` corresponde à recolha; `submetida` e `em_revisao` são estados operacionais derivados das contagens/divergências; `fechada` e `cancelada` são terminais; `reaberta` fica reservado/legado e não pode ser produzido por novos fluxos V1.0.
- **Regra conservadora:** uma sessão fechada não é reaberta nem editada. Nova verificação cria nova sessão, preservando o histórico anterior.
- **Documentos reconciliados:** política de ciclo de vida, dicionário de dados, regras de integridade/constraints e plano de testes.
- **Validação:** leitura de confirmação dos quatro documentos e verificação de correspondência textual obrigatórias antes de fechar esta auditoria.
- **Limite:** esta correcção documental não representa execução de trigger SQLite, teste Room/Android, migração nem homologação.
- **Estado:** inconsistência documental corrigida; validação executável continua pendente na futura implementação.

### AUD-GLOBAL-STOCK-OPEN-02 — Abertura de stock sem vínculo referencial ao livro

- **Achado:** o fluxo 6.3 manda criar `estoque_inicial_sessao`, `estoque_inicial_item` e um movimento `saldo_inicial`, mas o dicionário não contém FK entre a sessão e o cabeçalho, nem entre cada item e a respectiva linha do movimento.
- **Risco:** sem vínculo persistido, não é possível provar no SQLite que cada item positivo foi lançado uma única vez, que nenhuma linha extra foi criada ou que produto/lote/localização/quantidade coincidem. A idempotência por `external_id` do movimento, isoladamente, não prova a correspondência com a sessão.
- **Recomendação técnica:** estabelecer vínculo único sessão→cabeçalho `saldo_inicial` e item positivo→linha, com FKs/UNIQUE e triggers que validem pertença, correspondência NULL-safe e igualdade exacta da quantidade. Confirmar sessão, movimento, linhas, vínculos e auditoria atomicamente.
- **Lacuna adicional:** `estoque_inicial_item.localizacao_id` aceita NULL, enquanto a matriz de movimentos exige destino não-NULL para `saldo_inicial`. Um item positivo sem localização não pode ser representado no livro actual.
- **Decisão reservada ao Product Owner:** definir se stock inicial positivo exige localização obrigatória ou se haverá uma localização operacional explícita para stock ainda não alocado. Até lá, não inventar localização nem confirmar esses itens.
- **Quantidade zero:** `estoque_inicial_item` aceita zero, mas `movimento_linhas` rejeita zero. A política deve manter item zero sem linha de livro, ou proibir a sua criação; explicitar antes da implementação.
- **Documentos actualizados:** fluxo de transacções, regras de integridade, plano de testes e este registo de pendências.
- **Estado:** risco identificado e requisito de integridade documentado; desenho final das FKs e decisão de localização continuam pendentes da aprovação do modelo físico.

### AUD-GLOBAL-STOCK-BUCKET-03 — Fórmula de saldo insuficientemente granular

- **Achado:** a fórmula anterior misturava categorias como entradas/recebimentos/stock inicial sem definir o sinal por localização, lote e linha. Isso podia permitir dupla contagem de dados de abertura ou transferências se tabelas de contexto fossem somadas ao livro.
- **Correcção:** saldo por balde `(produto, lote NULL-safe, localização)` = soma das quantidades das linhas cujo destino é o balde menos soma das quantidades das linhas cuja origem é o balde. Agregações por armazém/produto são derivadas; o livro confirmado é a única fonte de verdade.
- **Validação documental:** fluxo, constraints e plano de testes agora distinguem movimento de stock, item de abertura, contagem e cache.
- **Limite:** ainda não foi executado teste de integração sobre schema completo/Room; a regra requer testes instrumentados e reconciliação na implementação.
- **Estado:** fórmula conceptual reconciliada; cobertura executável futura pendente.

### AUD-GLOBAL-STOCK-NEG-04 — Política de saldo negativo incompleta

- **Achado:** o fluxo e o plano de testes admitem saldo negativo em “regra diferenciada”, mas não definem tipos de operação, limites, permissões, motivo, aprovação, auditoria específica nem reconciliação posterior.
- **Risco:** regras distintas podem permitir que saída, perda, desperdício ou ajuste negativo consumam stock inexistente; a existência de alerta não é controlo de autorização.
- **Contenção documental conservadora:** até decisão do Product Owner, nenhum débito que produza saldo negativo pode ser confirmado, incluindo saída, perda, desperdício e ajuste negativo.
- **Decisão reservada ao Product Owner:** confirmar se a V1.0 será estritamente não-negativa ou se haverá excepções delimitadas, com permissões, limites e aprovações. Não presumir a política final.
- **Estado:** inconsistência documentada e contenção provisória definida; política funcional aguarda decisão.

### AUD-GLOBAL-STOCK-CONC-05 — Validação de saldo vulnerável a concorrência

- **Achado:** o plano cobre colisão de `sequencia_livro`, mas isso não prova que duas saídas concorrentes não consumam o mesmo saldo lido antes da confirmação.
- **Risco:** duas operações podem observar saldo suficiente e, se a validação não estiver protegida pela mesma transacção de escrita, ambas serem aceites e gerar saldo negativo indevido.
- **Requisito técnico:** obter transacção de escrita antes da leitura, recalcular saldo canónico dentro da transacção e confirmar linhas, sequência, cache e auditoria atomicamente. A segunda operação concorrente deve reavaliar o saldo após a primeira.
- **Validação futura:** testes concorrentes Room/SQLite com duas saídas sobre o mesmo balde, incluindo rollback em cada ponto crítico.
- **Estado:** requisito técnico documentado; sem execução Room/Android nesta fase.

### AUD-GLOBAL-TRANSFER-TRANSIT-06 — Stock expedido sem representação explícita de trânsito

- **Achado:** a transferência tem estados `expedida`/`em_transito` e movimentos separados de saída e entrada, mas a regra afirma que trânsito não é saldo paralelo e não declara localização/balde de trânsito nem outra representação contabilística da custódia.
- **Risco:** entre expedição e recepção, a quantidade deixa o balde de origem e ainda não entrou no destino; relatórios de stock/custódia podem aparentar perda ou não reconciliar o stock do estabelecimento.
- **Decisão reservada ao Product Owner:** escolher entre localização/balde de trânsito dentro do estabelecimento ou representação explícita de custódia em trânsito ligada às linhas expedidas. A solução deve reconciliar quantidades por produto/lote e não duplicar stock disponível.
- **Estado:** lacuna de modelagem e decisão funcional aberta; não foi inventado saldo paralelo nem localização.



### AUD-GLOBAL-MIGRATION-15 — Cadeia de migrações ainda é apenas genérica

- **Achado:** a estratégia Room proibia fallback destrutivo e exigia migrações explícitas, mas usava `version = X` e `Migration(1,2)` como exemplos sem cadeia real, schemas exportados ou testes por versão suportada.
- **Risco:** upgrades podem saltar versões, perder snapshots, omitir triggers/FKs compostas ou falhar em dados históricos.
- **Correcção documental:** exigir cadeia contínua, schemas exportados versionados, diagnóstico prévio, preservação de contagens/IDs/snapshots, reinstalação de triggers, validação SQLite e rollback integral; ampliar testes com MigrationTestHelper e restauro seguido de migração.
- **Estado:** requisitos documentados; versão física final e execução instrumentada pendentes da aprovação e implementação.

### AUD-GLOBAL-LIFECYCLE-16 — Transições e cancelamentos não estão fechados

- **Achado:** movimentos e transferências enumeram estados como `cancelado`, `pendente_revisao`, `expedida`, `em_transito`, `recebida` e `rejeitada`, mas não existe matriz completa e única de transições permitidas, actor, efeitos no livro e condições de cancelamento.
- **Risco:** cancelamento depois da expedição ou revisão após confirmação pode contradizer a imutabilidade do livro e a conservação de quantidades.
- **Correcção documental:** manter cancelamento pré-expedição sem impacto no livro; não inferir cancelamento pós-expedição nem mutação de movimento confirmado. Exigir decisão funcional e evento compensatório explícito quando aplicável.
- **Decisão reservada ao Product Owner:** aprovar matriz de transições e tratamento da transferência após expedição.
- **Estado:** lacuna identificada; não declarar fluxo completo nem implementável até aprovação.

### AUD-GLOBAL-COST-17 — Custos e valorização não fazem parte do modelo actual

- **Achado:** o dicionário contém snapshots de quantidade e conversão, mas não contém custo unitário, preço, moeda, método de valorização, custo médio/FIFO financeiro nem snapshots de custo por movimento.
- **Risco:** relatórios financeiros ou margens não podem ser calculados com fiabilidade a partir do modelo actual; preço actual do produto não deve ser usado para reconstruir custos históricos.
- **Decisão reservada ao Product Owner:** confirmar se custos/valorização pertencem ao escopo V1.0 ou ficam fora da primeira versão.
- **Contenção:** não inventar campos nem assumir método de valorização; se o requisito entrar no escopo, modelar custo histórico imutável e moeda antes da aprovação física.
- **Estado:** escopo funcional pendente; não bloqueia a integridade quantitativa do livro, mas bloqueia qualquer promessa de relatórios de custo/margem.

### AUD-GLOBAL-DOC-CONSISTENCY-18 — Lista de pendências e testes divergiam das decisões conservadoras

- **Achado:** a lista inicial mantinha backup/restauro como se não houvesse requisitos documentados; o plano de testes ainda permitia saldo negativo por política diferenciada, apesar da contenção fail-closed já definida; os testes de trânsito pressupunham custódia visível sem representação aprovada.
- **Correcção:** actualizar a lista de pendências, alinhar o teste de saldo negativo com a rejeição conservadora e marcar testes de trânsito como bloqueados até decisão do Product Owner.
- **Estado:** incoerências documentais corrigidas e sujeitas à verificação final de leitura/SHAs.


## 10.5 Encerramento da fase de auditorias documentais

A ronda de auditorias documentais desta fase fica **CONCLUÍDA**, com os achados técnicos tratados nos documentos aplicáveis e as decisões reservadas ao Product Owner explicitamente mantidas como pendências. O encerramento desta ronda não equivale a aprovação do esquema físico global, homologação ou autorização de implementação.

Escopo revisto nesta ronda:
- abertura de stock, inventário temporal, cálculo e reconciliação de saldos;
- integridade de produto, categoria, lote, estabelecimento, armazém, sector e localização;
- transferências, trânsito, concorrência, atomicidade, idempotência e reversões;
- permissões, âmbito de acesso, auditoria e separação de funções;
- estados, cancelamentos e imutabilidade do histórico;
- quantidades, unidades, conversões e snapshots históricos;
- backup, restauração, integridade de ficheiros e recuperação;
- Room/SQLite, migrações, compatibilidade e preservação de dados;
- rastreabilidade entre dicionário, ERD, constraints, fluxos e plano de testes.

Verificação documental final: os dez documentos do pacote foram relidos directamente do branch e os SHAs foram confirmados; as verificações de coerência desta ronda passaram. O estado CI consultado para o commit de encerramento não apresentou status checks (statuses: []), portanto não existe evidência de CI nesta consulta.

Limites mantidos:
- não foram executados testes instrumentados Room/Android nem migrações reais;
- não foi criado código Kotlin, APK, workflow ou schema Room executável;
- não foi feita integração, PR, merge ou release;
- decisões funcionais/segurança enumeradas em 10.2 continuam a exigir Product Owner;
- a proposta física global permanece **NÃO APROVADA**.

Próxima etapa autorizada após este encerramento: preparar uma revisão consolidada do modelo físico e uma lista curta de decisões do Product Owner, antes de qualquer aprovação formal ou implementação.


## 10.6 Matriz consolidada para decisão do Product Owner

Esta matriz foi criada como pacote de recomendações. O estado vigente está consolidado na secção 10.8: PO-01 e PO-02 foram decididas pelo Product Owner; PO-03 a PO-13 foram fechadas pelo Coordenador Técnico Principal ao abrigo da delegação expressa. A tabela permanece como registo da proposta e dos impactos, não como lista de decisões ainda abertas.

| ID | Tema a decidir | Recomendação conservadora para V1.0 | Impacto se a recomendação não for aceite |
|---|---|---|---|
| PO-01 | Âmbito offline e múltiplos dispositivos | **DECISÃO DO PRODUCT OWNER:** V1.0 funciona 100% offline, com uma única instalação/base operacional num dispositivo de cada vez e sem sincronização multi-dispositivo. A arquitectura deve preservar uma evolução futura para sincronização entre dispositivos, sem a implementar nem prometer na V1.0. | A sincronização futura exigirá desenho próprio de servidor/serviço, identidade global, protocolo idempotente, ordenação, resolução de conflitos, reconciliação, segurança e recuperação; não pode ser obtida apenas por partilha/cópia da base SQLite. |
| PO-02 | Stock em trânsito | **DECISÃO DO PRODUCT OWNER:** representar o stock expedido e ainda não recebido num balde de custódia em trânsito, controlado pelo sistema, no mesmo estabelecimento e no mesmo livro: expedição debita a origem e credita o trânsito; recepção debita o trânsito e credita o destino. Não criar um saldo paralelo fora do livro. | A representação física exacta do balde, os estados e o tratamento de divergências/rejeições têm de permanecer coerentes com o livro e ser detalhados no schema e nos fluxos; não se pode creditar o destino antes da recepção confirmada. |
| PO-03 | Abertura e localização | Exigir localização válida para todo item de abertura com quantidade positiva; não criar stock positivo não alocado. Itens com quantidade zero não geram movimento e devem ser omitidos/rejeitados na sessão. | Exige uma localização operacional explícita de não alocado e regras de contagem/transferência próprias. |
| PO-04 | Permissões e âmbito | Permissões atribuídas por estabelecimento e, quando necessário, armazém/sector; autorização fail-closed; negação explícita prevalece; concessões directas não ultrapassam uma negação; perfil admin não concede poderes críticos implicitamente. | Exige semântica alternativa formal e migração/estrutura de escopo antes da implementação. |
| PO-05 | Segunda aprovação | Exigir actor diferente do solicitante para ajustes críticos, reversões, alterações de permissões e restauração; sem autoaprovação nem bypass de emergência na V1.0. | Exige definição de excepções, limites, recuperação de último administrador e auditoria reforçada. |
| PO-06 | Lotes, validade e FEFO | Adoptar a baseline E–M: lote obrigatório onde exige_lote=1; validade inclusiva; FEFO como sugestão; sem override genérico para lote vencido na V1.0. | A obrigatoriedade e o algoritmo FEFO estão fechados na baseline E–M; a implementação e os testes reais permanecem pendentes. |
| PO-07 | Custos e valorização | Excluir custo, margem e valorização financeira do escopo V1.0; manter apenas quantidades e movimentos físicos. | Se incluídos, exige custo histórico imutável, moeda, método de valorização e snapshots por movimento antes de fechar o modelo. |
| PO-08 | Precisão quantitativa | Manter máximo de 3 casas decimais e rejeitar valores que excedam a escala; sem excepções na V1.0. | Excepções exigem política por unidade/categoria e revisão de armazenamento, conversões, arredondamento e relatórios. |
| PO-09 | Backup e recuperação | Backup manual exportável por destino escolhido pelo utilizador (SAF), mais cópia local de segurança; não prometer cloud nem sincronização. Definir encriptação e recuperação de chave antes de fixar o formato final. | Escolher backup automático, cloud ou restauro entre dispositivos altera segurança, custos, chaves e operação offline. |
| PO-10 | Retenção de backups | Manter cópias anteriores até validação de uma nova cópia; não apagar a última cópia válida automaticamente. Retenção/rotação final deve ser definida antes da implementação. | Política de armazenamento e limpeza permanece indeterminada. |
| PO-11 | Produtos e histórico | Não apagar fisicamente produtos com movimentos; permitir desactivação. Alterações de nome/categoria afectam o estado actual, mas não reescrevem snapshots históricos. | Qualquer edição retroactiva exige regras de correcção, auditoria e impacto em relatórios. |
| PO-12 | Cancelamentos e transições | Cancelar apenas antes da expedição/lançamento no livro. Depois de confirmado/expedido, não apagar nem cancelar o efeito: usar recepção, rejeição formal ou reversão compensatória conforme a etapa. | Exige matriz completa de estados, actores, efeitos contabilísticos e condições de compensação. |
| PO-13 | Histórico legado e migrações | Se existirem órfãos, duplicados ou ordem temporal ambígua, bloquear migração e encaminhar para revisão; nunca corrigir ou descartar silenciosamente. | Exige ferramenta explícita de reconciliação e aprovação de cada classe de reparação. |

## 10.7 Decisões do Product Owner registadas

### PO-01 — Operação offline e evolução para sincronização futura

- **Decisão recebida:** “Um dispositivo único, sendo 100% offiline e futuramente sincronização entre dispositivos”.
- **Interpretação operacional aprovada para V1.0:** uma instalação/base local activa num único dispositivo de cada vez; todas as operações essenciais de stock funcionam sem ligação à Internet; não existe sincronização automática ou partilha de stock entre dispositivos na V1.0.
- **Direcção futura aprovada:** o produto poderá evoluir para sincronização entre dispositivos numa fase posterior, sujeita a arquitectura, requisitos, segurança e aprovação próprios.
- **Limite importante:** “futuramente” não autoriza construir agora servidor, API, cloud, sincronização, replicação ou resolução de conflitos. Também não transforma backup/exportação em sincronização.
- **Salvaguarda arquitectural:** manter identificadores estáveis, eventos idempotentes e metadados de origem local quando justificados, mas não assumir que sequências locais ou relógios de dispositivos diferentes definem uma ordem global. A futura sincronização terá de definir autoridade do servidor, identidade da instalação/dispositivo, protocolo, conflitos de stock, reconciliação, revogação/acesso e recuperação.
- **Estado:** PO-01 fechada e registada; PO-02 a PO-13 têm estado consolidado na secção 10.8. A proposta física global permanece **NÃO APROVADA**.

### PO-02 — Representação do stock em trânsito

- **Decisão recebida:** “Certo”, em resposta à proposta de representar o trânsito como balde de custódia controlado pelo sistema.
- **Regra operacional aprovada para V1.0:** a expedição retira a quantidade da localização de origem e credita-a no balde de custódia em trânsito; a recepção confirmada retira a quantidade do trânsito e credita a localização de destino.
- **Âmbito:** trânsito pertence ao mesmo estabelecimento e ao mesmo livro de movimentos. O saldo em trânsito deve ser reconciliável por produto, lote e quantidade; não pode existir como tabela/saldo paralelo independente do livro.
- **Integridade:** antes da recepção confirmada, a quantidade não pertence ao stock disponível do destino. Expedição e recepção são etapas distintas, auditáveis e idempotentes; cada etapa deve aplicar os seus efeitos atomicamente.
- **Representação física fechada pelo Coordenador Técnico:** armazém lógico de sistema por estabelecimento e localização exclusiva por transferência, conforme DEC-FIS-TRANSIT-03 em docs/decisoes-operacionais-fecho-e-m.md. Constraints e testes estão acrescentados ao dicionário, ERD, integridade, fluxos e plano de testes. Permanecem para implementação e validação os estados completos de divergência, rejeição e devolução.
- **Estado:** PO-02 fechada no plano funcional; detalhes físicos e transaccionais serão consolidados na revisão do modelo. PO-03 a PO-13 têm estado consolidado na secção 10.8. A proposta física global permanece **NÃO APROVADA**.

### Ordem de execução técnica após fecho das decisões

1. **Fundação operacional:** PO-01 (dispositivos/offline), PO-02 (trânsito) e PO-03 (abertura/localização).
2. **Controlo e rastreabilidade:** PO-04 (permissões), PO-05 (aprovações), PO-11 (produtos) e PO-12 (transições).
3. **Regras de stock:** PO-06 (lotes/FEFO) e PO-08 (precisão).
4. **Escopo e protecção:** PO-07 (custos) e PO-09/PO-10 (backup).
5. **Preparação técnica:** PO-13 (legado/migrações), seguida da consolidação final do schema.

**Gate de aprovação:** as decisões PO-01 a PO-13 estão fechadas como baseline documental e a versão candidata foi produzida no documento 12. O passo actual é concluir a revisão integrada dos documentos 01–12, corrigir inconsistências e só então submeter o candidato à aprovação formal. Até lá, o modelo permanece **NÃO APROVADO** e a implementação física global não deve começar.


## 10.8 Estado consolidado das decisões PO-01 a PO-13 — 2026-11-01

As listas de pendências e estados de auditoria anteriores neste documento são registos históricos. Para o estado vigente, prevalecem os fechos documentais abaixo, adoptados pelo Coordenador Técnico Principal ao abrigo da delegação expressa do Product Owner:

| Decisão | Estado vigente | Registo de prevalência |
|---|---|---|
| PO-01 — offline/dispositivo | FECHADA | Secção PO-01 deste conjunto documental e modelo global: uma instalação/base operacional num dispositivo de cada vez; sem sincronização multi-dispositivo na V1.0. |
| PO-02 — stock em trânsito | FECHADA funcional e fisicamente como baseline | PO-02 + DEC-FIS-TRANSIT-03: armazém lógico de sistema e localização exclusiva por transferência; expedição e recepção usam o mesmo livro. Estados finais de divergência/rejeição/devolução continuam a exigir implementação e testes. |
| PO-03 — abertura/localização | FECHADA | docs/decisoes-operacionais-fecho-po03-po05.md: cada quantidade positiva exige localização válida; zero é rejeitado como linha contabilística. |
| PO-04 — permissões/escopo | FECHADA | Mesmo documento: escopo por estabelecimento e, quando aplicável, armazém/sector; negação explícita prevalece; fail-closed. |
| PO-05 — segunda aprovação | FECHADA como política de risco | Mesmo documento e fecho A–D: autoaprovação desactivada; segunda aprovação nos casos críticos enumerados; limites numéricos não inventados e automações dependentes bloqueadas. |
| PO-06 — lotes/validade/FEFO | FECHADA | docs/decisoes-operacionais-fecho-e-m.md: lote conforme configuração, validade inclusiva, FEFO sugestivo e sem override genérico de vencido na V1.0. |
| PO-07 — custos/valorização | FECHADA | Excluídos da V1.0; sem custos, margens ou valorização financeira. |
| PO-08 — precisão | FECHADA | Máximo de três casas decimais, INTEGER escalado por 1000 e rejeição sem arredondamento silencioso. |
| PO-09 — backup/restauro | FECHADA quanto à política funcional e criptográfica | Exportação SAF com palavra-passe independente do PIN, AES-256-GCM e DEK por backup protegida por PBKDF2-HMAC-SHA256; cópia local via Android Keystore; perda da palavra-passe torna backup exportado irrecuperável. Parâmetros e envelope exigem validação técnica antes da implementação. |
| PO-10 — retenção | FECHADA como regra mínima | Nunca apagar automaticamente a última cópia válida; retenção/rotação detalhada permanece limitada ao que está definido no fecho E–M. |
| PO-11 — produtos/histórico | FECHADA | Produtos com histórico não são apagados fisicamente; desactivação preserva histórico e snapshots. |
| PO-12 — cancelamentos/transições | FECHADA | Cancelar antes dos efeitos confirmados; depois, usar recepção/rejeição/reversão compensatória conforme etapa, sempre auditável. |
| PO-13 — legado/migrações | FECHADA | Órfãos, duplicados ou ordem temporal ambígua bloqueiam migração; nunca corrigir ou descartar silenciosamente. |

**Pendências técnicas reais remanescentes (não reabrir PO-01 a PO-13):** (1) implementar e testar a máquina de estados de divergência, recontagem, devolução e rejeição detalhada em DEC-FIS-TRANSIT-04 e nos documentos 03–09, mantendo o balde físico já decidido; (2) validar parâmetros KDF, política de palavra-passe, envelope/AAD e biblioteca/API criptográfica por benchmark e revisão antes de implementar backup/restauro; (3) definir valores/limites operacionais para automações de segunda aprovação e alertas, mantendo-as desactivadas até configuração; (4) rever o candidato documental 12 contra os documentos 01–11 e fechar as lacunas remanescentes antes de o submeter à aprovação formal; o candidato já foi produzido, mas ainda não está aprovado nem é SQL/Room executável; (5) mapear cada requisito para teste executável e executar testes instrumentados na implementação; (6) reconciliar as branches de código antes de qualquer integração.

A proposta física global continua **NÃO APROVADA** até revisão integrada e aprovação formal própria. Os fechos acima não declaram implementação, testes, build ou homologação.


### Gate técnico de backup — estado actualizado em 2026-11-02

- **Concluído:** investigação documental das APIs; escolha preferencial de JCA/Android Keystore; vectores PBKDF2 e AES-GCM calculados e cruzados em Java JCA/OpenJDK e Python; protocolo de benchmark e matriz Android definidos.
- **Pendente:** executar vectores em API 26+; testar Android Keystore; benchmark físico; fixar codificação Unicode e política de palavra-passe; publicar bytes canónicos/AAD definitivos; validar limites/streaming; round-trip entre dispositivos; testes de interrupção, staging e rollback.
- **Evidência documental:** `14-validacao-tecnica-criptografia-backup.md` e `15-vectores-criptograficos-e-protocolo-benchmark.md`.
- **Estado:** gate técnico parcialmente preparado; não fechado para implementação. Modelo físico global continua NÃO APROVADO.
