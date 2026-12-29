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

## Structure

- `server/` – Spring Boot API
- `docs/` – specification and technical design ([English](docs/projekt-techniczny-en.md), [Polish](docs/projekt-techniczny.md))
