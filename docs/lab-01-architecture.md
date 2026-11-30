# ЛР1 · Крок 03 — Bounded Contexts та потік MatchSubmitted

## Bounded Contexts

| Контекст | Сервіс | Відповідальність | Дані |
|---|---|---|---|
| **Tactical Draft** | `roster-service` :8080 | Склад команди (Roster): вибір агентів, ролі CAPTAIN/PLAYER, машина станів DRAFT → LOCKED → ARCHIVED, HATEOAS `_links` | `roster_db` |
| **Match History** | `match-analytics-service` :8081 | Фіксація результату матчу та історія гравця; оркеструє виклики інших контекстів | `analytics_db` |
| **Rating** | `rank-calculator-service` :8082 | Чиста доменна логіка: розрахунок зміни рейтингу (DeltaRR) і статусу рангу | stateless (без БД) |

Межі проведено за бізнес-можливостями: кожен контекст має власну мову («слот», «агент», «Lock-In» лише в Draft; «DeltaRR», «tier» лише в Rating) і власну БД (Database per Service). Взаємодія — тільки через REST API.

## Sequence Diagram: подача результату матчу (MatchSubmitted)

```mermaid
sequenceDiagram
    autonumber
    actor U as Гравець (Captain)
    participant FE as Frontend SPA
    participant MA as match-analytics-service
    participant RS as roster-service
    participant RC as rank-calculator-service
    participant DB as analytics_db

    U->>FE: SUBMIT GAME RESULT
    FE->>MA: POST /api/v1/matches/submit (Bearer JWT)
    MA->>RS: GET /api/v1/rosters/{id}
    RS-->>MA: 200 {status: LOCKED}
    alt статус ARCHIVED
        MA-->>FE: 409 Conflict (матч уже зафіксовано)
    else статус DRAFT / ростер не знайдено
        MA-->>FE: 400 Bad Request
    end
    MA->>RC: POST /internal/v1/calculate-rating
    RC-->>MA: 200 {deltaRR, tierStatus}
    MA->>RS: POST /api/v1/rosters/{id}/archive
    RS-->>MA: 204 (LOCKED → ARCHIVED)
    MA->>DB: INSERT matches, match_players (транзакція)
    alt помилка БД
        MA->>RS: POST /api/v1/rosters/{id}/unarchive (компенсація)
        MA-->>FE: 500 Internal Server Error
    else успіх
        MA-->>FE: 200 {matchId, deltaRR, tierStatus}
        FE->>RS: GET /api/v1/rosters/{id} (Re-GET)
        RS-->>FE: 200 {status: ARCHIVED, _links: {unarchive}}
    end
```

**Порядок кроків:** ростер архівується *до* запису в БД — якщо архівація не вдасться, матч не збережеться. Якщо ж збій станеться під час запису, виконується компенсуюча дія `unarchive` (спрощений шаблон Saga).

## 3. Залежності match-analytics-service: до та після рефакторингу

**До** — Transaction Script: `MatchController` напряму залежить від JDBI та HTTP-клієнтів і містить SQL, бізнес-правила та обробку помилок.

![До рефакторингу](img/lab-01-deps-before.png)

**Після** — Light Hexagonal: залежності спрямовані всередину. `MatchApplicationService` знає лише про порти (`RosterPort`, `RatingPort`, `MatchRepository`) та доменну модель; адаптери інфраструктури реалізують ці порти (Dependency Inversion), а DI Micronaut підставляє реалізації.

![Після рефакторингу](img/lab-01-deps-after.png)

Джерела діаграм (Graphviz): `img/lab-01-deps-before.dot`, `img/lab-01-deps-after.dot` (`dot -Tpng file.dot -o file.png`).
