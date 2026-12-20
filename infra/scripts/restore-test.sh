#!/usr/bin/env bash
# Prova que um backup restaura: decifra, restaura num banco TEMPORÁRIO (telos_restore_test) e confere a tabela.
# O banco de produção/desenvolvimento não é tocado. Executar a partir da raiz do repositório, com a stack no ar.
#
# Uso:  TELOS_BACKUP_PASSPHRASE='...' bash infra/scripts/restore-test.sh backups/telos-AAAAMMDDTHHMMSSZ.dump.enc
set -euo pipefail
: "${TELOS_BACKUP_PASSPHRASE:?defina TELOS_BACKUP_PASSPHRASE}"
FILE="${1:?informe o arquivo .dump.enc}"
[ -f "$FILE" ] || { echo "arquivo não encontrado: $FILE" >&2; exit 2; }
[ ! -f "$FILE.sha256" ] || sha256sum -c "$FILE.sha256"
COMPOSE=(docker compose --env-file infra/.env -f infra/docker-compose.yml)
PSQL='psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres'

"${COMPOSE[@]}" exec -T postgres sh -c "$PSQL -c 'DROP DATABASE IF EXISTS telos_restore_test' -c 'CREATE DATABASE telos_restore_test'"
trap '"${COMPOSE[@]}" exec -T postgres sh -c "$PSQL -c \"DROP DATABASE IF EXISTS telos_restore_test\"" >/dev/null 2>&1 || true' EXIT

openssl enc -d -aes-256-cbc -pbkdf2 -iter 600000 -pass env:TELOS_BACKUP_PASSPHRASE -in "$FILE" \
  | "${COMPOSE[@]}" exec -T postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d telos_restore_test --no-owner --exit-on-error'

ROWS=$("${COMPOSE[@]}" exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d telos_restore_test -Atc "SELECT count(*) FROM simulation"')
HIST=$("${COMPOSE[@]}" exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d telos_restore_test -Atc "SELECT count(*) FROM flyway_schema_history WHERE success"')
echo "restauração OK: ${ROWS} simulação(ões), ${HIST} migração(ões) aplicada(s)"
