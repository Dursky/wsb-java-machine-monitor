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

## Uwierzytelnianie

Rejestracja tworzy konta VIEWER. Aby utworzyć konto ADMIN, ustaw w `.env` zmienne `ADMIN_EMAIL` i `ADMIN_PASSWORD` (co najmniej 8 znaków). Ustaw `JWT_SECRET` (co najmniej 32 bajty), aby tokeny działały po restarcie.

```bash
curl -i http://localhost:8080/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"viewer@example.com","password":"secret-password"}'
curl -i http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"viewer@example.com","password":"secret-password"}'
```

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
- `docs/` – specyfikacja i projekt techniczny ([po polsku](docs/projekt-techniczny.md), [po angielsku](docs/projekt-techniczny-en.md))
