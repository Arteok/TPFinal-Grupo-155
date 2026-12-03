#!/usr/bin/env bash
set -euo pipefail
raiz_proyecto="$(cd "$(dirname "$0")/.." && pwd)"
cd "$raiz_proyecto"
if [ ! -f .env ]; then
  echo 'Copiá .env.example como .env y completá sus valores.' >&2
  exit 1
fi
while IFS= read -r linea || [ -n "$linea" ]; do
  linea="${linea%$'\r'}"
  if [[ "$linea" =~ ^([A-Z][A-Z0-9_]*)=(.*)$ ]]; then export "${BASH_REMATCH[1]}=${BASH_REMATCH[2]}"; fi
done < .env
cd backend
exec ./gradlew bootRun
