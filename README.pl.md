# System zdalnego monitorowania parametrów maszyn

[English](README.md) | Polski

Projekt zaliczeniowy z przedmiotu „Języki obiektowe. Java”.

## Uruchomienie

Wymagany jest Docker z Compose.

```bash
docker compose up --build
```

Stan serwera: http://localhost:8080/actuator/health

Baza jest dostępna na porcie 5433, aby nie kolidować z lokalnym PostgreSQL. Ustawienia można zmienić, kopiując `.env.example` do `.env`.

## Panel WWW

Po `docker compose up --build` panel działa pod http://localhost:3000. Pokazuje maszyny z odczytami na żywo, wykresy historii z progami alertów, reguły i alerty. Zarządzanie nimi wymaga roli ADMIN.

Do rozwoju, przy działającym serwerze: `cd client && npm ci && npm run dev`.

## Demo

`./scripts/demo.sh` losuje lokalne sekrety w `.env`, tworzy maszynę demonstracyjną i uruchamia serwer, panel oraz agenta. Hasło administratora jest w `.env` jako `ADMIN_PASSWORD`.

## Dokumentacja API

Swagger UI jest pod adresem http://localhost:8080/swagger-ui/index.html. Przy uruchomionym demo `./scripts/screenshots.sh` zapisuje zrzuty panelu i Swagger UI w `docs/screenshots/`.

## Uwierzytelnianie

Rejestracja tworzy konta VIEWER. Aby utworzyć konto ADMIN, ustaw w `.env` zmienne `ADMIN_EMAIL` i `ADMIN_PASSWORD` (co najmniej 8 znaków). Ustaw `JWT_SECRET` (co najmniej 32 bajty), aby tokeny działały po restarcie.

```bash
curl -i http://localhost:8080/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"viewer@example.com","password":"secret-password"}'
curl -i http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"viewer@example.com","password":"secret-password"}'
```

## Maszyny i pomiary

ADMIN tworzy maszynę i jednorazowo dostaje klucz API agenta. Agent wysyła pomiary z tym kluczem w nagłówku `X-Api-Key`. Historia obejmuje domyślnie ostatnie 24 godziny (`from` i `to` w formacie ISO-8601) i zwraca najwyżej 1000 najnowszych punktów.

```bash
curl -i http://localhost:8080/api/v1/machines -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"name":"laptop","hostname":"laptop.local"}'
curl -i http://localhost:8080/api/v1/measurements -H "X-Api-Key: $API_KEY" \
  -H 'Content-Type: application/json' -d '{"samples":[{"metricType":"CPU","value":42.5}]}'
curl -i "http://localhost:8080/api/v1/machines/1/measurements?metric=CPU" -H "Authorization: Bearer $TOKEN"
```

## Alerty i strumień na żywo

ADMIN definiuje reguły progowe. Alert otwiera się, gdy pomiar łamie regułę, a zamyka, gdy wartość wraca do normy albo reguła się zmienia. Potwierdzić można tylko otwarty alert. `/api/v1/stream` wysyła zdarzenia `measurement` i `alert` (SSE) do czasu wygaśnięcia tokenu.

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

Agent to program w czystej Javie, który co 5 sekund wysyła zużycie procesora, pamięci i dysku. Utwórz maszynę, wpisz jej klucz API w `.env` jako `AGENT_API_KEY` i uruchom:

```bash
docker compose --profile agent up --build
```

W kontenerze agent raportuje to, co widzi Docker, a nie cały komputer. Aby monitorować sam komputer, uruchom plik jar w Javie 25 (`mvn -pl agent -am package`):

```bash
API_KEY=... SERVER_URL=http://localhost:8080 java -jar agent/target/agent.jar
```

`INTERVAL_SECONDS` i `DISK_PATH` są opcjonalne. Na macOS agent uruchomiony bezpośrednio zawyża zużycie pamięci, bo JVM nie liczy pamięci możliwej do odzyskania jako wolnej.

## Testy

```bash
docker run --rm -v "$PWD":/build -w /build \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v "$HOME/.m2":/root/.m2 \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal \
  maven:3.9-eclipse-temurin-25 mvn -B test
```

## Struktura

- `server/` – API w Spring Boot
- `agent/` – agent monitorujący
- `client/` – panel w React
- `docs/` – specyfikacja i projekt techniczny ([po polsku](docs/projekt-techniczny.md), [po angielsku](docs/projekt-techniczny-en.md))
