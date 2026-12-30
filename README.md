# Remote machine monitoring system

English | [Polski](README.pl.md)

Course project for "Object-Oriented Languages. Java".

## Running

Docker with Compose is required.

```bash
docker compose up --build
```

Server health: http://localhost:8080/actuator/health

The database is available on port 5433 to avoid a conflict with a local PostgreSQL. Settings can be changed by copying `.env.example` to `.env`.

## Web panel

After `docker compose up --build` the panel is at http://localhost:3000 (the interface is in Polish). It shows machines with live readings, history charts with alert thresholds, rules and alerts. Managing them requires the ADMIN role.

For development, with the server running: `cd client && npm ci && npm run dev`.

## Demo

`./scripts/demo.sh` generates random local secrets in `.env`, creates a demo machine and starts the server, panel and agent. The admin password is stored in `.env` as `ADMIN_PASSWORD`.

## API documentation

Swagger UI is at http://localhost:8080/swagger-ui/index.html. With the demo running, `./scripts/screenshots.sh` saves screenshots of the panel and Swagger UI to `docs/screenshots/`.

## Authentication

Registration creates VIEWER accounts. To create an ADMIN account, set `ADMIN_EMAIL` and `ADMIN_PASSWORD` (at least 8 characters) in `.env`. Set `JWT_SECRET` (at least 32 bytes) to keep tokens valid across restarts.

```bash
curl -i http://localhost:8080/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"viewer@example.com","password":"secret-password"}'
curl -i http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"viewer@example.com","password":"secret-password"}'
```

## Machines and measurements

An ADMIN creates a machine and receives its agent API key once. The agent sends measurements with that key in the `X-Api-Key` header. History covers the last 24 hours by default (`from` and `to` accept ISO-8601) and returns at most 1000 newest points.

```bash
curl -i http://localhost:8080/api/v1/machines -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"name":"laptop","hostname":"laptop.local"}'
curl -i http://localhost:8080/api/v1/measurements -H "X-Api-Key: $API_KEY" \
  -H 'Content-Type: application/json' -d '{"samples":[{"metricType":"CPU","value":42.5}]}'
curl -i "http://localhost:8080/api/v1/machines/1/measurements?metric=CPU" -H "Authorization: Bearer $TOKEN"
```

## Alerts and live stream

An ADMIN defines threshold rules. An alert opens when a measurement breaks a rule and resolves when the value returns to normal or the rule changes. Only an open alert can be acknowledged. `/api/v1/stream` sends `measurement` and `alert` events (SSE) until the token expires.

```bash
curl -i http://localhost:8080/api/v1/alert-rules -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"machineId":1,"metricType":"CPU","operator":"GREATER_THAN","threshold":80,"enabled":true}'
curl -i "http://localhost:8080/api/v1/alerts?status=OPEN" -H "Authorization: Bearer $TOKEN"
curl -i -X PATCH http://localhost:8080/api/v1/alerts/1 -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"status":"ACKNOWLEDGED"}'
curl -N http://localhost:8080/api/v1/stream -H "Authorization: Bearer $TOKEN"
```

## Agent

The agent is a plain Java program that sends CPU, memory and disk usage every 5 seconds. Create a machine, put its API key in `.env` as `AGENT_API_KEY` and start:

```bash
docker compose --profile agent up --build
```

In a container the agent reports what Docker sees, not the whole computer. To monitor the host itself, run the jar with Java 25 (`mvn -pl agent -am package`):

```bash
API_KEY=... SERVER_URL=http://localhost:8080 java -jar agent/target/agent.jar
```

`INTERVAL_SECONDS` and `DISK_PATH` are optional. On macOS the directly run agent overstates memory usage, because the JVM does not count reclaimable memory as free.

## Tests

```bash
docker run --rm -v "$PWD":/build -w /build \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v "$HOME/.m2":/root/.m2 \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal \
  maven:3.9-eclipse-temurin-25 mvn -B test
```

## Structure

- `server/` – Spring Boot API
- `agent/` – monitoring agent
- `client/` – React panel
- `docs/` – specification and technical design ([English](docs/projekt-techniczny-en.md), [Polish](docs/projekt-techniczny.md))
