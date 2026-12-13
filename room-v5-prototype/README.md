# Room v5 SQLite prototype

This module is an isolated compatibility probe. It is not included in the application UI, is not referenced by `:app`, and does not change the production Room database or schema version.

## What it probes

- Two partial unique indexes for local balance buckets, distinguishing `lot_id IS NULL` from `lot_id IS NOT NULL`.
- Room schema validation after closing and reopening a database whose indexes were replaced by partial indexes.
- Foreign-key enforcement for transit accounts and transit projections.
- One transit projection per transit account.
- Nullable unique ledger sequences: multiple drafts may have no sequence, while confirmed rows cannot share one.
- Atomic transaction rollback when a later operation step fails.

## Partial-index experiment

Room's `@Index` annotation does not express a SQL `WHERE` predicate. The prototype declares the expected index names, columns and uniqueness in the entity. During initial database creation, a Room callback replaces the generated full unique indexes with same-name partial unique indexes.

The critical experiment is reopening the database. The instrumentation test checks whether Room 2.8.3 accepts the actual partial indexes during schema validation, and independently verifies that SQLite enforces both NULL and non-NULL uniqueness cases.

This callback technique is only a prototype. It must not be copied into production until the API 26 and API 35 instrumentation runs pass and the generated Room schema/export implications are documented. The JSON schema may not describe the partial predicates even if Room's runtime validation accepts the indexes.

## Run locally

```bash
gradle --no-daemon :room-v5-prototype:assembleDebug
gradle --no-daemon :room-v5-prototype:assembleDebugAndroidTest
gradle --no-daemon :room-v5-prototype:connectedDebugAndroidTest
```

The dedicated GitHub Actions workflow runs the instrumentation suite on API 26 and API 35.

## Explicit exclusions

- No production entities or migrations are changed.
- No v4 database is opened or modified.
- No backup/restore code is changed.
- No production balance or ledger implementation is introduced.
- Passing this probe alone does not approve the full v5 physical model.
