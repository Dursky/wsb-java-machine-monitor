# Remote machine monitoring system

Course project for "Object-Oriented Languages. Java", Variant I (REST API and client layer).

Author: Michał Durski. Repository: https://github.com/Dursky/wsb-java-machine-monitor

## 1. Overview

I built a system for watching resource usage on many computers from one place. I wrote a Java agent that runs on the monitored machine and sends CPU, memory and disk usage to the server every few seconds. The server stores the measurements, checks them against threshold rules and creates alerts. I also made a web panel that shows machines, live charts, rules and alerts.

## 2. Functional requirements

1. A user can register and sign in. I defined two roles: ADMIN and VIEWER.
2. An ADMIN can add, edit and delete machines, and receives the agent API key only once.
3. The agent sends CPU, memory and disk measurements authenticated with the API key.
4. An ADMIN defines threshold rules (metric, operator, threshold).
5. The system opens an alert when a threshold is exceeded and closes it when the value returns to normal.
6. A user browses measurement history and alerts, and an ADMIN can acknowledge an alert.
7. The panel refreshes data live.

## 3. Non-functional requirements

1. Security: the API is stateless (JWT valid for one hour), I store passwords as BCrypt hashes and API keys as SHA-256 hashes.
2. Easy start-up: everything runs in Docker Compose containers.
3. Consistent error handling: one format (Problem Details), with no internal details in responses.
4. Event logging: sign-ins, alerts and errors are written to the logs.

## 4. Audience and business benefits

Audience:

- administrators in small and medium companies,
- teams that maintain servers,
- people who look after computer labs.

Business benefits:

- resource shortages are noticed earlier, so there is less downtime,
- one view saves the time of checking each machine by hand,
- measurement history helps decide which machine to upgrade.

## 5. Technology stack

| Layer | Technologies |
|---|---|
| Server | Java 25, Spring Boot 4 (Web MVC, Data JPA, Security, Validation, Actuator), Reactor (Flux) |
| Database | PostgreSQL 17, Flyway |
| Agent | Java 25, `java.net.http` |
| Client | React 19, TypeScript, Vite, nginx |
| Tests | JUnit 5, Mockito, AssertJ, Testcontainers |
| Tools | Maven, Docker Compose, springdoc-openapi (Swagger UI) |

## 6. Architecture

```mermaid
flowchart LR
    agent["Agent (Java)"] -->|"POST /measurements + X-Api-Key"| server
    browser["Browser"] --> nginx["nginx + React"]
    nginx -->|"REST + JWT"| server["Server (Spring Boot)"]
    server -->|"SSE"| nginx
    server -->|"JPA"| db[("PostgreSQL")]
```

I split the server into layers. Controllers accept and return DTOs, so entities never leave the application.

```mermaid
flowchart TB
    security["security<br/>JWT, API key"] --> controller
    controller["controller<br/>HTTP, DTO, validation"] --> service["service<br/>business rules, transactions"]
    service --> repository["repository<br/>Spring Data JPA"]
    repository --> model["model<br/>entities"]
    exception["exception<br/>Problem Details"] -.-> controller
```

Repository: `server/` (API), `agent/` (agent), `client/` (panel), `docs/` (documentation), `scripts/` (demo and screenshots).

## 7. Database

The Flyway migration `V1__init.sql` creates the schema.

```mermaid
erDiagram
    machine ||--o{ measurement : has
    machine ||--o{ alert_rule : has
    alert_rule ||--o{ alert : raises
    app_user {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar role
    }
    machine {
        bigint id PK
        varchar name UK
        varchar hostname
        varchar api_key_hash UK
        timestamptz last_seen_at
    }
    measurement {
        bigint id PK
        bigint machine_id FK
        varchar metric_type
        double value
        timestamptz recorded_at
    }
    alert_rule {
        bigint id PK
        bigint machine_id FK
        varchar metric_type
        varchar operator
        double threshold
        boolean enabled
    }
    alert {
        bigint id PK
        bigint rule_id FK
        varchar status
        double value
        timestamptz opened_at
        timestamptz acknowledged_at
        timestamptz resolved_at
    }
```

| Table | Primary key | Foreign keys | Indexes and constraints |
|---|---|---|---|
| app_user | id | — | unique email, CHECK role |
| machine | id | — | unique name and api_key_hash |
| measurement | id | machine_id → machine | idx_measurement_machine_metric_time (machine_id, metric_type, recorded_at), CHECK value 0–100 |
| alert_rule | id | machine_id → machine | idx_alert_rule_machine, CHECK threshold 0–100 |
| alert | id | rule_id → alert_rule | idx_alert_status_opened, idx_alert_rule_id, uq_alert_active_per_rule |

Foreign keys use `ON DELETE CASCADE`, so deleting a machine removes its measurements, rules and alerts. The partial unique index `uq_alert_active_per_rule` makes the database guarantee at most one unresolved alert per rule.

## 8. Classes

### Entities and enumerations

```mermaid
classDiagram
    class User {
        -Long id
        -String email
        -String passwordHash
        -Role role
    }
    class Machine {
        -Long id
        -String name
        -String hostname
        -String apiKeyHash
        -Instant lastSeenAt
        +update(name, hostname)
        +markSeen(time)
    }
    class Measurement {
        -Long id
        -MetricType metricType
        -double value
        -Instant recordedAt
    }
    class AlertRule {
        -Long id
        -MetricType metricType
        -ComparisonOperator operator
        -double threshold
        -boolean enabled
        +update() boolean
        +isBreachedBy(value) boolean
    }
    class Alert {
        -Long id
        -AlertStatus status
        -double value
        -Instant openedAt
        +acknowledge(time)
        +resolve(time)
    }
    class Role {
        <<enumeration>>
        ADMIN
        VIEWER
    }
    class MetricType {
        <<enumeration>>
        CPU
        MEMORY
        DISK
    }
    class ComparisonOperator {
        <<enumeration>>
        GREATER_THAN
        LESS_THAN
        +matches(value, threshold) boolean
    }
    class AlertStatus {
        <<enumeration>>
        OPEN
        ACKNOWLEDGED
        RESOLVED
    }
    User --> Role
    Measurement "*" --> "1" Machine
    AlertRule "*" --> "1" Machine
    Alert "*" --> "1" AlertRule
    Measurement --> MetricType
    AlertRule --> MetricType
    AlertRule --> ComparisonOperator
    Alert --> AlertStatus
```

### Controllers, services and repositories

```mermaid
classDiagram
    AuthController --> AuthService
    AuthService --> TokenService
    AuthService --> UserRepository
    MachineController --> MachineService
    MachineService --> ApiKeyService
    MachineService --> MachineRepository
    MeasurementController --> MeasurementService
    MeasurementService --> MeasurementRepository
    MeasurementService --> AlertService
    AlertRuleController --> AlertRuleService
    AlertRuleService --> AlertRuleRepository
    AlertRuleService --> AlertService
    AlertController --> AlertService
    AlertService --> AlertRepository
    StreamController --> LiveStreamService
```

### Agent

```mermaid
classDiagram
    class MetricCollector {
        <<interface>>
        +type() MetricType
        +collect() OptionalDouble
    }
    MetricCollector <|.. CpuCollector
    MetricCollector <|.. MemoryCollector
    MetricCollector <|.. DiskCollector
    class Agent {
        +report()
    }
    class ServerClient {
        +send(samples)
    }
    class AgentConfig {
        <<record>>
        URI serverUrl
        String apiKey
        Duration interval
        Path diskPath
    }
    class Sample {
        <<record>>
        MetricType metricType
        double value
    }
    AgentApplication --> AgentConfig
    AgentApplication --> Agent
    Agent o-- MetricCollector
    Agent --> ServerClient
    ServerClient ..> Sample
```

Each metric has its own class implementing the `MetricCollector` interface. A new metric is another implementation and a `MetricType` value, and the `Agent` class stays unchanged.

## 9. REST API

The base path is `/api/v1`. Interactive OpenAPI documentation is at http://localhost:8080/swagger-ui/index.html and the JSON description at `/v3/api-docs`.

| Method and path | Access | Codes | Description |
|---|---|---|---|
| POST /auth/register | public | 201, 400, 409 | register a VIEWER account |
| POST /auth/login | public | 200, 400, 401 | sign in, returns a JWT |
| GET /machines | signed in | 200 | list machines |
| POST /machines | ADMIN | 201, 400, 409 | add a machine, returns the agent key |
| GET /machines/{id} | signed in | 200, 404 | one machine |
| PUT /machines/{id} | ADMIN | 200, 400, 404, 409 | edit a machine |
| DELETE /machines/{id} | ADMIN | 204, 404 | delete a machine and its data |
| POST /measurements | agent | 201, 400, 401 | accept samples (1–10) |
| GET /machines/{id}/measurements | signed in | 200, 400, 404 | history: metric, from, to |
| GET /alert-rules | signed in | 200 | list rules |
| POST /alert-rules | ADMIN | 201, 400, 404 | new rule |
| PUT /alert-rules/{id} | ADMIN | 200, 400, 404 | edit a rule |
| DELETE /alert-rules/{id} | ADMIN | 204, 404 | delete a rule |
| GET /alerts | signed in | 200 | alerts (optional status, max 200) |
| PATCH /alerts/{id} | ADMIN | 200, 400, 404, 409 | acknowledge an alert |
| GET /stream | signed in | 200 | live events (SSE) |

Rules I followed:

- plural nouns in paths and HTTP methods used according to their meaning,
- 201 after creating a resource, with a `Location` header for machines and rules, and 204 after deleting,
- 401 without authentication, 403 without permission, 500 for unexpected errors,
- no server-side session: every request carries a JWT or an API key,
- errors as `application/problem+json`.

### Examples

```http
POST /api/v1/auth/login
Content-Type: application/json

{"email":"viewer@example.com","password":"secret-password"}
```

```json
{"accessToken":"eyJhbGciOiJIUzI1NiJ9...","tokenType":"Bearer","expiresIn":3600}
```

```http
POST /api/v1/machines
Authorization: Bearer <token>
Content-Type: application/json

{"name":"laptop","hostname":"laptop.local"}
```

```json
{"machine":{"id":1,"name":"laptop","hostname":"laptop.local","lastSeenAt":null},"apiKey":"<shown once>"}
```

```http
POST /api/v1/measurements
X-Api-Key: <agent key>
Content-Type: application/json

{"samples":[{"metricType":"CPU","value":42.5},{"metricType":"MEMORY","value":63.1}]}
```

```http
HTTP/1.1 400 Bad Request
Content-Type: application/problem+json

{"title":"Bad Request","status":400,"detail":"Request validation failed","errors":{"email":"must be a well-formed email address"}}
```

### Measurement and alert

```mermaid
sequenceDiagram
    participant A as Agent
    participant S as Server
    participant D as PostgreSQL
    participant P as Panel
    A->>S: POST /api/v1/measurements (X-Api-Key)
    S->>D: lock machine row, save measurements
    S->>D: check rules, open or resolve alerts
    S-->>A: 201 Created
    S--)P: SSE measurement, alert (after commit)
    P->>S: PATCH /api/v1/alerts/{id} (JWT, ADMIN)
    S-->>P: 200 OK
```

```mermaid
stateDiagram-v2
    [*] --> OPEN : threshold broken
    OPEN --> ACKNOWLEDGED : ADMIN acknowledges
    OPEN --> RESOLVED : value normal or rule changed
    ACKNOWLEDGED --> RESOLVED : value normal or rule changed
    RESOLVED --> [*]
```

## 10. Client layer

The API has two clients: the Java agent (sends data) and the web panel (shows and manages it).

In the panel I separated logic from the view:

| Directory in `client/src` | Responsibility |
|---|---|
| `api/` | HTTP requests, types, SSE stream |
| `hooks/` | state, session, loading and refreshing data |
| `logic/` | pure functions: session, formatting, chart calculations |
| `components/` | display and form handling only |

Views: sign-in and registration, machine list, machine details with charts, rules, alerts. Only an ADMIN sees the buttons that change data, and the server checks the role on every request anyway.

## 11. Tests

Unit tests (services and agent classes):

| Klasa / Class | Testy / Tests |
|---|---|
| AuthServiceTest | registerStoresViewerWithHashedPassword, registerRejectsUsedEmail, loginRejectsWrongPassword |
| AlertServiceTest | opensAlertWhenThresholdIsExceeded, resolvesAlertWhenValueReturnsToNormal, doesNotOpenSecondAlertForSameRule |
| MachineServiceTest | createRejectsUsedName |
| ApiKeyServiceTest | verifiesApiKeyByItsHash |
| LiveStreamServiceTest | deliversPublishedEventsToSubscribers |
| AgentConfigTest (agent) | usesDefaults, requiresApiKey |
| MemoryCollectorTest (agent) | calculatesUsageFromAvailableMemory |
| ServerClientTest (agent) | sendsSamplesWithApiKey, failsWhenServerRejectsRequest |

Integration tests (the whole application with a real PostgreSQL in Testcontainers):

| Klasa / Class | Testy / Tests |
|---|---|
| AuthIntegrationTest | publishesApiDocumentation, registersAndLogsIn, rejectsInvalidRequests |
| MachineIntegrationTest | managesMachineAndAcceptsMeasurements, deniesMachineCreationToViewer |
| AlertIntegrationTest | measurementOpensAndResolvesAlert, streamRequiresAuthentication |

Running them:

```bash
docker run --rm -v "$PWD":/build -w /build \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v "$HOME/.m2":/root/.m2 \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal \
  maven:3.9-eclipse-temurin-25 mvn -B test
```

## 12. Naming conventions and formatting

- Java: `PascalCase` classes, `camelCase` methods and fields, `UPPER_SNAKE_CASE` constants, lowercase packages, 4-space indentation.
- Class names show the layer: `*Controller`, `*Service`, `*Repository`, `*Request`, `*Response`, `*Exception`, `*Test`.
- Database: `snake_case`, indexes prefixed `idx_` and `uq_`.
- TypeScript: `PascalCase` components, hooks prefixed `use`, 2-space indentation.
- I write code and names in English; the panel interface is in Polish.

## 13. Running and demonstration scenario

```bash
./scripts/demo.sh
```

The script generates local secrets in `.env`, creates the ADMIN account and a demo machine, and starts the database, server, panel and agent. The panel is at http://localhost:3000.

1. I sign in as `ADMIN_EMAIL` with `ADMIN_PASSWORD` from `.env`.
2. On the machine list I show live readings from the agent.
3. In the machine details I show the charts refreshing live.
4. I add a "memory above 10%" rule and wait for the alert.
5. I acknowledge the alert, then raise the threshold, which closes it.
6. I register a VIEWER account and show that it cannot change anything.
7. I open Swagger UI, the database migration and the tests.

## 14. Screenshots

The script `./scripts/screenshots.sh` takes them from the running application.

### Sign in

![Sign in](screenshots/01-login.png)

### Machine list

![Machine list](screenshots/02-machines.png)

### Machine details with charts

![Machine details with charts](screenshots/03-machine.png)

### Alert rules

![Alert rules](screenshots/04-rules.png)

### Alerts

![Alerts](screenshots/05-alerts.png)

### API documentation in Swagger UI

![API documentation in Swagger UI](screenshots/06-api.png)

## 15. Considered approaches and scope

| Approach | Pros and cons |
|---|---|
| Machine monitoring (chosen) | shows object-oriented design and live data well; needs an extra agent |
| Doctor appointments | simple and predictable, but very common |
| Online shop | many screens and more work for the same points |

I deliberately left out e-mail and SMS notifications, a mobile app, archiving of old measurements and a full move to WebFlux.

## 16. Mapping to the grading criteria

| Criterion | Points | Where I show it |
|---|---|---|
| Specification | 10 | sections 1–4 |
| Technical documentation | 10 | sections 5 (stack), 7 (database), 8 (classes) |
| REST API | 20 | section 9, Swagger UI, [controllers](../server/src/main/java/pl/durski/monitor/controller) |
| Database | 10 | section 7, [migration](../server/src/main/resources/db/migration/V1__init.sql) |
| Client layer | 10 | section 10, [client/src](../client/src), [agent](../agent/src) |
| Unit tests | 10 | section 11, `src/test` directories |
| Naming conventions and formatting | 10 | section 12 |
| Demonstration | 10 | sections 13 and 14 |
