# 12. Modelo físico candidato — DABOA Kamba Estoques v1.0

**Data:** 2026-11-01  
**Branch:** docs/modelagem-fisica-global-2026-11-01  
**Estado:** CANDIDATO DOCUMENTAL PARA REVISÃO INTEGRADA — NÃO APROVADO  
**Base de código de referência:** feat/fase-02-categorias@6b3e09e93baae00dad7c509f338121ff754ac1dc (Room v4).

## 12.1 Objectivo e limite

Este documento consolida a arquitectura física candidata a partir do dicionário, ERD, constraints, fluxos, migrações, rastreabilidade e plano de testes. É uma especificação para revisão; não é SQL executável, não altera Room, não cria migrações reais e não declara testes executados.

## 12.2 Princípios vinculativos V1.0

1. Android nativo, Kotlin, Jetpack Compose, Room/SQLite local e operação 100% offline; uma instalação/base operacional num dispositivo de cada vez.
2. PKs/FKs de domínio em TEXT UUID canónico; INTEGER para quantidades escaladas, sequências, versões, timestamps, contadores e tamanhos.
3. Histórico de movimentos confirmados é a única fonte de verdade do stock; saldos são derivados por produto + lote NULL-safe + localização.
4. Quantidades usam INTEGER escalado por 1000, precisão máxima de três casas, sem Float/Double nem arredondamento silencioso.
5. Qualquer débito que produza saldo negativo é rejeitado integralmente na V1.0.
6. Abertura inicial positiva exige localização activa; zero/negativo é rejeitado; cada item liga-se 1:1 à linha saldo_inicial.
7. Transferência de um produto por agregado, entre armazéns do mesmo estabelecimento, com armazém lógico de trânsito e localização exclusiva por transferência (DEC-FIS-TRANSIT-03); recepção integral na V1.0; divergência exige recontagem integral exacta ou devolução integral, sem perda/recepção parcial.
8. Lote é obrigatório quando configurado; validade inclusiva; FEFO é sugestão; lote vencido não tem override genérico na V1.0.
9. Conferência preserva corte imutável; ajuste aplica delta ao saldo corrente; sessão fechada não reabre.
10. Reversão é integral, idempotente e com correspondência 1:1 por linha; dependências bloqueiam execução automática.
11. Permissões são explícitas, por estabelecimento e opcionalmente armazém/sector; fail-closed; negação explícita prevalece; Administrador não recebe poderes críticos implicitamente.
12. Autoaprovação desactivada; segunda aprovação baseada em risco, com solicitante e aprovador distintos e payload congelado.
13. Auditoria geral append-only, com actor, acção, resultado, escopo, motivo, correlação e snapshots mínimos (DEC-FIS-AUDIT-01).
14. Backup manual exportável SAF com palavra-passe obrigatória independente do PIN, AES-256-GCM e DEK aleatória por backup protegida por KEK derivada via PBKDF2-HMAC-SHA256; manifesto autenticado como AAD e SHA-256 para detecção de corrupção. Cópia local cifrada por chave Android Keystore não exportável. Perda da palavra-passe torna o backup exportado irrecuperável; perda da chave/dispositivo pode tornar a cópia local inacessível. Parâmetros KDF e envelope final exigem benchmark/revisão antes da implementação.
15. Produtos com histórico não são apagados; custos, margens, valorização financeira, CSV, sincronização multi-dispositivo e recepção parcial de transferências ficam fora da V1.0.

## 12.3 Domínios e entidades

| Domínio | Entidades lógicas propostas |
|---|---|
| Organização | estabelecimentos, armazens, sectores, localizacoes |
| Catálogo | categorias, dimensoes, unidades_medida, produtos, apresentacoes_produto, conversoes_produto, lotes_produto |
| Identidade e autorização | auth_users, perfis, permissoes, usuario_permissoes, aprovacoes_operacao |
| Abertura | estoque_inicial_sessao, estoque_inicial_item |
| Livro e transferências | movimentos_estoque, movimento_linhas, transferencias_estoque, transferencia_etapas, transferencia_divergencias, transferencia_divergencia_itens, movimento_dependencias |
| Inventário | inventario_sessao, inventario_contagem, inventario_divergencia, ajustes_estoque |
| Reversões | revertes_movimento, reversao_linhas |
| Auditoria e recuperação | auditoria_eventos, backup_metadados |
| Operação offline local | dispositivos_local, offline_eventos, offline_eventos_conflitos |

O dicionário 03 contém os campos, tipos, PK/FK, UNIQUE, CHECK e índices propostos. O ERD 04 define cardinalidades. A presente tabela é apenas o mapa de domínios, não substitui esses documentos.

## 12.4 Compatibilidade com Room v4

Preservar IDs e tabelas físicas existentes: auth_users, stock_categories, stock_sectors e stock_products. Preservar também auth_audit_events e auth_security_state. As entidades conceptuais categorias, sectores e produtos correspondem às tabelas físicas stock_categories, stock_sectors e stock_products.

Room v4 ainda não tem estabelecimento_id em categorias/produtos, armazem_id em sectores, localização, unidade normalizada, lotes, movimentos, transferências, inventário, permissões com escopo, auditoria geral ou backup/restauro global. A migração deve introduzir essas relações sem recriar IDs nem inventar movimentos/saldos.

Plano candidato de migrações: 4→5 (escopo institucional, armazém/localização, unidades e propriedade do catálogo); 5→6 (lotes, abertura, livro, transferências e trânsito); 6→7 (inventário, permissões, aprovações, auditoria geral, backup e estruturas offline). Os números são provisórios e só se fixam após aprovação formal.

Os registos legados sem escopo são atribuídos a um estabelecimento/armazém placeholder único, marcado para revisão, porque v4 só tinha um catálogo global. Unidades legadas são mapeadas apenas para un, kg, g, L, mL e m. Código desconhecido ou relação ambígua bloqueia a migração; nenhum registo é descartado ou fundido silenciosamente.

## 12.5 Modelo de stock e trânsito

O saldo é calculado exclusivamente pelas linhas confirmadas: destino soma, origem subtrai. A abertura é ligada ao livro por movimento_id e movimento_linha_id únicos, preenchidos na mesma transacção que confirma sessão, movimento, linhas e auditoria.

Cada estabelecimento tem um armazém lógico de trânsito do sistema. Cada transferência cria uma localização transitória exclusiva nesse armazém. Expedição movimenta origem física → localização transitória; recepção integral movimenta localização transitória → destino físico. O saldo transitório é parte do mesmo livro, mas não é stock disponível de armazém físico. Divergência bloqueia recepção e mantém a custódia até resolução explícita.

## 12.6 Segurança, auditoria e recuperação

Permissões exigem actor activo, capacidade explícita e escopo compatível; qualquer negação aplicável prevalece. A segunda aprovação usa aprovacoes_operacao com hash/versionamento do payload e actor diferente. A auditoria geral é append-only e a operação transaccional só confirma se o evento de auditoria for gravado na mesma transacção. Restauro usa staging/journal/cópia prévia/rollback, não uma suposta transacção SQLite única.

Backup manual exportável SAF e cópia local seguem DEC-FIS-BACKUP-01. A investigação inicial de APIs, envelope e parâmetros candidatos está em `14-validacao-tecnica-criptografia-backup.md`; benchmark, vectores, política de palavra-passe, tamanho/streaming e testes físicos continuam bloqueados. Não implementar backup/restauro antes de fechar esses gates.

## 12.7 Gates e pendências técnicas remanescentes

- Implementar e testar a máquina de estados de divergência, recontagem integral, devolução e reversão especificada nos documentos 03–09; recepção parcial continua desactivada.
- Concluir o gate técnico descrito em `14-validacao-tecnica-criptografia-backup.md`: benchmark PBKDF2 em hardware suportado, codificação Unicode da palavra-passe, formato binário/AAD e vectores, limites/streaming, compatibilidade Keystore e testes instrumentados; DEC-FIS-BACKUP-01 mantém-se aprovada.
- Definir limites numéricos para automações de segunda aprovação e alertas; até lá, automações dependentes permanecem desactivadas.
- Produzir SQL/Room entities/DAOs/triggers/índices e cadeia real de migrações a partir do modelo aprovado.
- Executar MigrationTestHelper e testes instrumentados de integridade, concorrência, transferência/trânsito, inventário, permissões, auditoria, backup/restauro e preservação de dados v4.
- Reconciliar diferenças restantes de workflow, AuthPreparationScreen, testes e documentação entre as branches divergentes antes de qualquer merge.

## 12.8 Gate de aprovação

Este candidato só pode ser submetido à aprovação formal depois de uma revisão integrada única dos documentos 01–11, confirmação da coerência entre dicionário/ERD/constraints/transacções/testes e validação do plano de migração v4. Até essa aprovação, o esquema físico global permanece **NÃO APROVADO**. Não houve alteração de código, merge, build, APK ou release nesta etapa.

## 12.9 Referências de decisões técnicas fechadas

- DEC-FIS-ID-01: PK/FK UUID TEXT e compatibilidade/migração Room v4.
- DEC-FIS-TRANSIT-03: armazém lógico de trânsito por estabelecimento e localização exclusiva por transferência.
- DEC-FIS-TRANSIT-04: estados de divergência/recontagem/devolução/rejeição e reversão pós-recepção, sem recepção parcial nem baixa automática.
- DEC-FIS-AUDIT-01: contrato canónico append-only de auditoria.
- PO-03: vínculo único da sessão de abertura ao cabeçalho saldo_inicial e de cada item à sua linha de movimento.
- PO-04/PO-05: escopo de permissões, negação prevalecente, aprovação separada e salvaguarda do último gestor de utilizadores.
