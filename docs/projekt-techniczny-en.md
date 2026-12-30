# Remote machine monitoring system

Course project for "Object-Oriented Languages. Java", Variant I (REST API and client layer).

## 1. Overview

An agent written in Java runs on the monitored computer and periodically sends CPU, memory and disk usage to the server. The server stores the measurements, checks them against threshold rules and creates alerts. A web panel shows machines, live charts, rules and alerts.

## 2. Functional requirements

1. A user can register and log in. Roles: ADMIN and VIEWER.
2. An ADMIN can add, edit and delete machines, and receives the agent API key once.
3. The agent sends CPU, memory and disk measurements authenticated with the API key.
4. An ADMIN defines threshold rules (metric, operator, threshold).
5. The system opens an alert when a threshold is exceeded and closes it when the value returns to normal.
6. A user browses measurement history and alerts, and an ADMIN can acknowledge an alert.
7. The panel refreshes data live.

## 3. Non-functional requirements

1. The API is stateless (JWT); passwords and API keys are stored as hashes.
2. The whole system starts with a single `docker compose up` command.
3. Errors are returned in one format (Problem Details), without internal details.
4. Events (logins, alerts, errors) are written to logs.

## 4. Target users and benefits

Target users: administrators in small and medium companies, teams maintaining servers or lab computers.

Benefits: resource shortages are detected earlier, which means less downtime; one view replaces checking every machine by hand.

## 5. Technology stack

Java 25, Spring Boot 4 (Web MVC, Data JPA, Security, Validation), PostgreSQL, Flyway, Maven, JUnit 5, Mockito, Testcontainers, React with TypeScript, Docker Compose, OpenAPI/Swagger.

## 6. Repository structure

```
server/   Spring Boot application
agent/    agent in plain Java
client/   React panel
docs/     specification, diagrams, API
```

Server layers: controller, service, repository. Controllers accept and return DTOs, not entities.

## 7. Database

| Table | Keys and columns | Indexes |
|---|---|---|
| app_user | PK id, email, password_hash, role | unique email |
| machine | PK id, name, hostname, api_key_hash, last_seen_at | unique name, api_key_hash |
| measurement | PK id, FK machine_id, metric_type, value, recorded_at | (machine_id, metric_type, recorded_at) |
| alert_rule | PK id, FK machine_id, metric_type, operator, threshold, enabled | machine_id |
| alert | PK id, FK rule_id, status, value, opened_at, acknowledged_at, resolved_at | (status, opened_at), rule_id, one active alert per rule |

Deleting a machine deletes its measurements, rules and alerts.

## 8. Classes

- Entities: `User`, `Machine`, `Measurement`, `AlertRule`, `Alert`.
- Services: `AuthService`, `MachineService`, `MeasurementService`, `AlertRuleService`, `AlertService`, `LiveStreamService`.
- Agent: the `MetricCollector` interface implemented by `CpuCollector`, `MemoryCollector` and `DiskCollector`, plus `ServerClient`.

## 9. REST API (`/api/v1`)

| Method and path | Access | Response |
|---|---|---|
| POST /auth/register | public | 201, 400, 409 |
| POST /auth/login | public | 200, 400, 401 |
| GET /machines | authenticated | 200 |
| POST /machines | ADMIN | 201, 400, 409 |
| GET /machines/{id} | authenticated | 200, 404 |
| PUT /machines/{id} | ADMIN | 200, 400, 404, 409 |
| DELETE /machines/{id} | ADMIN | 204, 404 |
| POST /measurements | agent | 201, 400, 401 |
| GET /machines/{id}/measurements | authenticated | 200, 400, 404 |
| GET /alert-rules | authenticated | 200 |
| POST /alert-rules | ADMIN | 201, 400, 404 |
| PUT /alert-rules/{id} | ADMIN | 200, 400, 404 |
| DELETE /alert-rules/{id} | ADMIN | 204, 404 |
| GET /alerts | authenticated | 200 |
| PATCH /alerts/{id} | ADMIN | 200, 400, 404, 409 |
| GET /stream | authenticated | SSE stream (`Flux`) |

Requests without permission end with 401 or 403, and unexpected errors with 500. The first ADMIN account is created at startup from environment variables; registration creates VIEWER accounts.

## 10. Web panel

Views: login, machine list, machine details with charts, rules, alerts. API communication and logic live in separate modules and hooks; components are responsible for display.

## 11. Tests

- Unit: opening an alert, closing an alert, no duplicate open alert, rejecting a duplicate machine name, API key verification.
- Integration: registration and login, accepting a measurement that creates an alert, denying access to the VIEWER role.

## 12. Approaches considered

| Approach | Pros and cons |
|---|---|
| Machine monitoring (chosen) | shows object-oriented programming and live data well; needs an additional agent |
| Doctor appointment booking | simple and predictable, but very common |
| Online shop | many screens and much work for the same score |

## 13. Out of scope

E-mail and SMS notifications, a mobile app, aggregation and archiving of old measurements, a full move to WebFlux.

Code and names are in English; documentation is in English and Polish.
