#!/usr/bin/env bash
# Backup cifrado do PostgreSQL da Telos. Executar a partir da raiz do repositório, com a stack no ar.
#
# Uso:  TELOS_BACKUP_PASSPHRASE='...' bash infra/scripts/backup.sh [pasta-de-destino]
#
# A frase-senha vem só por variável de ambiente (argumento de linha de comando aparece na lista de processos).
# Guarde-a em cofre, separada da chave de criptografia do histórico (TELOS_DATA_ENCRYPTION_KEY): sem as duas o
# backup não é útil. O arquivo gerado (.dump.enc) pode ficar em disco comum; o dump em claro nunca vai para o disco.
set -euo pipefail
: "${TELOS_BACKUP_PASSPHRASE:?defina TELOS_BACKUP_PASSPHRASE (mínimo de 20 caracteres)}"
[ "${#TELOS_BACKUP_PASSPHRASE}" -ge 20 ] || { echo "TELOS_BACKUP_PASSPHRASE curta demais (mínimo de 20 caracteres)" >&2; exit 2; }
DEST="${1:-backups}"
COMPOSE=(docker compose --env-file infra/.env -f infra/docker-compose.yml)
mkdir -p "$DEST"
umask 077
OUT="$DEST/telos-$(date -u +%Y%m%dT%H%M%SZ).dump.enc"
# pg_dump em formato custom, cifrado em AES-256 com chave derivada por PBKDF2 (600 mil iterações).
"${COMPOSE[@]}" exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' \
  | openssl enc -aes-256-cbc -pbkdf2 -iter 600000 -salt -pass env:TELOS_BACKUP_PASSPHRASE -out "$OUT"
[ -s "$OUT" ] || { echo "backup vazio; removendo" >&2; rm -f "$OUT"; exit 1; }
sha256sum "$OUT" > "$OUT.sha256"
echo "backup gravado: $OUT ($(wc -c < "$OUT") bytes)"
