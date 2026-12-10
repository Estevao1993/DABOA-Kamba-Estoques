# Formato lógico do snapshot DABOA v1

> **Estado documental:** registo técnico/histórico de uma etapa anterior. Não representa, por si só, o estado atual nem substitui as decisões aprovadas em `decisoes-operacionais-tecnicas-v1.0.md`. Para o estado do código, consultar `README.md` e o commit auditado; para o próximo trabalho, consultar `roadmap.md`. Propostas antigas só podem ser reutilizadas após reconciliação com as decisões vigentes.


**Estado:** especificação implementada em código e sujeita a validação CI.  
**Codec:** `BackupSnapshotCodec`  
**Magic:** ASCII `DABOASNP`  
**Versão:** inteiro 32-bit big-endian, atualmente 1.

Este formato descreve o plaintext que será cifrado pelo envelope do backup. Nunca gravar estes bytes diretamente num destino externo: o payload deve ficar protegido pelo envelope autenticado.

## Primitivas de codificação

- Inteiros: big-endian, complemento de dois, largura fixa indicada pelo campo.
- Booleanos: um byte, `0x00` ou `0x01` (DataOutputStream).
- Strings: comprimento int32 big-endian seguido de UTF-8 estrito; comprimento máximo 1 MiB.
- Campo binário: comprimento int32 big-endian seguido dos bytes; hash de 32 bytes e salt de 16 bytes, conforme ao autenticador atual.
- Coleções: contagem int32 big-endian, máximo 100.000 itens por coleção.
- Tamanho total máximo: 64 MiB.
- Strings UTF-8 malformadas, comprimentos negativos/fora do limite e dados finais adicionais são rejeitados.

## Ordem dos campos

1. Magic: 8 bytes `DABOASNP`.
2. Versão do snapshot: int32 (1).
3. Backup ID: string.
4. Data/hora de criação UTC em milissegundos: int64.
5. Contagem de utilizadores: int32; registos ordenados por `id`.
6. Cada utilizador:
   - id (string)
   - displayName (string)
   - loginNormalized (string)
   - passwordHash (campo binário)
   - passwordSalt (campo binário)
   - passwordScheme (string)
   - passwordCost (int32)
   - isActive (boolean)
   - isInitialAdmin (boolean)
   - createdAtUtcMillis (int64)
   - updatedAtUtcMillis (int64)
7. Contagem de eventos de auditoria: int32; registos ordenados por `id`.
8. Cada evento:
   - id (int64)
   - eventType (string)
   - userId nullable (boolean de presença + string quando presente)
   - occurredAtUtcMillis (int64)
   - resultCode (string)
9. Contagem de categorias: int32; registos ordenados por `id`.
10. Cada categoria:
    - id, name, nameNormalized (strings)
    - isActive (boolean)
    - createdAtUtcMillis, updatedAtUtcMillis (int64)
11. Contagem de setores: int32; registos ordenados por `id`.
12. Cada setor:
    - id, name, nameNormalized (strings)
    - isActive (boolean)
    - createdAtUtcMillis, updatedAtUtcMillis (int64)
13. Contagem de produtos: int32; registos ordenados por `id`.
14. Cada produto:
    - id, name, nameNormalized (strings)
    - code nullable (boolean de presença + string quando presente)
    - codeNormalized nullable (boolean de presença + string quando presente)
    - categoryId, baseUnit, quantityType (strings)
    - isActive (boolean)
    - createdAtUtcMillis, updatedAtUtcMillis (int64)

## Regras semânticas

- IDs de utilizadores, categorias, setores, produtos e eventos são únicos.
- loginNormalized é único; nameNormalized é único em cada coleção de catálogo; codeNormalized de produto é único quando presente.
- Hash PBKDF2-HMAC-SHA256 tem exatamente 32 bytes, salt exatamente 16 bytes, scheme tem de ser o identificador suportado pelo autenticador atual e custo tem de estar entre 10.000 e 1.000.000.
- PIN/senha em texto simples não fazem parte do modelo.
- Categorias, setores e produtos têm de respeitar as políticas de nomes da aplicação (nome de apresentação e normalização sem acentos/case-insensitive).
- Cada produto tem de referenciar uma categoria existente no snapshot; categoria inativa é permitida para preservar produtos já existentes.
- Código de produto é opcional; quando presente tem de ser único após normalização.
- Unidade-base e tipo de quantidade têm de respeitar as combinações suportadas: `CONTAVEL` com `un`; `MENSURAVEL` com `kg`, `g`, `L`, `mL` ou `m`.
- Datas não podem ser negativas; custo de verificação de credenciais tem de ser positivo.
- O estado `auth_security_state` não é serializado: é transitório e específico da instalação.
- O histórico de auditoria é preservado, incluindo userId histórico eventualmente sem conta ativa correspondente.

## Cobertura Room v4

Incluídas no snapshot: `auth_users`, `auth_audit_events`, `stock_categories`, `stock_sectors`, `stock_products`.

Excluída intencionalmente: `auth_security_state`, por ser estado transitório local da instalação.

O workflow compara automaticamente as entidades declaradas em `AppDatabase` com esta classificação. Uma entidade persistente nova faz a validação falhar até ser explicitamente incluída ou excluída com justificação, e coberta por testes.

## Compatibilidade

Versões futuras não podem reutilizar o identificador 1 com campos alterados. Uma alteração incompatível exige nova versão e leitor/migrador explícito. Um leitor v1 rejeita qualquer versão diferente de 1 e qualquer byte extra no fim.
