#!/usr/bin/env bash
set -euo pipefail

database_file="app/src/main/java/com/daboa/kamba/estoques/data/local/AppDatabase.kt"

# Included in snapshot v1: AuthUserEntity, AuthAuditEventEntity, CategoryEntity, SectorEntity, ProductEntity.
# Intentionally excluded as device-local transient security state: AuthSecurityStateEntity.
expected_entities="$(printf '%s\n' \
  AuthAuditEventEntity \
  AuthSecurityStateEntity \
  AuthUserEntity \
  CategoryEntity \
  SectorEntity \
  ProductEntity | sort)"

actual_entities="$(
  sed -n '/entities = \[/,/^[[:space:]]*],/p' "$database_file" \
    | grep -oE '[A-Za-z0-9_]+::class' \
    | sed 's/::class$//' \
    | sort
)"

if [ -z "$actual_entities" ]; then
  echo "::error::Could not extract Room entities from AppDatabase.kt"
  exit 1
fi

if [ "$actual_entities" != "$expected_entities" ]; then
  echo "::error::Room entity set changed without updating the backup snapshot classification."
  diff -u <(printf '%s\n' "$expected_entities") <(printf '%s\n' "$actual_entities") || true
  exit 1
fi

echo "Room entity coverage is explicit: all persisted entities are included or intentionally excluded."
