#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

API=http://localhost:8080/api/v1

value() {
  { grep -E "^$1=" .env || true; } | tail -1 | cut -d= -f2-
}

set_value() {
  { grep -vE "^$1=" .env || true; } > .env.tmp
  echo "$1=$2" >> .env.tmp
  mv .env.tmp .env
}

default_value() {
  if [ -z "$(value "$1")" ]; then
    set_value "$1" "$2"
  fi
}

field() {
  sed -n "s/.*\"$1\":\"\([^\"]*\)\".*/\1/p"
}

[ -f .env ] || cp .env.example .env
default_value JWT_SECRET "$(openssl rand -hex 32)"
default_value ADMIN_EMAIL admin@example.com
default_value ADMIN_PASSWORD "$(openssl rand -hex 8)"

docker compose up -d --build db server client

echo "Waiting for the server..."
for attempt in $(seq 1 60); do
  curl -fs http://localhost:8080/actuator/health > /dev/null && break
  if [ "$attempt" -eq 60 ]; then
    echo "The server did not start. Check: docker compose logs server" >&2
    exit 1
  fi
  sleep 2
done

key_status=$(curl -s -o /dev/null -w '%{http_code}' -H "X-Api-Key: $(value AGENT_API_KEY)" "$API/machines")

if [ "$key_status" != "403" ]; then
  token=$(curl -fsS "$API/auth/login" -H 'Content-Type: application/json' \
    -d "{\"email\":\"$(value ADMIN_EMAIL)\",\"password\":\"$(value ADMIN_PASSWORD)\"}" | field accessToken)
  api_key=$(curl -fsS "$API/machines" -H "Authorization: Bearer $token" -H 'Content-Type: application/json' \
    -d "{\"name\":\"demo-$(date +%Y%m%d-%H%M%S)\",\"hostname\":\"docker\"}" | field apiKey)
  set_value AGENT_API_KEY "$api_key"
fi

docker compose --profile agent up -d --build agent

echo "Panel: http://localhost:3000"
echo "Login: $(value ADMIN_EMAIL), password: ADMIN_PASSWORD in .env"
