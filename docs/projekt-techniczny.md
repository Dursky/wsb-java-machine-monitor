# System zdalnego monitorowania parametrów maszyn

Projekt zaliczeniowy z przedmiotu „Języki obiektowe. Java”, Wariant I (REST API i warstwa kliencka).

Autor: Michał Durski. Repozytorium: https://github.com/Dursky/wsb-java-machine-monitor

## 1. Opis

Zbudowałem system, który pozwala obserwować zużycie zasobów na wielu komputerach z jednego miejsca. Napisałem agenta w Javie, który działa na monitorowanej maszynie i co kilka sekund wysyła do serwera zużycie procesora, pamięci i dysku. Serwer zapisuje pomiary, porównuje je z regułami progowymi i tworzy alerty. Do tego przygotowałem panel WWW, w którym widzę maszyny, wykresy na żywo, reguły i alerty.

## 2. Wymagania funkcjonalne

1. Użytkownik może się zarejestrować i zalogować. Przyjąłem dwie role: ADMIN i VIEWER.
2. ADMIN może dodawać, edytować i usuwać maszyny, a klucz API agenta otrzymuje tylko raz.
3. Agent przesyła pomiary CPU, pamięci i dysku uwierzytelnione kluczem API.
4. ADMIN definiuje reguły progowe (metryka, operator, próg).
5. System otwiera alert po przekroczeniu progu i zamyka go po powrocie wartości do normy.
6. Użytkownik przegląda historię pomiarów i alerty, a ADMIN może alert potwierdzić.
7. Panel odświeża dane na żywo.

## 3. Wymagania pozafunkcjonalne

1. Bezpieczeństwo: API jest bezstanowe (JWT ważny godzinę), hasła przechowuję jako skróty BCrypt, a klucze API jako skróty SHA-256.
2. Łatwość uruchomienia: całość działa w kontenerach Docker Compose.
3. Spójna obsługa błędów: jeden format (Problem Details), bez szczegółów wewnętrznych w odpowiedzi.
4. Rejestrowanie zdarzeń: logowania, alerty i błędy trafiają do logów.

## 4. Odbiorcy i korzyści biznesowe

Odbiorcy:

- administratorzy w małych i średnich firmach,
- zespoły utrzymujące serwery,
- opiekunowie pracowni komputerowych.

Korzyści biznesowe:

- wcześniejsze wykrycie braku zasobów, a przez to mniej przestojów,
- oszczędność czasu dzięki jednemu widokowi zamiast ręcznego sprawdzania każdej maszyny,
- historia pomiarów pomaga zdecydować, którą maszynę rozbudować.

## 5. Stos technologiczny

| Warstwa | Technologie |
|---|---|
| Serwer | Java 25, Spring Boot 4 (Web MVC, Data JPA, Security, Validation, Actuator), Reactor (Flux) |
| Baza danych | PostgreSQL 17, Flyway |
| Agent | Java 25, `java.net.http` |
| Klient | React 19, TypeScript, Vite, nginx |
| Testy | JUnit 5, Mockito, AssertJ, Testcontainers |
| Narzędzia | Maven, Docker Compose, springdoc-openapi (Swagger UI) |

## 6. Architektura

```mermaid
flowchart LR
    agent["Agent (Java)"] -->|"POST /measurements + X-Api-Key"| server
    browser["Przeglądarka"] --> nginx["nginx + React"]
    nginx -->|"REST + JWT"| server["Server (Spring Boot)"]
    server -->|"SSE"| nginx
    server -->|"JPA"| db[("PostgreSQL")]
```

Serwer podzieliłem na warstwy. Kontrolery przyjmują i zwracają DTO, więc encje nie wychodzą poza aplikację.

```mermaid
flowchart TB
    security["security<br/>JWT, klucz API"] --> controller
    controller["controller<br/>HTTP, DTO, walidacja"] --> service["service<br/>reguły biznesowe, transakcje"]
    service --> repository["repository<br/>Spring Data JPA"]
    repository --> model["model<br/>encje"]
    exception["exception<br/>Problem Details"] -.-> controller
```

Repozytorium: `server/` (API), `agent/` (agent), `client/` (panel), `docs/` (dokumentacja), `scripts/` (demo i zrzuty ekranu).

## 7. Baza danych

Schemat tworzy migracja Flyway `V1__init.sql`.

```mermaid
erDiagram
    machine ||--o{ measurement : ma
    machine ||--o{ alert_rule : ma
    alert_rule ||--o{ alert : wywołuje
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

| Tabela | Klucz główny | Klucze obce | Indeksy i ograniczenia |
|---|---|---|---|
| app_user | id | — | unikalny email, CHECK role |
| machine | id | — | unikalne name i api_key_hash |
| measurement | id | machine_id → machine | idx_measurement_machine_metric_time (machine_id, metric_type, recorded_at), CHECK value 0–100 |
| alert_rule | id | machine_id → machine | idx_alert_rule_machine, CHECK threshold 0–100 |
| alert | id | rule_id → alert_rule | idx_alert_status_opened, idx_alert_rule_id, uq_alert_active_per_rule |

Klucze obce mają `ON DELETE CASCADE`, więc usunięcie maszyny usuwa jej pomiary, reguły i alerty. Częściowy indeks unikalny `uq_alert_active_per_rule` pilnuje w bazie, że reguła ma najwyżej jeden niezamknięty alert.

## 8. Klasy

### Encje i typy wyliczeniowe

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

### Kontrolery, serwisy i repozytoria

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

Każda metryka ma własną klasę implementującą interfejs `MetricCollector`. Nową metrykę dodaję jako kolejną implementację i wartość w `MetricType`, a klasa `Agent` pozostaje bez zmian.

## 9. REST API

Adres bazowy to `/api/v1`. Interaktywną dokumentację (OpenAPI) udostępniam pod http://localhost:8080/swagger-ui/index.html, a opis w JSON pod `/v3/api-docs`.

| Metoda i ścieżka | Dostęp | Kody | Opis |
|---|---|---|---|
| POST /auth/register | publiczny | 201, 400, 409 | rejestracja konta VIEWER |
| POST /auth/login | publiczny | 200, 400, 401 | logowanie, zwraca token JWT |
| GET /machines | zalogowany | 200 | lista maszyn |
| POST /machines | ADMIN | 201, 400, 409 | dodanie maszyny, zwraca klucz agenta |
| GET /machines/{id} | zalogowany | 200, 404 | jedna maszyna |
| PUT /machines/{id} | ADMIN | 200, 400, 404, 409 | edycja maszyny |
| DELETE /machines/{id} | ADMIN | 204, 404 | usunięcie maszyny z danymi |
| POST /measurements | agent | 201, 400, 401 | przyjęcie pomiarów (1–10) |
| GET /machines/{id}/measurements | zalogowany | 200, 400, 404 | historia: metric, from, to |
| GET /alert-rules | zalogowany | 200 | lista reguł |
| POST /alert-rules | ADMIN | 201, 400, 404 | nowa reguła |
| PUT /alert-rules/{id} | ADMIN | 200, 400, 404 | edycja reguły |
| DELETE /alert-rules/{id} | ADMIN | 204, 404 | usunięcie reguły |
| GET /alerts | zalogowany | 200 | alerty (opcjonalnie status, maks. 200) |
| PATCH /alerts/{id} | ADMIN | 200, 400, 404, 409 | potwierdzenie alertu |
| GET /stream | zalogowany | 200 | zdarzenia na żywo (SSE) |

Zasady, których się trzymałem:

- rzeczowniki w liczbie mnogiej w ścieżkach i metody HTTP zgodne z ich znaczeniem,
- kod 201 po utworzeniu zasobu, dla maszyn i reguł z nagłówkiem `Location`, oraz 204 po usunięciu,
- 401 przy braku uwierzytelnienia, 403 przy braku uprawnień, 500 dla nieoczekiwanych błędów,
- brak sesji po stronie serwera: każde żądanie niesie token JWT albo klucz API,
- błędy w formacie `application/problem+json`.

### Przykłady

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

### Pomiar i alert

```mermaid
sequenceDiagram
    participant A as Agent
    participant S as Server
    participant D as PostgreSQL
    participant P as Panel
    A->>S: POST /api/v1/measurements (X-Api-Key)
    S->>D: blokada maszyny, zapis pomiarów
    S->>D: sprawdzenie reguł, otwarcie lub zamknięcie alertu
    S-->>A: 201 Created
    S--)P: SSE measurement, alert (po zatwierdzeniu)
    P->>S: PATCH /api/v1/alerts/{id} (JWT, ADMIN)
    S-->>P: 200 OK
```

```mermaid
stateDiagram-v2
    [*] --> OPEN : próg przekroczony
    OPEN --> ACKNOWLEDGED : ADMIN potwierdza
    OPEN --> RESOLVED : wartość w normie lub zmiana reguły
    ACKNOWLEDGED --> RESOLVED : wartość w normie lub zmiana reguły
    RESOLVED --> [*]
```

## 10. Warstwa kliencka

System ma dwóch klientów API: agenta w Javie (wysyła dane) i panel WWW (pokazuje je i nimi zarządza).

W panelu oddzieliłem logikę od widoku:

| Katalog w `client/src` | Odpowiedzialność |
|---|---|
| `api/` | żądania HTTP, typy, strumień SSE |
| `hooks/` | stan, sesja, pobieranie i odświeżanie danych |
| `logic/` | czyste funkcje: sesja, formatowanie, obliczenia wykresów |
| `components/` | wyłącznie wyświetlanie i obsługa formularzy |

Widoki: logowanie i rejestracja, lista maszyn, szczegóły maszyny z wykresami, reguły, alerty. Przyciski do zmian widzi tylko ADMIN, a serwer i tak sprawdza rolę przy każdym żądaniu.

## 11. Testy

Testy jednostkowe (serwisy i klasy agenta):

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

Testy integracyjne (cała aplikacja z prawdziwym PostgreSQL w Testcontainers):

| Klasa / Class | Testy / Tests |
|---|---|
| AuthIntegrationTest | publishesApiDocumentation, registersAndLogsIn, rejectsInvalidRequests |
| MachineIntegrationTest | managesMachineAndAcceptsMeasurements, deniesMachineCreationToViewer |
| AlertIntegrationTest | measurementOpensAndResolvesAlert, streamRequiresAuthentication |

Uruchomienie:

```bash
docker run --rm -v "$PWD":/build -w /build \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v "$HOME/.m2":/root/.m2 \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal \
  maven:3.9-eclipse-temurin-25 mvn -B test
```

## 12. Konwencje nazewnicze i formatowanie

- Java: klasy `PascalCase`, metody i pola `camelCase`, stałe `UPPER_SNAKE_CASE`, pakiety małymi literami, wcięcia 4 spacje.
- Nazwy klas mówią o warstwie: `*Controller`, `*Service`, `*Repository`, `*Request`, `*Response`, `*Exception`, `*Test`.
- Baza danych: `snake_case`, indeksy z przedrostkami `idx_` i `uq_`.
- TypeScript: komponenty `PascalCase`, hooki z przedrostkiem `use`, wcięcia 2 spacje.
- Kod i nazwy piszę po angielsku, interfejs panelu po polsku.

## 13. Uruchomienie i scenariusz demonstracji

```bash
./scripts/demo.sh
```

Skrypt generuje lokalne sekrety w `.env`, zakłada konto ADMIN i maszynę demonstracyjną oraz uruchamia bazę, serwer, panel i agenta. Panel działa pod http://localhost:3000.

1. Loguję się jako `ADMIN_EMAIL` z hasłem `ADMIN_PASSWORD` z pliku `.env`.
2. Na liście maszyn pokazuję bieżące odczyty z agenta.
3. W szczegółach maszyny pokazuję wykresy odświeżane na żywo.
4. Dodaję regułę „Pamięć powyżej 10%” i czekam na alert.
5. Potwierdzam alert, a potem podnoszę próg, co zamyka alert.
6. Rejestruję konto VIEWER i pokazuję, że nie może niczego zmieniać.
7. Otwieram Swagger UI, migrację bazy i testy.

## 14. Zrzuty ekranu

Powstają ze skryptu `./scripts/screenshots.sh` uruchomionego na działającej aplikacji.

### Logowanie

![Logowanie](screenshots/01-login.png)

### Lista maszyn

![Lista maszyn](screenshots/02-machines.png)

### Szczegóły maszyny z wykresami

![Szczegóły maszyny z wykresami](screenshots/03-machine.png)

### Reguły alertów

![Reguły alertów](screenshots/04-rules.png)

### Alerty

![Alerty](screenshots/05-alerts.png)

### Dokumentacja API w Swagger UI

![Dokumentacja API w Swagger UI](screenshots/06-api.png)

## 15. Rozważane podejścia i zakres

| Podejście | Za i przeciw |
|---|---|
| Monitoring maszyn (wybrane) | dobrze pokazuje programowanie obiektowe i dane na żywo; wymaga dodatkowego agenta |
| Rejestracja do lekarza | prosta i przewidywalna, ale bardzo typowa |
| Sklep internetowy | dużo ekranów i pracy przy tej samej punktacji |

Świadomie pominąłem powiadomienia e-mail i SMS, aplikację mobilną, archiwizację starych pomiarów i pełne przejście na WebFlux.

## 16. Zgodność z kryteriami oceny

| Kryterium | Punkty | Gdzie to pokazuję |
|---|---|---|
| Specyfikacja | 10 | rozdziały 1–4 |
| Dokumentacja techniczna | 10 | rozdziały 5 (stos), 7 (baza), 8 (klasy) |
| REST API | 20 | rozdział 9, Swagger UI, [kontrolery](../server/src/main/java/pl/durski/monitor/controller) |
| Baza danych | 10 | rozdział 7, [migracja](../server/src/main/resources/db/migration/V1__init.sql) |
| Warstwa kliencka | 10 | rozdział 10, [client/src](../client/src), [agent](../agent/src) |
| Testy jednostkowe | 10 | rozdział 11, katalogi `src/test` |
| Konwencje nazewnicze i formatowanie | 10 | rozdział 12 |
| Demonstracja | 10 | rozdziały 13 i 14 |
