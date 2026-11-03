# Formato lógico do snapshot DABOA v1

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

## Regras semânticas

- IDs de utilizadores, categorias, setores e eventos são únicos.
- loginNormalized é único; nameNormalized é único em cada coleção de catálogo.
- Hash e salt de credenciais não podem estar vazios; PIN/senha em texto simples não fazem parte do modelo.
- Categorias, setores e produtos têm de respeitar as políticas de nomes da aplicação (nome de apresentação e normalização sem acentos/case-insensitive).\n- Cada produto tem de referenciar uma categoria existente no snapshot; categoria inativa é permitida para preservar produtos já existentes.\n- Código de produto é opcional; quando presente tem de ser único após normalização. Unidade-base e tipo de quantidade têm de respeitar as combinações suportadas pela política de produto.
- Datas não podem ser negativas; custo de verificação de credenciais tem de ser positivo.
- O estado `auth_security_state` não é serializado: é transitório e específico da instalação.
- O histórico de auditoria é preservado, incluindo userId histórico eventualmente sem conta ativa correspondente.
- As entidades Room v4 cobertas são auth_users, auth_audit_events, stock_categories, stock_sectors e stock_products. auth_security_state é excluída por ser estado transitório local. Uma entidade persistente nova exige alteração explícita do formato e testes de cobertura antes de o backup poder alegar completude.

## Compatibilidade

Versões futuras não podem reutilizar o identificador 1 com campos alterados. Uma alteração incompatível exige nova versão e leitor/migrador explícito. Um leitor v1 rejeita qualquer versão diferente de 1 e qualquer byte extra no fim.
