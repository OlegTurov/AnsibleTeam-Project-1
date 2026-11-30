#!/usr/bin/env bash
set -euo pipefail

MIGRATIONS_DIR="${1:-/migrations}"

mapfile -t files < <(find "$MIGRATIONS_DIR" -maxdepth 1 -type f -name '*.sql' | LC_ALL=C sort)

for file in "${files[@]}"; do
  echo "[RUN] $(basename "$file")"
  psql -v ON_ERROR_STOP=1 -q -f "$file"
done

echo "[DONE] Все миграции выполнены."
