# System zdalnego monitorowania parametrów maszyn

Projekt zaliczeniowy z przedmiotu „Języki obiektowe. Java”, Wariant I (REST API i warstwa kliencka).

## 1. Opis

Agent napisany w Javie działa na monitorowanym komputerze i cyklicznie wysyła do serwera zużycie procesora, pamięci i dysku. Serwer zapisuje pomiary, porównuje je z regułami progowymi i tworzy alerty. Panel WWW pokazuje maszyny, wykresy na żywo, reguły i alerty.

## 2. Wymagania funkcjonalne

1. Użytkownik może się zarejestrować i zalogować. Role: ADMIN i VIEWER.
2. ADMIN może dodawać, edytować i usuwać maszyny oraz otrzymuje jednorazowo klucz API agenta.
3. Agent przesyła pomiary CPU, pamięci i dysku uwierzytelnione kluczem API.
4. ADMIN definiuje reguły progowe (metryka, operator, próg).
5. System otwiera alert po przekroczeniu progu i zamyka go po powrocie wartości do normy.
6. Użytkownik przegląda historię pomiarów i alerty, a ADMIN może alert potwierdzić.
7. Panel odświeża dane na żywo.

## 3. Wymagania pozafunkcjonalne

1. API jest bezstanowe (JWT), hasła i klucze API są przechowywane jako skróty.
2. Całość uruchamia się jednym poleceniem `docker compose up`.
3. Błędy są zwracane w jednym formacie (Problem Details), bez szczegółów wewnętrznych.
4. Zdarzenia (logowania, alerty, błędy) są rejestrowane w logach.

## 4. Odbiorcy i korzyści

Odbiorcy: administratorzy w małych i średnich firmach, zespoły utrzymujące serwery lub komputery pracowni.

Korzyści: wcześniejsze wykrycie braku zasobów i mniej przestojów; jeden widok zamiast ręcznego sprawdzania każdej maszyny.

## 5. Stos technologiczny

Java 25, Spring Boot 4 (Web MVC, Data JPA, Security, Validation), PostgreSQL, Flyway, Maven, JUnit 5, Mockito, Testcontainers, React z TypeScriptem, Docker Compose, OpenAPI/Swagger.

## 6. Struktura repozytorium

```
server/   aplikacja Spring Boot
agent/    agent w czystej Javie
client/   panel React
docs/     specyfikacja, diagramy, API
```

Warstwy serwera: kontroler, serwis, repozytorium. Kontrolery przyjmują i zwracają DTO, nie encje.

## 7. Baza danych

| Tabela | Klucze i pola | Indeksy |
|---|---|---|
| app_user | PK id, email, password_hash, role | unikalny email |
| machine | PK id, name, hostname, api_key_hash, last_seen_at | unikalne name, api_key_hash |
| measurement | PK id, FK machine_id, metric_type, value, recorded_at | (machine_id, metric_type, recorded_at) |
| alert_rule | PK id, FK machine_id, metric_type, operator, threshold, enabled | machine_id |
| alert | PK id, FK rule_id, status, value, opened_at, acknowledged_at, resolved_at | (status, opened_at), rule_id |

Usunięcie maszyny usuwa jej pomiary, reguły i alerty.

## 8. Klasy

- Encje: `User`, `Machine`, `Measurement`, `AlertRule`, `Alert`.
- Serwisy: `AuthService`, `MachineService`, `MeasurementService`, `AlertRuleService`, `AlertService`, `LiveStreamService`.
- Agent: interfejs `MetricCollector` z implementacjami `CpuCollector`, `MemoryCollector`, `DiskCollector` oraz `ServerClient`.

## 9. API REST (`/api/v1`)

| Metoda i ścieżka | Dostęp | Odpowiedź |
|---|---|---|
| POST /auth/register | publiczny | 201, 400, 409 |
| POST /auth/login | publiczny | 200, 400, 401 |
| GET /machines | zalogowany | 200 |
| POST /machines | ADMIN | 201, 400, 409 |
| GET /machines/{id} | zalogowany | 200, 404 |
| PUT /machines/{id} | ADMIN | 200, 400, 404, 409 |
| DELETE /machines/{id} | ADMIN | 204, 404 |
| POST /measurements | agent | 201, 400, 401 |
| GET /machines/{id}/measurements | zalogowany | 200, 400, 404 |
| GET /alert-rules | zalogowany | 200 |
| POST /alert-rules | ADMIN | 201, 400, 404 |
| PUT /alert-rules/{id} | ADMIN | 200, 400, 404 |
| DELETE /alert-rules/{id} | ADMIN | 204, 404 |
| GET /alerts | zalogowany | 200 |
| PATCH /alerts/{id} | ADMIN | 200, 400, 404, 409 |
| GET /stream | zalogowany | strumień SSE (`Flux`) |

Żądania bez uprawnień kończą się kodem 401 lub 403, a nieoczekiwane błędy kodem 500. Pierwsze konto ADMIN powstaje przy starcie z danych w zmiennych środowiskowych; rejestracja tworzy konta VIEWER.

## 10. Panel WWW

Widoki: logowanie, lista maszyn, szczegóły maszyny z wykresami, reguły, alerty. Komunikacja z API i logika są w osobnych modułach i hookach, komponenty odpowiadają za wyświetlanie.

## 11. Testy

- Jednostkowe: otwarcie alertu, zamknięcie alertu, brak duplikatu otwartego alertu, odrzucenie zduplikowanej nazwy maszyny, weryfikacja klucza API.
- Integracyjne: rejestracja i logowanie, przyjęcie pomiaru tworzące alert, odmowa dostępu dla roli VIEWER.

## 12. Rozważane podejścia

| Podejście | Za i przeciw |
|---|---|
| Monitoring maszyn (wybrane) | dobrze pokazuje programowanie obiektowe i dane na żywo; wymaga dodatkowego agenta |
| Rejestracja do lekarza | prosta i przewidywalna, ale bardzo typowa |
| Sklep internetowy | dużo ekranów i pracy przy tej samej punktacji |

## 13. Poza zakresem

Powiadomienia e-mail i SMS, aplikacja mobilna, agregacja i archiwizacja starych pomiarów, pełne przejście na WebFlux.

Kod i nazwy są po angielsku, dokumentacja po angielsku i po polsku.
