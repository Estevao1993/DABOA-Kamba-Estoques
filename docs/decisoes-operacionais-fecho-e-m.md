# Fecho técnico das decisões operacionais E–M — DABOA Kamba Estoques v1.0

**Data:** 2026-11-01  
**Branch:** `docs/modelagem-fisica-global-2026-11-01`  
**Autoridade:** Coordenador Técnico Principal, ao abrigo da delegação expressa do Product Owner para tomar decisões e conduzir o projecto.  
**Estado:** decisões técnicas e operacionais adoptadas como baseline de modelagem V1.0; não constituem aprovação formal do esquema físico, implementação, testes ou homologação.

## 1. Objectivo e regra de prevalência

Este documento fecha, numa única passagem, os contratos que a secção O.2 de `docs/decisoes-pendentes.md` identificou como dependências do modelo físico. Evita reabrir decisões já consolidadas em `docs/decisoes-operacionais-fecho-a-d.md`.

As decisões abaixo são a baseline de engenharia da V1.0, tomada por delegação do Product Owner. Quando um parâmetro numérico ou uma política de operação não tem evidência suficiente, adopta-se o comportamento conservador indicado; não se inventam limites. Uma capacidade que dependa de parâmetro ainda não definido permanece desactivada/bloqueada, sem impedir o restante modelo.

## E. Lotes, validade e FEFO — DECIDIDO

1. O rastreio por lote é configurável por produto. Cada produto declara explicitamente se exige lote nas operações de stock.
2. Quando o produto exige lote, toda a operação que altera stock positivo deve identificar um lote válido. Não se permite uma linha sem lote nem um lote fictício/«desconhecido» para contornar a regra.
3. Quando o produto não exige lote, a operação pode usar lote nulo; a identidade do saldo deve distinguir correctamente lote nulo de qualquer lote real.
4. Um lote pertence a um único produto e estabelecimento. Código de lote, fabrico e validade são atributos rastreáveis; não se presume que o código do fabricante seja globalmente único.
5. A validade é inclusiva até ao fim do dia local indicado. Para comparações e auditoria, o sistema conserva o dia de validade como data civil e o instante da operação em UTC.
6. FEFO é sugestão de ordenação, nunca selecção silenciosa nem movimento automático. O utilizador confirma o lote efectivamente movimentado.
7. A saída normal de lote vencido é bloqueada na V1.0. Não existe override genérico na primeira versão; uma excepção futura exige capacidade própria, permissão específica, motivo, auditoria e revisão.
8. Alertas de proximidade são configuráveis. Até existir configuração explícita, não se fixa um número universal de dias nem se altera o comportamento contabilístico.
9. A granularidade de contagem e saldo é produto + localização + lote quando o produto exige rastreio; caso contrário, produto + localização.

## F. Conferência diária — DECIDIDO

1. O âmbito mínimo de uma sessão é uma localização e um conjunto explícito de produtos; quando aplicável, as linhas são separadas por lote.
2. Estados persistidos da sessão: `aberta`, `em_contagem`, `fechada`, `cancelada`. «Submetida» e «em revisão» são estados derivados da sessão/linhas/divergências, não estados adicionais concorrentes da sessão.
3. A sessão guarda um corte temporal imutável, o saldo esperado nesse corte, o responsável e o âmbito. A contagem não altera o saldo.
4. Submeter congela uma versão da contagem. Correcções posteriores são eventos versionados/auditados, nunca substituição silenciosa.
5. Uma sessão só pode ser fechada quando todas as linhas obrigatórias estão completas e não existem divergências por resolver. Divergências permanecem abertas e visíveis; não se fecha para as esconder.
6. Uma sessão fechada é imutável e não é reaberta na V1.0. Uma nova verificação cria nova sessão ligada à anterior, quando aplicável. Esta regra prevalece sobre formulações antigas que admitiam reabertura da sessão fechada.
7. Cancelar exige motivo e responsável, preserva o histórico e não cria ajuste.
8. O ajuste é separado da contagem, exige permissão explícita e motivo, revalida movimentos posteriores e aplica o delta validado ao saldo corrente.
9. Autoaprovação pelo próprio conferente permanece desactivada. A autorização de ajuste deve identificar solicitante e aprovador; quando a política exigir segunda aprovação, são pessoas diferentes.
10. Se o relógio, corte, sequência de movimentos ou delta não puderem ser determinados com confiança, o ajuste fica bloqueado para revisão; nunca se substitui o saldo corrente pela quantidade contada no corte.

## G. Reversões e movimentos dependentes — DECIDIDO

1. Na V1.0, só existe reversão integral. Reversão parcial permanece desactivada.
2. Cada movimento confirmado pode ter no máximo uma reversão integral efectiva. Repetições do mesmo pedido são idempotentes e não criam segunda compensação.
3. A reversão deve referenciar o movimento original e preservar produto, localização, lote, quantidade normalizada, snapshot de unidade/conversão e pernas originais.
4. Se não existirem movimentos posteriores dependentes e as invariantes forem satisfeitas, a reversão integral pode seguir o fluxo autorizado normal.
5. Se houver movimentos posteriores dependentes, conferência fechada afectada, lote afectado ou risco de saldo negativo, não há reversão automática. O caso fica em investigação controlada, com efeitos suspensos até revisão.
6. A investigação só pode ser encerrada por Supervisor/Responsável com permissão explícita; a resolução exige aprovação de outra pessoa autorizada quando a reversão altera movimentos dependentes ou afecta uma conferência fechada.
7. Não se executam cascatas automáticas nem se apagam/reordenam movimentos posteriores. A solução deve ser composta por eventos compensatórios explícitos, na ordem autorizada e dentro de uma transacção coerente.

## H. Tempo e ordenação offline — DECIDIDO

1. O dispositivo é a única origem operacional da V1.0; não existe sincronização multi-dispositivo nem ordenação global entre dispositivos.
2. Cada evento conserva instante UTC de registo, fuso/offset local observado, actor e sequência local monotónica persistida atribuída dentro da base de dados.
3. A sequência local persistida é a ordem determinística do livro neste dispositivo; timestamps apresentados ao utilizador são informativos e não substituem a sequência para ordenar eventos locais.
4. Se a hora do dispositivo recuar relativamente ao último instante observado, ou houver salto temporal material detectável, o sistema regista anomalia de relógio e sinaliza os eventos afectados. Não reescreve timestamps anteriores nem infere uma hora correcta.
5. A data/hora operacional introduzida pelo utilizador, quando necessária, é guardada separadamente do instante de registo e nunca determina a ordem contabilística.
6. Eventos com sequência local inconsistente, instante inválido ou anomalia temporal relevante não podem fundamentar automaticamente cortes, ajustes ou reversões dependentes; seguem para revisão.
7. Não se usam relógios, UUIDs ou timestamps locais como mecanismo de resolução de conflitos entre dispositivos. Sincronização futura exige arquitectura e decisão próprias.

## I. Correcção e ciclo de vida de produtos — DECIDIDO

1. Produtos com histórico não são apagados fisicamente. A desactivação impede novas operações normais, mas preserva movimentos, contagens e relatórios históricos.
2. Campos descritivos e não estruturais podem ser corrigidos com permissão e auditoria, sem alterar snapshots históricos.
3. Códigos internos e códigos de barras devem respeitar unicidade no âmbito definido para o estabelecimento; duplicados são rejeitados e encaminhados para correcção, nunca fundidos automaticamente.
4. Alterar unidade-base, dimensão, tipo contável/mensurável ou precisão depois de existir movimento é bloqueado no fluxo normal da V1.0. Exige processo extraordinário de migração/reconciliação, fora do âmbito desta versão.
5. Alterar categoria, nome, descrição, observações ou parâmetros não estruturais não reescreve movimentos anteriores.
6. Desactivar produto exige motivo e permissão explícita. Reactivar é permitido com permissão de cadastro, desde que as invariantes sejam novamente validadas.
7. Não se fundem produtos duplicados automaticamente. A consolidação de duplicados com histórico exige plano de migração e reconciliação separado.

## J. Backup e restauro — DEC-FIS-BACKUP-01 — POLÍTICA DE SEGURANÇA APROVADA PELO PRODUCT OWNER

1. V1.0 oferece backup manual exportável pelo selector de documentos Android (SAF), sem cloud, servidor ou sincronização, e uma cópia local protegida no próprio dispositivo.
2. Todo o backup é cifrado antes de ser persistido no destino. O snapshot SQLite deve ser consistente e incluir transacções confirmadas, sem cópia incoerente de ficheiros WAL.
3. **Backup exportado/portátil:** a criação exige uma palavra-passe própria do backup, definida pelo utilizador e independente do PIN/senha de autenticação da aplicação. A palavra-passe é obrigatória em cada criação/exportação; não se usa o PIN de seis dígitos como chave criptográfica.
4. Perfil criptográfico proposto: AES-256-GCM para cifrar o conteúdo; DEK aleatória por backup; KEK derivada da palavra-passe por PBKDF2-HMAC-SHA256 com salt aleatório e parâmetros registados no cabeçalho. A KEK protege a DEK; nonce GCM é único por chave. Cabeçalho/manifesto canónico e metadados críticos são autenticados como AAD. SHA-256 dos bytes finais mantém-se para detecção de corrupção, não substitui autenticação GCM.
5. Os parâmetros numéricos da KDF, política mínima de qualidade da palavra-passe, limites de tamanho e versão final do envelope serão fixados após revisão criptográfica e benchmark em dispositivos Android suportados; não inventar iterações nem enfraquecer parâmetros para acelerar sem medição.
6. **Cópia local:** é cifrada com chave não exportável protegida pelo Android Keystore, sem exigir a palavra-passe do backup portátil. A chave local não é usada para cifrar backups exportados nem permite restauro noutro dispositivo. Perda/reinstalação/reset do dispositivo pode tornar a cópia local inacessível; por isso, não substitui uma exportação SAF.
7. Não existe recuperação por servidor nem reposição da palavra-passe. Se o utilizador perder a palavra-passe de um backup exportado, esse backup não pode ser decifrado e poderá ficar irrecuperável. A aplicação deve avisar antes da criação e não prometer recuperação inexistente. Não guardar palavra-passe, KEK ou DEK em logs ou metadados.
8. Restauro nunca substitui directamente a base activa: importar para staging, validar envelope/autenticidade, formato/versão/hash, executar `integrity_check` e `foreign_key_check`, apresentar resumo e exigir confirmação explícita. Antes da troca, criar cópia local pré-restauro protegida pelo Keystore; troca controlada e rollback integral em falha.
9. A última cópia válida nunca é eliminada automaticamente. Cópias antigas só podem ser removidas por acção explícita do utilizador depois de existir outra cópia validada.
10. Backup/restauro exigem permissão explícita; restauro exige confirmação reforçada e registo de auditoria.
11. Compatibilidade entre dispositivos é limitada à portabilidade dos backups exportados mediante a palavra-passe correcta e versão/schema suportados; não introduz sincronização nem operação multi-dispositivo.
12. **Gate técnico remanescente:** validar biblioteca/API criptográfica, parâmetros KDF por benchmark, serialização canónica do envelope/AAD, rotação/identificação de versão, comportamento de falhas e testes de recuperação antes de implementar. A aprovação desta política não equivale a aprovação do esquema físico global nem a autorização para merge/release.

## K. Relatórios e exportação — DECIDIDO PARA O ÂMBITO V1.0

1. V1.0 inclui consultas e relatórios operacionais de stock, movimentos, lotes/validade, inventário e conferência, com gráficos básicos.
2. Campos limitam-se a dados operacionais: produto, categoria, localização, lote/validade quando aplicável, quantidades/unidades, tipo de operação, motivo, estado, actor e datas.
3. Filtros mínimos: período, localização, produto/categoria, tipo de movimento e estado; filtros por lote quando o rastreio estiver activo.
4. Relatórios são de leitura e derivados de dados confirmados; não alteram saldos nem fecham divergências.
5. Exportação PDF é o formato V1.0. CSV, preços, custos, margens e valorização financeira ficam fora da V1.0.
6. Acesso e exportação respeitam permissões explícitas; a exportação regista actor, instante, filtros e resultado.

## L. Precisão e excepções — DECIDIDO

1. Itens contáveis usam quantidades inteiras.
2. Produtos mensuráveis usam precisão configurada de 0 a 3 casas decimais na unidade-base.
3. Valores que excedam a precisão do produto são rejeitados sem arredondamento silencioso.
4. Não há excepção superior a três casas decimais na V1.0. Uma necessidade real futura exige caso de uso, análise de impacto e decisão específica.
5. Aritmética decimal é exacta; `Float`/`Double` não podem ser usados para quantidades de stock.

## M. Testes, rastreabilidade e gate do esquema físico — DECIDIDO

1. Cada requisito/invariante físico deve mapear para entidade, relação/chave, constraint/índice, transacção e pelo menos um teste verificável.
2. O plano deve cobrir: constraints e unicidade NULL-safe; chaves estrangeiras; atomicidade; idempotência; concorrência; reversões; transferências e trânsito; lotes/validade; snapshots de conversão; cortes e movimentos posteriores; relógio offline; permissões; backup/restauro; migrações Room.
3. Testes unitários não substituem testes de persistência Room/SQLite. Testes instrumentados não são declarados executados sem resultado de CI ou log reproduzível para o SHA exacto.
4. Migrações têm cadeia contínua, schemas Room exportados, sem fallback destrutivo, com preservação do histórico e validação de integridade.
5. Nenhuma entidade Room, migração, SQL executável ou código é alterado por este fecho documental.
6. O esquema físico candidato será produzido e submetido a revisão integrada e aprovação formal própria antes da implementação.

## 2. Pendências explicitamente bloqueadas

Não se inventam nem se activam nesta passagem:
- limites numéricos de segunda aprovação e limiares de alerta de validade;
- cifragem e recuperação de chave do backup;
- compatibilidade/restauro entre dispositivos;
- sincronização multi-dispositivo;
- excepções a lote vencido;
- excepções de precisão acima de três casas;
- reversão parcial e resolução automática de movimentos dependentes;
- encerramento de conferência com divergência não resolvida;
- custos, preços, margens e CSV.

Estas pendências não impedem a modelagem física base desde que as capacidades correspondentes permaneçam desactivadas e os contratos sejam representados sem permissões implícitas.

## 3. Estado de conclusão

As decisões E–M ficam fechadas como baseline técnica documental da V1.0 por delegação do Product Owner. O esquema físico continua **NÃO APROVADO** até ser produzido, reconciliado com as branches de código, revisto e submetido ao gate próprio. Não houve alteração de código, execução de testes, build, APK, merge ou release.


## N. Representação física do stock em trânsito — DEC-FIS-TRANSIT-03 — DECIDIDO

1. Cada estabelecimento terá um armazém lógico de sistema, único e protegido, com tipo_armazem = transito_sistema. Não é um armazém físico nem aparece como destino normal de operações do utilizador.
2. Cada transferência cria uma localização lógica exclusiva de custódia dentro desse armazém, tipo_localizacao = transito_transferencia, is_system_managed = 1 e sem sector. A localização fica ligada à transferência e não pode ser editada, desactivada ou reutilizada por utilizadores.
3. A expedição confirmada cria linhas de movimento da localização física de origem para a localização lógica exclusiva da transferência. A recepção confirmada cria linhas da mesma localização de trânsito para a localização física de destino. As duas pernas permanecem ligadas pelo mesmo transferencia_id e no mesmo livro de movimentos.
4. A localização de trânsito é um balde de custódia do livro, não stock disponível em armazém físico. Consultas de disponibilidade física excluem esse balde; relatórios mostram-no separadamente como stock em trânsito.
5. Uma transferência V1.0 é integral: recepção parcial não confirma. Se houver divergência de quantidade, lote, dano, rejeição ou destino, a recepção fica bloqueada e a transferência permanece sob custódia em trânsito até resolução explícita e auditada. Não creditar destino nem baixar trânsito silenciosamente.
6. Cancelamento só antes da expedição. Depois da expedição, não cancelar o efeito; resolver por recepção, devolução ou reversão compensatória conforme fluxo autorizado. Devolução/rejeição deve movimentar stock a partir do balde de trânsito, preservando ligação à transferência e sem criar saldo negativo.
7. O armazém de trânsito e as localizações de transferência são geridos exclusivamente pelo sistema; movimentos normais, contagens e edições manuais não podem usar esses recursos. Só etapas de transferência e operações compensatórias autorizadas podem movimentá-los.
8. A criação da transferência, da localização de trânsito e dos vínculos é atómica. A expedição e a recepção são transacções distintas, idempotentes e auditáveis.

Esta decisão fecha a representação física base do balde. O modelo físico deve ainda especificar constraints/triggers e testes de criação, isolamento, reconciliação, rejeição/devolução e migração; não autoriza implementação antes da aprovação formal do esquema global.


## O. Contrato canónico de auditoria — DEC-FIS-AUDIT-01 — DECIDIDO

1. auditoria_eventos é append-only; UPDATE e DELETE são proibidos por triggers. Correcções são novos eventos ligados por correlation_id e operacao_id.
2. Cada evento regista actor_type (usuario/sistema), usuario_id quando aplicável, origem_tecnica para eventos do sistema, acção/tipo, resultado, entidade/referência, instante UTC, escopo, motivo quando exigido, correlation_id/operacao_id e aprovação associada.
3. Operações críticas guardam snapshots estruturados before_json/after_json e hash do payload, limitados aos campos necessários à prova da operação.
4. Acções autenticadas exigem actor utilizador válido e activo no instante da operação. Eventos do sistema exigem actor_type=sistema e origem_tecnica não vazia.
5. A auditoria de uma operação transaccional é escrita na mesma transacção do efeito; falha ao gravar auditoria provoca rollback. Backup/restauro usa journal de fases e registos antes/depois, pois a troca de ficheiro não é uma única transacção SQLite.
6. Motivo é obrigatório para ajuste, reversão, cancelamento protegido, alteração de permissões, aprovação/rejeição, restauro e resolução de divergência; resultado e actor são sempre explícitos.
7. Índices permitem pesquisa por instante, actor, entidade, escopo, tipo e correlation_id. Exportação de auditoria respeita permissões e é ela própria auditada.
8. A auditoria protege contra alteração pelas operações normais da aplicação; não se declara inviolável contra acesso externo directo ao ficheiro SQLite. Protecção criptográfica adicional exige gestão de chave própria.


## P. Identificadores físicos e compatibilidade Room v4 — DEC-FIS-ID-01 — DECIDIDO

1. Todas as entidades de domínio novas e existentes usam chave primária TEXT com UUID canónico gerado na aplicação. As FKs correspondentes também são TEXT. Não usar INTEGER AUTOINCREMENT como identidade de domínio.
2. A decisão preserva os IDs TEXT já usados por auth_users, stock_categories, stock_sectors e stock_products no Room v4 e mantém identificadores estáveis para futura sincronização, sem assumir ordem global pelos UUIDs.
3. Campos numéricos permanecem INTEGER quando representam quantidades escaladas, sequências, versões, timestamps, contadores ou tamanhos; esta decisão altera apenas identidades e referências.
4. auth_users é a tabela física de utilizadores e substitui a tabela conceptual usuarios; os campos de autenticação existentes são preservados. As tabelas de perfis/permissões referenciam auth_users.id TEXT. auth_audit_events existente é preservada como trilha de autenticação; auditoria_eventos é a trilha geral de operações.
5. As entidades conceptuais categorias, sectores e produtos mapeiam para as tabelas físicas stock_categories, stock_sectors e stock_products já existentes. O modelo global acrescenta propriedade/escopo e relações por migrações, sem recriar nem perder os IDs.
6. Na migração de v4 para o modelo multi-estabelecimento, os registos legados de catálogo sem escopo são atribuídos a um único estabelecimento e armazém de migração, identificados como placeholders e exigindo confirmação/correcção cadastral antes de movimentos de stock. Não se inferem múltiplos estabelecimentos/armazéns que a versão 4 não registava.
7. As unidades-base legadas são convertidas por mapeamento fechado dos códigos suportados (un, kg, g, L, mL, m) para unidades/dimensões normalizadas. Tipo contável recebe precisão 0; tipo mensurável recebe precisão inicial 3. Código desconhecido, referência inválida ou duplicado que impeça a integridade bloqueia a migração e exige revisão; nunca descartar silenciosamente.
8. A migração preserva autenticação, IDs, categorias, sectores, produtos, estado activo, códigos e timestamps; não inventa movimentos, lotes ou saldos, porque a v4 não os contém.
9. A cadeia de migração parte do schema v4 observado e é contínua, com schema exportado e MigrationTestHelper para cada passo. O número final da versão e a divisão exacta de migrações são fixados na implementação aprovada.


## Q. Máquina de estados das transferências — DEC-FIS-TRANSIT-04 — DECIDIDO

1. Estados persistidos V1.0: agendada, em_transito, em_revisao, recebida, rejeitada, cancelada e revertida. `expedida` é etapa/evento, não estado persistido separado.
2. `agendada` não tem efeito no livro e pode ser cancelada. A expedição confirmada movimenta origem→localização transitória e muda a transferência para `em_transito` na mesma transacção.
3. Divergência de quantidade, lote, dano, rejeição ou destino cria etapa `divergencia` e muda o estado para `em_revisao`; não movimenta stock nem credita destino. A quantidade permanece no balde transitório.
4. De `em_revisao`, só se pode regressar a `em_transito` após resolução documentada sem divergência contabilística, ou concluir por recepção integral exacta, ou por devolução integral à origem. A decisão e a etapa são auditadas.
5. `recebida` exige uma única recepção integral confirmada que debita todo o saldo transitório da transferência e credita o destino. `rejeitada` exige devolução integral confirmada que debita todo o saldo transitório e credita a origem. As duas conclusões são mutuamente exclusivas.
6. Recepção parcial, devolução parcial e baixa parcial por perda/dano não são suportadas na V1.0. Se a quantidade não puder ser recebida ou devolvida integralmente, a transferência permanece em revisão; não forçar fecho, não criar saldo negativo e não ajustar quantidades silenciosamente.
7. `cancelada` só é permitida a partir de `agendada`, antes de qualquer efeito confirmado no livro. Depois da expedição, cancelamento é proibido.
8. `revertida` só é permitida após compensação integral e autorizada das duas pernas originais, com correspondência 1:1 de linhas e sem dependências por resolver. Não reverter apenas expedição ou apenas recepção.
9. `recebida`, `rejeitada`, `cancelada` e `revertida` são terminais na V1.0, salvo novo processo compensatório explicitamente ligado ao original; nunca editar o histórico.
10. A tabela transferencia_etapas conserva cada etapa e, quando houver efeito contabilístico, referencia o movimento correspondente. Triggers validam transições permitidas, estado anterior, tipo de movimento, transferência e actor.


## Q. Máquina de estados de divergência e devolução de transferências — DEC-FIS-TRANSIT-04 — DECIDIDO PELO COORDENADOR TÉCNICO

Esta decisão detalha PO-02 e PO-12 sem activar recepção parcial nem introduzir baixa automática de stock:

1. A transferência nasce `agendada` sem movimentos nem localização de trânsito. Só pode ser cancelada antes da expedição.
2. A expedição cria a localização transitória e confirma a perna origem→trânsito atomicamente. Depois disso, não existe cancelamento simples.
3. A recepção cria a perna trânsito→destino apenas quando a quantidade total e todos os lotes coincidem exactamente com a expedição.
4. Qualquer falta, sobra, lote inesperado/em falta, avaria ou divergência documental abre registo estruturado por produto/lote, muda o estado para `em_divergencia` e mantém todo o saldo contabilístico no trânsito. Não há movimento parcial, perda automática ou crédito ao destino.
5. A divergência só pode ser resolvida por `recontagem_integral` exacta sem avaria, por `correcao_documental` com evidência auditável e contagem física integral exacta, ou por `devolucao_integral` (retorno físico de toda a mercadoria à origem). Diferença não explicada permanece aberta e bloqueia fecho; perda parcial exige decisão funcional própria futura.
6. Devolução após expedição cria uma reversão integral da perna de saída, trânsito→origem, ligada por `revertes_movimento`; só após confirmação o agregado passa a `rejeitada`.
7. Depois de recebida, a transferência só pode ser `revertida` pela compensação integral das duas pernas originais, na ordem inversa e numa única transacção.
8. Etapas e divergências são append-only, com actor, instante, motivo e auditoria. Todas as transições revalidam estado, permissões, escopo, quantidades e lotes dentro da transacção de escrita.

**Limite:** não foi definida política para reconhecer perda parcial ou aceitar quantidade parcial. Essas situações ficam bloqueadas na V1.0 e não podem ser resolvidas por constantes ou permissões implícitas.


## R. Validação técnica da criptografia de backup — DEC-FIS-BACKUP-02 — BASELINE TÉCNICA

1. A investigação documental de 2026-11-02 confirma que a API Android documenta `PBKDF2WithHmacSHA256` desde API 26, compatível em termos de nível de API com o minSdk do projecto. A compatibilidade efectiva dos providers e a interoperabilidade entre dispositivos continuam sujeitas a vectores e testes físicos.
2. A implementação preferida é JCA nativa: `SecretKeyFactory` + `PBEKeySpec` para PBKDF2; `Cipher` com `AES/GCM/NoPadding` para wrapping e payload; `SecureRandom` para salt, DEK e nonces. Não fixar provider para operações JCA software; especificar `AndroidKeyStore` apenas para operações na Keystore.
3. Para cópia local/pré-restauro, usar chave AES não exportável Android Keystore, autorizada apenas para encrypt/decrypt GCM sem padding. A disponibilidade de StrongBox/hardware-backed não é presumida nem requisito universal.
4. Não adoptar Jetpack `security-crypto` como dependência nova: APIs depreciadas em 1.1.0 sem versões futuras. Não usar provider Crypto, SHA1PRNG, fallback criptográfico ou algoritmo próprio.
5. Perfil candidato para benchmark: PBKDF2-HMAC-SHA256 com 600 000 iterações como baseline inicial, salt aleatório de 16 bytes, saída KEK de 32 bytes; AES-256-GCM com nonce de 12 bytes e tag de 16 bytes; DEK aleatória de 32 bytes por backup. Estes valores são referências de ensaio, não parâmetros finais aprovados/congelados.
6. GCM exige que o nonce não se repita com a mesma chave. O nonce de wrapping da DEK e o nonce do payload são distintos. A DEK é nova por backup; a chave Keystore local persistente exige nonces novos em cada operação.
7. O envelope deve ter versão, magic bytes, campos em ordem binária fixa, comprimentos explícitos, inteiros big-endian e codificação UTF-8 definida. O AAD do wrapping usa rótulo de domínio próprio e cabeçalho imutável sem o valor wrapped; o AAD do payload usa rótulo distinto e cabeçalho completo incluindo a DEK envolvida. O formato exacto deve ser publicado com vectores de teste.
8. A codificação Unicode/normalização da palavra-passe, os limites de entrada, política mínima de qualidade, tamanho máximo do payload e estratégia de streaming permanecem gates técnicos/UX; não aplicar trim, conversão de caixa ou normalização silenciosa.
9. O benchmark deve medir derivação PBKDF2 e operações completas de backup/restauro em dispositivos físicos da classe de menor desempenho suportada e em API 26+, com mediana, p95, memória, temperatura e ficheiros de tamanhos diferentes. A baseline OWASP de 600 000 iterações é referência inicial, não substitui benchmark Android.
10. O relatório integral, fontes, envelope, riscos e matriz de testes constam em `docs/modelagem-fisica-global/14-validacao-tecnica-criptografia-backup.md`.
11. Estado: investigação documental inicial concluída; benchmarks, vectores de interoperabilidade, testes instrumentados e revisão criptográfica final não executados. Nenhuma implementação Kotlin/Room fica autorizada por esta decisão. O esquema físico global permanece NÃO APROVADO.


## S. Prova determinística criptográfica — estado documental

Em 2026-11-02 foram adicionados os documentos `14-validacao-tecnica-criptografia-backup.md` e `15-vectores-criptograficos-e-protocolo-benchmark.md`. Os vectores PBKDF2-HMAC-SHA256 (1, 2 e 600 000 iterações) foram cruzados entre Java JCA/OpenJDK, Python e OpenSSL 3.5.5. Os vectores AES-256-GCM foram cruzados entre Java JCA/OpenJDK e Python/cryptography. Esta validação foi executada em ambiente de desenvolvimento não Android; não prova compatibilidade Android API 26+, Keystore, hardware, nem interoperabilidade de dispositivos. Os benchmarks e testes Android continuam pendentes e são gate pré-implementação. A baseline de 600 000 iterações continua candidata, não congelada. Nenhuma implementação Kotlin/Room fica autorizada por este registo; o modelo físico global permanece NÃO APROVADO.
