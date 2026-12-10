# Lineup Service (Matchday)

Spring Boot 3.4.5 / Java 21 service for the **Lineup** bounded context: lineup recommendation
(AI or fallback), proposal, four-eyes review and confirmation of a match lineup, following the
table-tennis rules of the DTTB Wettspielordnung for men's teams (Tivoli Aachen, WTTV).
It also lets the AI service check a planned lineup against the internal ranking – on request of the captain or
automatically after a match result ([docs/workflows/use-cases.md](../docs/workflows/use-cases.md)).

Package structure (Buckpal style, like player-/match-service on stage):
`domain` (model, service, exception) – `port/in`, `port/out` – `application/service` – `adapter/in`, `adapter/out`.

Domain model, rules R1–R6 and known gaps: [docs/exercise-4/lineup-domain.md](../docs/exercise-4/lineup-domain.md).
Messaging and AI coupling: [docs/exercise-5/README.md](../docs/exercise-5/README.md).

## Run

```sh
docker compose up -d --build                 # whole stack, lineup on localhost:8083
mvn spring-boot:run                          # standalone on :8080 (sync-http, no messaging)
mvn test                                     # 48 tests
```

Without a local JDK:
`docker run --rm -v swa-m2:/root/.m2 -v "$PWD":/src -w /src maven:3.9.9-eclipse-temurin-21 mvn -B test`.

## REST API

| Method and path | Body | Response |
|---|---|---|
| `POST /lineup-recommendations` | `{matchId, teamId, scheduleId?}` | 201 if completed immediately (sync-http), else 202; `Location` header |
| `GET /lineup-recommendations/{id}` | – | status `PENDING`/`COMPLETED`, source `AI`/`FALLBACK`, `singles`, `doubles`, `rationale`; for a check also `trigger`, `lineupId`, `plannedSingles`, `verdict`, `changes` |
| `POST /lineups` | `{matchId, teamId, proposedBy, singles:[6 or 4 ids], doubles:[[a,b],…], scheduleId?}` | 201, status `PROPOSED` |
| `POST /lineups/{id}/review` | `{reviewedBy}` (≠ proposer) | 200, `REVIEWED` |
| `POST /lineups/{id}/confirmation` | `{confirmedBy}` (= proposer) | 200, `CONFIRMED`, publishes `LineupConfirmedEvent` |
| `POST /lineups/{id}/rejection` | `{rejectedBy, reason}` | 200, `REJECTED` |
| `GET /lineups/{id}` | – | lineup |
| `GET /lineups?matchId=…` | – | all lineups of a match (at most one not `REJECTED`) |
| `POST /lineups/{id}/checks` | `{requestedBy}` (team member) | check of a `PROPOSED`/`REVIEWED` lineup by the AI service: 201 if completed, else 202; `Location: /lineup-recommendations/{rid}`. `verdict` `KEEP_PLANNED`/`CHANGE_SUGGESTED`, `changes:[{position, plannedPlayerId, suggestedPlayerId}]`. Publishes `LineupChangeSuggestedEvent` on `CHANGE_SUGGESTED` |
| `GET /lineups/{id}/checks` | – | all checks of the lineup (by the captain: `CHECK_REQUESTED`, after a match result: `RANKING_UPDATED`), oldest first |

For a scheduled fixture, provide Calendar's fixture UUID as `scheduleId` when requesting a recommendation and when proposing the lineup. Lineup uses it for availability lookups on recommendations, proposals and checks and includes it in the Kafka/MQTT `LineupConfirmedEvent` payload. If omitted, availability still uses `matchId` and the confirmation event retains its previous shape. `matchId` remains the lineup's match reference and Kafka key.

Errors are RFC 7807 problem details with a `code`: 404 unknown id, 409 invalid state transition, a
second active lineup for the match or a check of a confirmed/rejected lineup (`LINEUP_NOT_OPEN_EXCEPTION`),
422 rule violation or invalid request, 503 player-service/availability unreachable.

`singles`/`doubles` of a recommendation have the same format as the proposal, so a client can propose it directly.

## Example with dummy data

`LINEUP_SQUAD_SOURCE=dummy` replaces player-service by fixed teams (`DummyPlayerDataAdapter`):

| Team | Id | Format | Players |
|---|---|---|---|
| Herren 1 | `11111111-1111-1111-1111-000000000001` | `SIX_PLAYER` | 8, ids `22222222-2222-2222-0001-000000000001` … `…-000000000008` |
| Herren 4 | `11111111-1111-1111-1111-000000000004` | `FOUR_PLAYER` | 5, ids `22222222-2222-2222-0004-000000000001` … `…-000000000005` |

```sh
LINEUP_SQUAD_SOURCE=dummy docker compose up -d --no-deps lineup-service
L=http://localhost:8083; T=11111111-1111-1111-1111-000000000001; M=$(python3 -c 'import uuid;print(uuid.uuid4())')
p() { echo 22222222-2222-2222-0001-00000000000$1; }

curl -s -X POST $L/lineup-recommendations -H 'Content-Type: application/json' -d "{\"matchId\":\"$M\",\"teamId\":\"$T\"}"

ID=$(curl -s -X POST $L/lineups -H 'Content-Type: application/json' -d "{\"matchId\":\"$M\",\"teamId\":\"$T\",\"proposedBy\":\"$(p 1)\",
  \"singles\":[\"$(p 1)\",\"$(p 2)\",\"$(p 3)\",\"$(p 4)\",\"$(p 5)\",\"$(p 6)\"],
  \"doubles\":[[\"$(p 1)\",\"$(p 2)\"],[\"$(p 3)\",\"$(p 4)\"],[\"$(p 5)\",\"$(p 6)\"]]}" \
  | python3 -c 'import json,sys;print(json.load(sys.stdin)["id"])')
curl -s -X POST $L/lineups/$ID/review       -H 'Content-Type: application/json' -d "{\"reviewedBy\":\"$(p 2)\"}"
curl -s -X POST $L/lineups/$ID/confirmation -H 'Content-Type: application/json' -d "{\"confirmedBy\":\"$(p 1)\"}"
```

With real player-service data use [docs/exercise-5/examples/seed-and-demo.sh](../docs/exercise-5/examples/seed-and-demo.sh).

## Configuration

| Property (env) | Values | Default |
|---|---|---|
| `lineup.squad.source` (`LINEUP_SQUAD_SOURCE`) | `player-service` (`GET /teams/{id}`, `GET /players/{id}`), `dummy` | `player-service` |
| `lineup.availability.source` (`LINEUP_AVAILABILITY_SOURCE`) | `none` (everybody available), `availability-service` (`GET /availabilities/matches/{matchId}`) | `none` |
| `lineup.advisor.mode` (`LINEUP_ADVISOR_MODE`) | `sync-http`, `async-http`, `kafka` | `sync-http` (compose: `kafka`) |
| `lineup.recommendation.timeout` (`LINEUP_RECOMMENDATION_TIMEOUT`) | duration; afterwards the fallback is used (`async-http`, `kafka`) | `20s` |
| `http.client.read-timeout` (`HTTP_CLIENT_READ_TIMEOUT`) | read timeout of all HTTP calls; in `sync-http` also the AI deadline | `10s` |
| `messaging.provider` (`MESSAGING_PROVIDER`) | `kafka` (topic `lineup`), `mqtt` (`matchday/lineup/{matchId}/events/lineup-confirmed` and `…/lineup-change-suggested`), `none` | `none` (compose: `kafka`) |
| `lineup.ranking.source` (`LINEUP_RANKING_SOURCE`) | `ranking-service` (`GET /rankings/teams/{id}/players`, sent to the AI service with each request/check), `none` | `none` (compose: `ranking-service`) |
| `messaging.ranking-updates.enabled` (`RANKING_UPDATES_ENABLED`) | `true`: consumes `PlayerRankingUpdatedEvent` from `messaging.topic.ranking-events` (`RANKING_EVENTS_TOPIC`, default `ranking`) and checks the open lineups of the team | `false` (compose: `true`) |
| `player.service.url`, `llm.service.url`, `availability.service.url`, `ranking.service.url` | base URLs | `localhost:8081/8086/8084/8085` |

The team's match format (`SIX_PLAYER`/`FOUR_PLAYER`) is read from player-service; state is in memory
(`*RepositoryMockup`) and resets on restart.
