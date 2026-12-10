# Envelope criptográfico DABOA Backup V1

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Estado:** implementado no código; custo KDF produtivo ainda bloqueado por calibração.  
**Implementação:** `BackupEnvelope`  
**Magic:** ASCII `DABOABKP`.

## Cabeçalho binário

Todos os inteiros são big-endian. O cabeçalho tem exatamente 48 bytes e é autenticado integralmente como AAD do AES-GCM.

| Offset | Tamanho | Campo | Regra |
|---:|---:|---|---|
| 0 | 8 | Magic | ASCII `DABOABKP` |
| 8 | 1 | Major | 1 |
| 9 | 1 | Minor | 0 |
| 10 | 1 | Payload format | 1 = snapshot lógico v1 |
| 11 | 1 | KDF profile ID | 1..255; allowlist local obrigatória |
| 12 | 4 | PBKDF2 iterations | Deve coincidir exatamente com o perfil local |
| 16 | 16 | Salt | Aleatório CSPRNG |
| 32 | 12 | GCM nonce | Aleatório CSPRNG |
| 44 | 4 | Ciphertext length | Inclui a tag GCM de 16 bytes |

Depois do cabeçalho segue o ciphertext AES-GCM, que contém a tag de autenticação de 128 bits no final. O tamanho total é exatamente `48 + ciphertextLength`. O payload plaintext máximo é 64 MiB.

## Criptografia

- AES-256-GCM, `AES/GCM/NoPadding`.
- PBKDF2-HMAC-SHA256, saída de 256 bits.
- Frase-senha normalizada Unicode NFC antes da derivação.
- Salt de 16 bytes e nonce de 12 bytes gerados por `SecureRandom` para cada criação.
- AAD = os 48 bytes exatos do cabeçalho, sem reserialização.
- Buffers mutáveis da frase-senha, chave derivada, salt, nonce e ciphertext temporário são limpos no fluxo de execução.
- Keystore não participa da derivação da chave portátil.

## Rejeições antecipadas

Antes de executar PBKDF2, o leitor valida tamanho mínimo/máximo, magic, versão, formato do payload, KDF ID conhecido, igualdade exata do custo com o perfil local, comprimento do ciphertext e ausência de bytes adicionais.

O leitor nunca usa diretamente o custo fornecido pelo ficheiro como parâmetro de trabalho. Um ID desconhecido ou custo divergente é rejeitado antes da derivação. Frase-senha errada, nonce/ciphertext/tag adulterados e AAD inválida falham na autenticação GCM.

## Perfis KDF e bloqueio de produção

O código não define um perfil KDF produtivo padrão. O código rejeita perfis abaixo de 100.000 iterações e acima de 2.000.000; os testes usam 100.000 iterações exclusivamente para validar o protocolo. 600.000 iterações permanece candidato de investigação, não decisão final.

A integração de produção só poderá fornecer o mapa de perfis permitido depois de:
1. calibrar o mesmo caminho PBKDF2 usado em produção em API 26 e API 35;
2. medir dispositivos físicos representativos e estabelecer orçamento de tempo/memória;
3. documentar o perfil e os limites de compatibilidade;
4. adicionar vetores de interoperabilidade e testes de leitura de perfil antigo.

Até esse gate, o envelope pode ser exercitado em testes com perfil de teste, mas não deve ser exposto como funcionalidade de backup ao utilizador.
