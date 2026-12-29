# System zdalnego monitorowania parametrów maszyn

Projekt zaliczeniowy z przedmiotu „Języki obiektowe. Java”.

## Uruchomienie

Wymagany jest Docker z Compose.

```bash
docker compose up --build
```

Stan serwera: http://localhost:8080/actuator/health

Ustawienia bazy można zmienić, kopiując `.env.example` do `.env`.

## Struktura

- `server/` – API w Spring Boot
- `docs/` – specyfikacja i projekt techniczny
