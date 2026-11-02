# Validação técnica da criptografia de backup — DABOA Kamba Estoques v1.0

**Data:** 2026-11-02  
**Branch:** `docs/modelagem-fisica-global-2026-11-01`  
**Estado:** revisão documental concluída; parâmetros finais e implementação continuam bloqueados por benchmark e testes Android.  
**Decisão funcional de referência:** DEC-FIS-BACKUP-01, aprovada pelo Product Owner.  
**Âmbito:** exportação SAF com palavra-passe e cópia local/pré-restauro protegida pelo Android Keystore.

## 1. Conclusão executiva

A plataforma Android suporta, desde o nível mínimo do projecto (API 26), as primitivas JCA necessárias para a solução aprovada:

- `SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")` está documentada como disponível a partir da API 26.
- AES-GCM é recomendado pela documentação Android; `AES/GCM/NoPadding` é a transformação de referência.
- Android Keystore suporta chaves AES destinadas a cifragem/decifragem GCM e deve ser usado explicitamente como provider apenas nas operações com essa store.
- A implementação deve usar as APIs JCA/Android mantidas pelo sistema, sem fixar provider para PBKDF2/AES software. A documentação Android alerta que fixar provider fora do Android Keystore pode causar incompatibilidade.
- Não adoptar Jetpack `security-crypto`: as APIs dessa biblioteca foram depreciadas na versão estável 1.1.0 e não terão novas versões.

**Conclusão:** não foi identificada necessidade técnica de adicionar uma biblioteca criptográfica externa à V1.0 neste momento. A opção preferida é JCA para PBKDF2 e AES-GCM portável, e Android Keystore para a chave local. A compatibilidade real continua sujeita a testes em dispositivos API 26+.

## 2. Perfil criptográfico recomendado para o protótipo de validação

Os valores abaixo são o perfil técnico de referência para o benchmark, não uma autorização para congelar parâmetros antes dos testes.

| Elemento | Referência de validação | Estado |
|---|---|---|
| Cifra de conteúdo | AES-256-GCM, transformação `AES/GCM/NoPadding` | Confirmada pela política PO |
| DEK | 32 bytes aleatórios, nova em cada backup | Confirmada pela política PO |
| KDF de exportação | PBKDF2-HMAC-SHA256, saída de 32 bytes para KEK | Confirmada pela política PO |
| Iterações PBKDF2 | 600 000 como baseline inicial de benchmark | Candidato; não congelado |
| Salt PBKDF2 | 16 bytes aleatórios por backup | Candidato recomendado |
| Nonce GCM | 12 bytes (96 bits) por operação/chave | Candidato recomendado |
| Tag GCM | 16 bytes (128 bits) | Candidato recomendado |
| CSPRNG | `java.security.SecureRandom` | Recomendado |
| Provider JCA | Provider predefinido do sistema; não fixar nome | Recomendado |
| Cópia local | Chave AES não exportável no Android Keystore, modo GCM | Confirmada pela política PO |

A OWASP publica 600 000 iterações para PBKDF2-HMAC-SHA256 como recomendação actual na sua orientação de armazenamento de palavras-passe. Essa orientação não é, por si só, um benchmark de cifragem de backups em Android; por isso, o valor é apenas a baseline de ensaio. O valor final deve ser o maior custo que cumpra o orçamento de desempenho definido e medido nos dispositivos Android suportados, sem baixar silenciosamente a segurança.

O NIST SP 800-38D recomenda restringir IVs GCM a 96 bits para simplicidade/interoperabilidade e exige unicidade do IV no contexto da chave. A tag de 128 bits é escolhida como perfil conservador. Nunca reutilizar um par (chave, nonce). O limite máximo de dados por operação/chave e a estratégia de ficheiros grandes têm de ser definidos antes da implementação.

## 3. APIs e bibliotecas

### 3.1 Exportação SAF

- Derivar a KEK com `SecretKeyFactory` e `PBEKeySpec`, usando o identificador exacto `PBKDF2WithHmacSHA256`.
- Confirmar em execução a disponibilidade do algoritmo e falhar de forma segura se não estiver disponível; não fazer fallback para SHA-1, cifra sem autenticação ou parâmetros mais fracos.
- Gerar salt, DEK e nonces com `SecureRandom`.
- Usar `Cipher.getInstance("AES/GCM/NoPadding")` para envolver a DEK e cifrar o conteúdo.
- Não especificar provider JCA para PBKDF2/AES software. Especificar `AndroidKeyStore` apenas ao obter/criar a chave na Keystore.
- Limpar referências temporárias a palavra-passe e bytes de chave tão cedo quanto a plataforma permitir; nunca escrever segredos em logs, analytics, crash reports, metadados ou ficheiros temporários em claro.

### 3.2 Cópia local e cópia pré-restauro

- Criar uma chave AES no provider `AndroidKeyStore`, limitada a `PURPOSE_ENCRYPT | PURPOSE_DECRYPT`, `BLOCK_MODE_GCM` e `ENCRYPTION_PADDING_NONE`.
- Manter a chave não exportável; persistir apenas alias não secreto, nonce, DEK envolvida e metadados necessários.
- Não presumir que todos os dispositivos oferecem StrongBox ou hardware seguro. A implementação deve funcionar com Keystore suportada pelo dispositivo e documentar o nível de protecção efectivamente disponível quando a API o expuser.
- A perda/invalidação da chave deve bloquear o restauro local, sem fallback para chave embutida, password de login ou chave recuperada de ficheiro.

### 3.3 Dependências a evitar

- Não usar `androidx.security:security-crypto` como base nova: a documentação Android declara as APIs depreciadas em 1.1.0, sem novas versões.
- Não usar `Crypto` provider, `SHA1PRNG`, providers fixos de terceiros ou primitivas criptográficas próprias.
- Não introduzir Tink/Bouncy Castle ou outra dependência sem uma lacuna demonstrada na API do sistema e revisão de manutenção, compatibilidade, tamanho e superfície de ataque.

## 4. Envelope versionado e autenticação

O formato exportado deve ser independente do dispositivo e conter, no mínimo:

1. Magic bytes/identificador do formato e versão do envelope.
2. Identificador da modalidade de protecção (`passphrase_kdf` ou `android_keystore`).
3. Algoritmos e parâmetros: cifra, KDF, iterações, comprimento do salt, comprimento dos nonces e tag.
4. Salt PBKDF2, quando aplicável.
5. Nonce de wrapping da DEK e DEK envolvida.
6. Nonce GCM do conteúdo.
7. Manifesto: versão da aplicação, versão do formato, versão do schema, tamanho do conteúdo, instante/corte consistente, identificador de instalação/base e metadados de origem/destino que não revelem segredos.
8. Ciphertext e tag GCM do conteúdo.
9. SHA-256 dos bytes finais do envelope, para detecção de corrupção acidental.

### 4.1 Codificação canónica

O cabeçalho não pode depender da ordem de propriedades de JSON, de serialização implícita ou de formatos numéricos variáveis. A proposta é um cabeçalho binário de campos em ordem fixa, com identificadores, comprimentos explícitos, inteiros em big-endian e UTF-8 para texto. A versão do envelope define de forma fechada a ordem, codificação, campos obrigatórios, limites e tratamento de campos desconhecidos. A implementação deve rejeitar campos duplicados, comprimentos inconsistentes, campos obrigatórios ausentes, valores fora dos limites e versões não suportadas.

### 4.2 AAD e separação de domínios

- Wrapping da DEK: AES-GCM com a KEK derivada da palavra-passe. O AAD deve incluir um rótulo de domínio exclusivo para `DABOA backup DEK wrap` e o cabeçalho canónico imutável, excluindo o próprio valor wrapped da DEK.
- Conteúdo: AES-GCM com a DEK. O AAD deve incluir um rótulo de domínio diferente, exclusivo para `DABOA backup payload`, e o cabeçalho canónico completo, incluindo a DEK envolvida.
- Nonce de wrapping e nonce do conteúdo são campos distintos e nunca intercambiáveis.
- A alteração de qualquer parâmetro, versão, metadado autenticado, salt, nonce, DEK envolvida ou ciphertext deve provocar falha de autenticação.
- SHA-256 é apenas verificação adicional de corrupção; não substitui a autenticação GCM e não autentica um ficheiro contra um atacante que possa alterar o ficheiro e o hash em conjunto.

A codificação binária e os bytes exactos de AAD têm de ser fixados em vectores de teste publicados no próprio projecto antes de criar backups reais. Não se deve inventar serialização ad hoc durante a implementação.

## 5. Palavra-passe e interoperabilidade

A palavra-passe do backup permanece independente do PIN/senha da aplicação e nunca é recuperável pelo sistema. Antes de congelar a implementação, é obrigatório definir e testar:

- normalização e codificação Unicode da palavra-passe, incluindo caracteres acentuados, emojis e equivalência Unicode;
- limites máximos de caracteres e bytes, para prevenir consumo abusivo de CPU/memória;
- política mínima de qualidade/comprimento e orientação de criação de frase-passe;
- comportamento de campos vazios, espaços no início/fim e diferença entre maiúsculas/minúsculas;
- compatibilidade da derivação PBKDF2 entre API 26, API 27 e versões actuais, incluindo comparação com vectores PBKDF2 de referência;
- libertação/limpeza de `PBEKeySpec` e arrays temporários após a derivação.

Não aplicar `trim()`, conversão de caixa ou normalização silenciosa sem contrato explícito e vector de interoperabilidade. Não aceitar o PIN de seis dígitos como palavra-passe do backup.

## 6. Plano obrigatório de benchmark e testes

### 6.1 Matriz de desempenho

Executar em pelo menos um dispositivo físico representativo da classe de menor desempenho suportada e em dispositivos API 26+ disponíveis:

- derivação PBKDF2 com vários valores de iteração em torno da baseline de 600 000;
- mediana e percentil 95 de tempo, consumo de memória e impacto térmico;
- criação e restauro com bases pequenas, médias e grandes;
- custo de wrapping/unwrapping e cifra/decifra do payload;
- comportamento com pouco espaço livre, interrupção do processo e SAF lento;
- comportamento de GCM em fluxo/ficheiro grande, sem carregar todo o backup em memória.

O critério de desempenho deve ser definido antes da medição. O valor final de iterações deve manter a baseline de segurança sempre que viável; qualquer valor inferior exige justificação documentada e revisão antes de ser adoptado.

### 6.2 Testes funcionais/criptográficos

- Vectores PBKDF2-HMAC-SHA256 conhecidos e consistentes em todos os níveis Android suportados.
- Round-trip exportar/importar em dispositivos diferentes, mesma palavra-passe e versão de envelope suportada.
- Palavra-passe incorrecta, vazia ou alterada: falha sem produzir plaintext utilizável.
- Adulteração individual de salt, iterações, algoritmos, versão, nonce de wrapping, DEK envolvida, nonce de conteúdo, tag, AAD, manifesto e ciphertext.
- Rejeição de truncagem, concatenação, campos duplicados, comprimentos absurdos, versão desconhecida e payload excessivo.
- Prova de que nonces nunca são reutilizados com a mesma chave; cópias locais repetidas usam nonce novo para a chave Keystore persistente.
- Chave Keystore ausente, invalidada, alias trocado ou dispositivo restaurado: bloqueio seguro e preservação da base activa.
- Falha de escrita SAF, interrupção durante cifragem, falta de espaço, falha de hash e processo encerrado: ficheiro parcial nunca é promovido como válido.
- Falha em qualquer fase do restauro: staging descartado, base activa preservada e cópia pré-restauro utilizável.
- Verificação de ausência de palavra-passe, KEK, DEK ou plaintext em logs, analytics, crash reports e armazenamento temporário.
- Testes de limite de tamanho e de recuperação em API 26 e versões actuais.
- Testes instrumentados de Room/SQLite para snapshot consistente com WAL, `integrity_check`, `foreign_key_check`, staging, troca e rollback.

Nenhum destes testes é declarado executado por esta revisão documental.

## 7. Riscos e decisões técnicas ainda abertas

1. **Iterações finais PBKDF2:** baseline 600 000; congelar após benchmark físico e revisão de segurança.
2. **Política de palavra-passe:** comprimento/qualidade e UX continuam por fechar; não inferir um mínimo comercial sem teste e decisão do PO quando afectar a experiência.
3. **Codificação Unicode:** fechar normalização e conversão exacta de caracteres para PBKDF2 com vectores multiplataforma.
4. **Formato binário/AAD:** publicar especificação exacta e vectores de teste para cada versão.
5. **Tamanho máximo e cifragem de payload:** definir limites e estratégia de streaming segura; não criar chunking criptográfico próprio sem protocolo versionado e revisão.
6. **Keystore:** validar diferenças entre implementações de fabricantes, invalidação e disponibilidade de hardware-backed keys.
7. **Retenção:** manter a regra aprovada de nunca eliminar automaticamente a última cópia válida.

## 8. Fontes técnicas consultadas

- Android Developers — [Cryptography](https://developer.android.com/privacy-and-security/cryptography): algoritmos recomendados, uso de providers, JCA e aviso de depreciação da Jetpack Security Crypto.
- Android Developers — [SecretKeyFactory API](https://developer.android.com/reference/javax/crypto/SecretKeyFactory): `PBKDF2WithHmacSHA256` listado a partir da API 26.
- Android Developers — [KeyGenParameterSpec](https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec): configuração de chaves AES GCM no Android Keystore.
- OWASP — [Password Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html): orientação PBKDF2-HMAC-SHA256 e baseline publicada de 600 000 iterações; usada apenas como referência inicial, não como substituto de benchmark Android.
- OWASP — [Cryptographic Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Cryptographic_Storage_Cheat_Sheet.html): modos autenticados, CSPRNG, separação e ciclo de vida de chaves.
- NIST — [SP 800-38D](https://csrc.nist.gov/pubs/sp/800/38/d/final): GCM, AAD, unicidade de IV e recomendação de IV de 96 bits.
- NIST — [SP 800-38D Rev. 1, segundo pré-projecto de revisão](https://csrc.nist.gov/pubs/sp/800/38/d/r1/2prd): revisão em curso; acompanhar publicação final e actualizar esta análise quando houver norma final nova.

## 9. Estado e gate

- Compatibilidade API documentada: **confirmada em documentação Android para PBKDF2-HMAC-SHA256 desde API 26; teste real ainda pendente**.
- AES-GCM e Android Keystore: **suporte documentado; validação nos dispositivos suportados pendente**.
- Biblioteca: **preferência por JCA/Android Keystore; sem dependência externa aprovada**.
- Perfil de parâmetros: **baseline de ensaio proposta; não congelada**.
- Envelope/AAD: **arquitectura especificada a nível documental; bytes canónicos/vectores ainda pendentes**.
- Benchmark e testes: **não executados**.
- Implementação Kotlin/Room, build e APK: **não realizados nesta etapa**.
- Modelo físico global: **NÃO APROVADO**.

A política aprovada em DEC-FIS-BACKUP-01 mantém-se. Este documento fecha a investigação documental inicial, não o gate de implementação. O backup/restauro só pode ser implementado depois de concluídos os benchmarks, vectores de interoperabilidade, revisão criptográfica e aprovação formal do modelo físico global.


## 10. Prova determinística e benchmark

Os vectores PBKDF2 e AES-256-GCM calculados e cruzados entre Java JCA/OpenJDK e Python, bem como o protocolo de benchmark Android, estão registados em `15-vectores-criptograficos-e-protocolo-benchmark.md`. Esta verificação cruzada não equivale a execução em Android API 26+, Android Keystore ou dispositivos físicos. A matriz Android, os benchmarks, o round-trip interdispositivo e os testes de falha continuam por executar.


### 10.1 Codificação Unicode PBKDF2

O catálogo Android confirma `PBKDF2WithHmacSHA256` desde API 26 e o código-fonte AOSP do provider mapeia a implementação para `PBKDF2WithHmacSHA256UTF8`. O vector Unicode PBKDF2-04 em `15-vectores-criptograficos-e-protocolo-benchmark.md` foi cruzado em Java JCA/OpenJDK e Python. A decisão de normalização NFC ainda não está fechada: deve ser definida e incluída na versão do envelope antes de criar backups de produção. Rejeitar sequências Unicode malformadas; nunca aplicar trim, alteração de caixa ou normalização silenciosa sem contrato versionado.
