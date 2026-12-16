# Baseline isolada Room v4 e preparação da migração v4 → v5

**Projeto:** DABOA Kamba Estoques  
**Módulo:** `room-v4-v5-migration-prototype`
**Branch de trabalho:** `test/room-v4-v5-migration-prototype`
**Schema de referência protegido:** `app/schemas/com.daboa.kamba.estoques.data.local.AppDatabase/4.json`
**Identity hash histórico:** `61086d78822bfbd6886520dc29207056`

## Âmbito e estado

Esta etapa valida apenas a baseline Room v4. Não implementa migração v4→v5, não altera `:app` nem o schema versionado. A fixture inicia em SQLite independente via DDL explícito; não usa entidades, `Room.databaseBuilder` ou criação de schema Room. O JSON v4 é empacotado como asset de teste e comparado com a estrutura real da fixture. O identity hash é lido como referência e só é gravado em `room_master_table` pelo próprio Room ao abrir a base.

A fixture representa as seis tabelas históricas: `auth_users`, `auth_audit_events`, `auth_security_state`, `stock_categories`, `stock_sectors` e `stock_products`. O DDL mantém os tipos, nulabilidade, chaves primárias, índices e FK declarados no JSON. Não se adicionam constraints não documentadas. A auditoria é a única tabela cuja chave primária declara AUTOINCREMENT.

## Estratégia de verificação

`LegacyV4BaselineTest` mantém os cenários originais de base vazia e populada e inclui a validação de constraints/AUTOINCREMENT. Os dados representativos são inseridos antes de Room: utilizadores com hashes e salts sintéticos, auditoria com ator existente e nulo, dois estados de segurança, categorias, setores e produtos dos dois tipos de quantidade, com e sem código.

Antes de abrir Room, o teste captura todas as linhas/colunas, codificando BLOBs byte a byte, e metadados de estrutura. Depois compara esse snapshot após a primeira abertura e após duas reaberturas Room. Em cada fase verifica também `user_version`, integridade SQLite e integridade referencial. A comparação estrutural cobre SQL de criação, colunas/afinidades/nulabilidade/ordem de PK, índices e regras de FK contra o schema JSON. Operações inválidas são verificadas numa base isolada de constraints, sem contaminar a fixture de preservação.

As constraints exercitadas incluem chaves primárias, unicidade, NOT NULL, FK, `ON DELETE/UPDATE RESTRICT` e avanço de AUTOINCREMENT depois da eliminação do maior ID. O teste não inventa FK entre auditoria e utilizadores, pois essa relação não consta do schema v4.

## Execução local e CI

Na raiz do repositório, com JDK 17, Android SDK (platform 36/build-tools 36.0.0), Gradle 8.13 e emuladores disponíveis:

```sh
gradle --no-daemon :room-v4-v5-migration-prototype:assembleDebug :room-v4-v5-migration-prototype:assembleDebugAndroidTest
gradle --no-daemon :room-v4-v5-migration-prototype:connectedDebugAndroidTest
```

O workflow `.github/workflows/room-v4-v5-migration-prototype.yml` executa a suite instrumentada em API 26 e API 35, publica os relatórios e falha se não encontrar XML JUnit, se não houver testes executados ou se houver falhas, erros ou testes ignorados. Os relatórios são artefactos separados por API. Compilar APKs não conta como execução bem-sucedida dos testes.

## Limitações e critérios de aprovação

Esta baseline não prova uma migração v4→v5. A aprovação exige resultados reais do workflow para ambas as APIs, com relatórios XML presentes e zero falhas/erros/ignorados, além da validação estrutural e integral descrita acima. Uma execução indisponível ou sem relatório deve ser reportada como pendente, nunca como aprovada.

Não são inferidos saldos, movimentos, localizações ou lotes a partir dos produtos/setores v4. `auth_security_state` e os setores são preservados como estão no schema histórico. Não se aplicam defaults futuros às linhas v4.

Neste estado de trabalho, a DDL foi comparada localmente com o JSON v4 usando SQLite: as seis tabelas, colunas, afinidades, nulabilidade, chaves primárias, índices, FK, `user_version=4` e `integrity_check=ok` corresponderam. Isto não substitui compilação Android nem testes instrumentados. Estes ainda estão pendentes: o ambiente disponível não tem Gradle, Android SDK, ADB ou emulador, não expõe `/dev/kvm`, e o host não resolve `dl.google.com`. Os testes API 26/35 só poderão ser declarados executados com os relatórios produzidos pelo workflow no commit atualizado.

## Próxima etapa: preparar, sem implementar

Antes de escrever a migração experimental, fechar e documentar o contrato físico v5: tabelas/colunas, tipos, nulabilidade, defaults, índices, chaves e regras de conversão permitidas. Rever as decisões normativas pendentes da especificação (incluindo saldos de abertura, estados e retenção de auditoria). Depois, definir testes de migração isolados que provem preservação das seis tabelas e ausência de dados históricos inventados. A migração deve permanecer no módulo experimental até revisão explícita; `:app` continua fora do âmbito.
