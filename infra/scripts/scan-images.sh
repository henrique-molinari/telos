#!/usr/bin/env bash
# Varre as imagens da Telos (backend, motor e PostgreSQL) com o Grype, da Anchore, fixado por digest.
# Exporta cada imagem para um .tar temporário (sem montar o socket do Docker) e roda o Grype numa imagem descartável.
#
# Uso (a partir da raiz, com as imagens já construídas): bash infra/scripts/scan-images.sh [severidade-minima]
#   severidade-minima: negligible|low|medium|high|critical (padrão: high). Sai com erro se achar algo igual ou pior
#   que tenha correção publicada. Exceções vigentes: SECURITY-EXCEPTIONS.md.
set -euo pipefail
GRYPE="anchore/grype@sha256:661583704a253c0448ed63998b5ea2cd9d5a76ee71eedc4aed439b8ce3e93a1c"
FAIL_ON="${1:-high}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
MNT="$(cygpath -w "$TMP" 2>/dev/null || echo "$TMP")"   # caminho do Windows quando em Git Bash
status=0
for image in telos-backend:dev telos-engine:1.7.2 telos-postgres:17; do
  file="$TMP/$(echo "$image" | tr ':/' '__').tar"
  docker save "$image" -o "$file"
  echo "### $image"
  MSYS_NO_PATHCONV=1 docker run --rm -v "$MNT:/imgs:ro" "$GRYPE" "docker-archive:/imgs/$(basename "$file")" \
    --only-fixed --fail-on "$FAIL_ON" || status=1
done
exit $status
