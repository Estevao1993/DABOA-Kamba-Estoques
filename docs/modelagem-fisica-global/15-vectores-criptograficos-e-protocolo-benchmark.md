# Vectores criptográficos e protocolo de benchmark — DABOA Kamba Estoques v1.0

**Data:** 2026-11-02  
**Branch:** `docs/modelagem-fisica-global-2026-11-01`  
**Estado:** vectores de referência calculados e cruzados em ambiente Java SE/Python; ainda não executados em Android API 26+ nem em dispositivos físicos.  
**Dependência documental:** `14-validacao-tecnica-criptografia-backup.md`.  
**Uso:** exclusivamente testes determinísticos; nunca reutilizar chaves/nonces destes vectores em dados reais.

## 1. Objectivo e limites

Este documento fornece valores conhecidos para detectar divergências entre implementações de PBKDF2-HMAC-SHA256 e AES-256-GCM, e define um protocolo reproduzível de benchmark Android.

Os vectores foram calculados por duas implementações locais independentes no nível da API:
- PBKDF2: Java JCA (OpenJDK 21) e Python `hashlib.pbkdf2_hmac`; o primeiro vector também foi confirmado com OpenSSL 3.5.5.
- AES-GCM: Java JCA (OpenJDK 21) e Python `cryptography` (backend OpenSSL).

**Limite importante:** esta verificação cruzada não valida Android, Conscrypt, Android Keystore, StrongBox, nem qualquer dispositivo de produção. Também não constitui certificação FIPS/CAVP. A NIST disponibiliza vectores informais para algoritmos cobertos pelo CAVP; a lista pública CAVP consultada não apresenta PBKDF2 como ensaio autónomo equivalente aos vectores usados aqui. Os vectores locais são fixtures de projecto e devem ser revistos quando se definir a codificação Unicode final.

## 2. PBKDF2-HMAC-SHA256 — vectores de referência

Todos os valores são hexadecimais, salvo indicação em contrário. A password e o salt são bytes ASCII nos vectores 1 e 2. Comprimento da chave derivada: 32 bytes.

### PBKDF2-01

| Campo | Valor |
|---|---|
| Password (ASCII) | `password` |
| Password bytes | `70617373776f7264` |
| Salt (ASCII) | `salt` |
| Salt hex | `73616c74` |
| Iterações | `1` |
| DK length | `32 bytes` |
| DK esperado | `120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b` |

### PBKDF2-02

| Campo | Valor |
|---|---|
| Password (ASCII) | `password` |
| Salt (ASCII) | `salt` |
| Iterações | `2` |
| DK length | `32 bytes` |
| DK esperado | `ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43` |

### PBKDF2-03 — baseline candidata

| Campo | Valor |
|---|---|
| Password (ASCII) | `password` |
| Salt (ASCII) | `salt` |
| Iterações | `600000` |
| DK length | `32 bytes` |
| DK esperado | `669cfe52482116fda1aa2cbe409b2f56c8e4563752b7a28f6eaab614ee005178` |

Este vector é útil para medir a baseline candidata, mas não define o valor final de produção. O benchmark deve usar password/salt de teste e nunca guardar a DK derivada em logs.

### PBKDF2-04 — caracteres Unicode (UTF-8, sem normalização implícita neste vector)

| Campo | Valor |
|---|---|
| Password | `päss🔐` |
| Password bytes UTF-8 | `70c3a47373f09f9490` |
| Salt (16 bytes) | `000102030405060708090a0b0c0d0e0f` |
| Iterações | `2` |
| DK length | `32 bytes` |
| DK esperado | `6c918ee5062c212e37ece5d66a598d8d1feb0c004bc89390cc97495525026130` |

Este vector foi cruzado entre `hashlib.pbkdf2_hmac` (Python) e `SecretKeyFactory("PBKDF2WithHmacSHA256")` + `PBEKeySpec` (Java JCA/OpenJDK). O AOSP documenta a implementação `PBKDF2WithHmacSHA256UTF8` e o catálogo Android indica disponibilidade do algoritmo desde API 26; a execução real em API 26 continua obrigatória. O contrato final deve decidir e versionar se a entrada é normalizada em NFC antes de ser entregue ao JCA. Até essa decisão, PBKDF2-04 testa apenas o texto precomposto exacto indicado e não resolve equivalência Unicode.

## 3. AES-256-GCM — vectores de referência

A saída `ciphertext || tag` usa tag de 128 bits (16 bytes). Nonce tem 12 bytes. Chave, nonce e plaintext são artificiais e exclusivos para testes.

### GCM-01 — payload e AAD

| Campo | Hex |
|---|---|
| Key (32 bytes) | `000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f` |
| Nonce (12 bytes) | `000102030405060708090a0b` |
| AAD UTF-8 | `DABOA-test-AAD-v1` |
| AAD hex | `4441424f412d746573742d4141442d7631` |
| Plaintext UTF-8 | `DABOA test payload` |
| Plaintext hex | `4441424f412074657374207061796c6f6164` |
| Ciphertext || tag esperado | `0343945484c5b67efe35b7fbd0901402e2b2165d59c96f93cd09bb122c454cb3edc9` |

### GCM-02 — mensagem vazia, tag-only

| Campo | Hex |
|---|---|
| Key (32 bytes, todos zero) | `0000000000000000000000000000000000000000000000000000000000000000` |
| Nonce (12 bytes, todos zero) | `000000000000000000000000` |
| AAD | vazio |
| Plaintext | vazio |
| Ciphertext | vazio |
| Tag esperada | `530f8afbc74536b9a963b4f1c4cb738b` |

O vector GCM-02 verifica a tag e a configuração de 128 bits para entrada vazia. O vector GCM-01 verifica simultaneamente cifragem de payload, AAD e tag.

## 4. Critérios de aprovação dos vectores

Em cada implementação Android API 26+ e em cada versão principal Android incluída na matriz:

1. PBKDF2-01, PBKDF2-02 e PBKDF2-03 devem produzir exactamente os 32 bytes esperados.
2. GCM-01 deve produzir exactamente `ciphertext || tag` esperado e decifrar para os bytes originais.
3. GCM-02 deve produzir exactamente a tag esperada.
4. AAD alterado, chave alterada, nonce alterado, ciphertext alterado ou tag alterada devem falhar autenticação; nenhum plaintext parcial pode ser exposto à camada de aplicação.
5. A implementação não pode aceitar algoritmo, tamanho de chave, tamanho de nonce, tamanho de tag ou parâmetros fora do perfil permitido.
6. Os testes determinísticos usam nonces fixos apenas nos fixtures. O código de produção deve gerar nonces aleatórios e garantir que nunca se repetem com a mesma chave.
7. Qualquer divergência bloqueia o gate; não se corrige o esperado para acomodar uma implementação divergente sem identificar a causa.

## 5. Protocolo de benchmark PBKDF2

### 5.1 Ambiente mínimo a registar

Para cada execução, registar sem dados secretos:
- fabricante/modelo do dispositivo;
- versão Android, API level, patch de segurança;
- ABI/arquitectura e RAM;
- versão/build da aplicação de teste;
- provider JCA reportado para a operação, sem forçar provider;
- estado térmico/bateria e se o dispositivo estava ligado à alimentação;
- data/hora e número de repetições.

Não recolher IMEI, número de série, identificadores pessoais ou conteúdo de backups.

### 5.2 Matriz de ensaio

Executar pelo menos:
- API 26 no dispositivo físico de menor desempenho que faça parte da matriz suportada;
- um dispositivo físico de gama intermédia;
- versão Android mais recente disponível na matriz;
- emulador apenas como verificação suplementar, nunca como substituto do hardware físico.

Ensaiar iterações: `300000`, `450000`, `600000`, `750000` e `900000`. Estes pontos são uma grelha experimental, não uma autorização para reduzir a baseline recomendada. Se 600 000 não cumprir o orçamento de desempenho, interromper e rever arquitectura/UX/escopo antes de reduzir parâmetros.

### 5.3 Procedimento

1. Verificar disponibilidade de `PBKDF2WithHmacSHA256`; se ausente, falhar de forma segura e registar o provider/erro sem segredos.
2. Executar 3 aquecimentos por parâmetro, descartando-os.
3. Executar 30 medições por parâmetro em condições térmicas estáveis.
4. Registar cada duração com relógio monotónico (`SystemClock.elapsedRealtimeNanos` no Android).
5. Calcular mediana, p95, mínimo, máximo e dispersão; reportar resultados por dispositivo/API, sem misturar plataformas.
6. Repetir a matriz em condições de carga normal e após uma sequência de operações para observar throttling térmico.
7. Medir separadamente tempo de derivação, wrapping/unwrapping da DEK e cifragem/decifragem do payload.
8. Não executar benchmark durante backup/restauro de dados reais; usar apenas fixtures sintéticos.

### 5.4 Critério de desempenho

Antes da execução, o Coordenador Técnico deve propor um orçamento de UX para derivação e operações completas. O orçamento deve ser medido e documentado; não declarar que 600 000 é aceitável sem resultados. A selecção final deve privilegiar a maior contagem que cumpra o orçamento no dispositivo físico de menor desempenho suportado, mantendo margem para variação térmica. Qualquer desvio abaixo de 600 000 exige revisão de segurança e decisão formal antes de adopção.

## 6. Matriz de testes Android a produzir

| ID | Ensaio | Evidência exigida |
|---|---|---|
| AND-CRYPTO-01 | PBKDF2-01/02/03 em API 26 | Testes instrumentados verdes + log de versão/API |
| AND-CRYPTO-02 | GCM-01/02 em API 26 | Testes instrumentados verdes + bytes exactos |
| AND-CRYPTO-03 | Repetição dos vectores na versão Android actual | Mesmos bytes esperados |
| AND-CRYPTO-04 | Adulteração de AAD/ciphertext/tag/key/nonce | Falha de autenticação; zero plaintext entregue |
| AND-CRYPTO-05 | Android Keystore AES-GCM create/encrypt/decrypt | Alias, parâmetros não secretos e resultado de teste |
| AND-CRYPTO-06 | Keystore key invalidada/ausente | Falha segura; base activa intacta |
| AND-CRYPTO-07 | Benchmark PBKDF2 por dispositivo/API | Dados brutos e resumo estatístico |
| AND-CRYPTO-08 | Round-trip entre dois dispositivos | Hash de conteúdo restaurado e validação de schema |
| AND-CRYPTO-09 | Interrupção/falta de espaço/restauro falhado | Ficheiro parcial não promovido; rollback provado |
| AND-CRYPTO-10 | Inspecção de logs e ficheiros temporários | Ausência de password, KEK, DEK e plaintext |

Cada resultado deve indicar commit, workflow run, dispositivo/API e identificador do teste. Um teste local sem registo reproduzível não fecha o gate de release.

## 7. Estado da prova técnica

- Vectores PBKDF2: **calculados e cruzados em Java JCA/OpenJDK e Python; PBKDF2-01 também confirmado por OpenSSL**.
- Vectores AES-GCM: **calculados e cruzados em Java JCA/OpenJDK e Python/cryptography**.
- Android API 26+: **não executado**.
- Android Keystore/StrongBox: **não executado**.
- Benchmark em dispositivos físicos: **não executado**.
- Interoperabilidade entre dispositivos Android: **não executada**.
- Implementação Kotlin/Room: **não autorizada/não realizada nesta fase**.
- Modelo físico global: **NÃO APROVADO**.

## 8. Referências

- NIST CAVP — âmbito dos algoritmos e vectores informais: https://csrc.nist.gov/projects/cryptographic-algorithm-validation-program
- NIST ACVP — documentação dos protocolos de teste: https://pages.nist.gov/ACVP/
- Android libcore — catálogo de algoritmos e níveis API suportados: https://android.googlesource.com/platform/libcore/+/master/tools/docs/crypto/data/crypto_support.json
- Android Keystore/KeyMint — capacidades AES/GCM e nonce: https://source.android.com/docs/security/features/keystore/features
- OWASP ASVS — baseline PBKDF2-HMAC-SHA256 de 600 000 iterações: https://github.com/OWASP/ASVS/blob/master/5.0/en/0x92-Appendix-C_Cryptography.md

