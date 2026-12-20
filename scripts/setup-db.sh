#!/usr/bin/env bash
# Run once on an empty, disposable local MySQL 8 instance.
set -euo pipefail
cd "$(dirname "$0")/.."
# CREATE DATABASE fails on an existing catalog. Do not use --force.
cat metromind_database_schema.sql db/migrations/00[1-5]_*.sql |
  mysql --protocol=TCP -h 127.0.0.1 -P "${METROMIND_MYSQL_PORT:-3306}" \
        -u "${1:-root}" -p --default-character-set=utf8mb4
echo "Created the metromind schema and applied migrations 001 through 005."
