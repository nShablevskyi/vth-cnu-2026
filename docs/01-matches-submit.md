# POST /api/v1/matches/submit — Activity Diagram (Swim Lanes)

Наскрізний процес подачі результату матчу. Доріжки: **Frontend SPA (Client)**, **match-analytics-service**, **roster-service**, **rank-calculator-service**, **analytics_db**.

![Activity Diagram: POST /matches/submit](01-matches-submit.png)

## REST-виклики

| # | Від → до | Виклик | Призначення |
|---|----------|--------|-------------|
| 1 | Frontend → match-analytics | `POST /api/v1/matches/submit` | подача результату (URL береться з `_links.submit_match`) |
| 2 | match-analytics → roster | `GET /api/v1/rosters/{id}` | отримання ростеру та його статусу |
| 3 | match-analytics → rank-calculator | `POST /internal/v1/calculate-rating` | розрахунок `deltaRR`, `tierStatus` |
| 4 | match-analytics → roster | `POST /api/v1/rosters/{id}/archive` | LOCKED → ARCHIVED |
| 5 | match-analytics → analytics_db | `INSERT matches, match_players` (транзакція) | збереження матчу |
| 6 | match-analytics → roster | `POST /api/v1/rosters/{id}/unarchive` | компенсація, якщо запис у БД не вдався |
| 7 | Frontend → roster | `GET /api/v1/rosters/{id}` | Re-GET: UI перемальовується за новими `_links` |

## Умови переходів (guard conditions)

| Умова | Результат |
|-------|-----------|
| немає `Authorization: Bearer …` | **401 Unauthorized** (match-analytics) |
| токен відхилено roster-service (`JwtAuthenticationFilter` → 401) | **400 Bad Request** — match-analytics не може перевірити ростер |
| ростер `ARCHIVED` | **409 Conflict** — матч уже зафіксовано |
| ростер `DRAFT` або не знайдено (404) | **400 Bad Request** |
| ростер `LOCKED` | продовження: рейтинг → архівація → запис |
| `archive` повернув 409 / іншу помилку | **409** / **400** |
| помилка запису в БД | компенсація `unarchive` → **500 Internal Server Error** |
| успіх | **200 OK** `{matchId, deltaRR, tierStatus}` |

**Примітка щодо 403.** У поточному коді цей сценарій 403 не повертає: `archive`/`unarchive` не перевіряють роль капітана, а `JwtAuthenticationFilter` на недійсний токен відповідає 401. Перевірка ролі (403 `FORBIDDEN_NOT_CAPTAIN`) є лише в діях над складом ростеру (lock, unlock, transfer captain, видалення агента).

## Код діаграми (PlantUML)

Джерело: [`01-matches-submit.puml`](01-matches-submit.puml). Експорт: `plantuml -tpng docs/01-matches-submit.puml`.

```plantuml
@startuml 01-matches-submit
title POST /api/v1/matches/submit — Activity Diagram (Swim Lanes)
skinparam defaultFontName "DejaVu Sans"
skinparam shadowing false
skinparam ActivityBackgroundColor #FFFFFF
skinparam ActivityBorderColor #555555
skinparam ArrowColor #444444
skinparam SwimlaneBorderColor #999999

|Frontend SPA (Client)|
start
:Гравець заповнює форму матчу;
if (_links.submit_match є у ростері?) then ([ні])
  :Помилка «ростер не відкритий для подачі»;
  stop
else ([так])
endif
:POST /api/v1/matches/submit
Authorization: Bearer <JWT>;

|match-analytics-service|
if (Bearer-токен у заголовку?) then ([ні])
  #FDECEC:401 Unauthorized;
  |Frontend SPA (Client)|
  :Картка помилки (401);
  stop
else ([так])
endif
|match-analytics-service|
:GET /api/v1/rosters/{id}
(Bearer JWT);

|roster-service|
if (JWT валідний? (JwtAuthenticationFilter)) then ([ні])
  :401 INVALID_TOKEN;
  |match-analytics-service|
  #FDECEC:400 Bad Request
  (не вдалося перевірити ростер);
  |Frontend SPA (Client)|
  :Картка помилки (400);
  stop
else ([так])
  |roster-service|
  :Повернути ростер зі status;
endif

|match-analytics-service|
if (Статус ростеру?) then ([ARCHIVED])
  #FDECEC:409 Conflict;
  |Frontend SPA (Client)|
  :Картка «матч уже зафіксовано»;
  stop
elseif () then ([DRAFT або 404 не знайдено])
  |match-analytics-service|
  #FDECEC:400 Bad Request;
  |Frontend SPA (Client)|
  :Картка помилки (400);
  stop
else ([LOCKED])
endif

|match-analytics-service|
:POST /internal/v1/calculate-rating;
|rank-calculator-service|
:Розрахувати deltaRR і tierStatus;
|match-analytics-service|
:POST /api/v1/rosters/{id}/archive;
|roster-service|
:archive(): LOCKED → ARCHIVED;
|match-analytics-service|
if (Відповідь archive?) then ([409 вже ARCHIVED])
  #FDECEC:409 Conflict;
  |Frontend SPA (Client)|
  :Картка «матч уже зафіксовано»;
  stop
elseif () then ([інша помилка])
  |match-analytics-service|
  #FDECEC:400 Bad Request;
  |Frontend SPA (Client)|
  :Картка помилки (400);
  stop
else ([204])
endif
|match-analytics-service|
:Транзакція: INSERT matches, match_players;
|analytics_db|
:Запис рядків matches, match_players;
|match-analytics-service|
if (Запис у БД успішний?) then ([ні])
  :Компенсація: POST /api/v1/rosters/{id}/unarchive;
  |roster-service|
  :unarchive(): ARCHIVED → DRAFT;
  |match-analytics-service|
  #FDECEC:500 Internal Server Error;
  |Frontend SPA (Client)|
  :Картка помилки (500);
  stop
else ([так])
  |match-analytics-service|
  #E8F5E9:200 OK {matchId, deltaRR, tierStatus};
endif

|Frontend SPA (Client)|
:Показати deltaRR і tierStatus;
:Re-GET /api/v1/rosters/{id};
|roster-service|
:Ростер ARCHIVED, _links: {self, unarchive};
|Frontend SPA (Client)|
:UI перемальовується за новими _links;
stop
@enduml
```
