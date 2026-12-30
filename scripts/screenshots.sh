#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

VERSION=1.63.0

value() {
  { grep -E "^$1=" .env || true; } | tail -1 | cut -d= -f2-
}

client=$(docker compose ps -q client)
if [ -z "$client" ]; then
  echo "The application is not running. Start it with ./scripts/demo.sh" >&2
  exit 1
fi

mkdir -p docs/screenshots

docker run --rm --network "container:$client" \
  -e ADMIN_EMAIL="$(value ADMIN_EMAIL)" \
  -e ADMIN_PASSWORD="$(value ADMIN_PASSWORD)" \
  -v "$PWD/scripts/screenshots.mjs:/shots/screenshots.mjs:ro" \
  -v "$PWD/docs/screenshots:/shots/out" \
  -w /shots "mcr.microsoft.com/playwright:v$VERSION-noble" \
  bash -c "npm install --silent --no-save playwright@$VERSION && node screenshots.mjs"
