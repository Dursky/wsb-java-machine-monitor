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

## Struktura

- `server/` – API w Spring Boot
- `docs/` – specyfikacja i projekt techniczny ([po polsku](docs/projekt-techniczny.md), [po angielsku](docs/projekt-techniczny-en.md))
