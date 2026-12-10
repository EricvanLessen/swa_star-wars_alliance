# Details

This document contains the details for [rules.md](rules.md), [from-lennard.md](from-lennard.md) and
[open-questions.md](open-questions.md): code lines, bugs, test status and how to reproduce. Paths in match-service are
relative to `match-service/src/main/java/de/rwth/matchday/match/`. "live" = reproduced against the compose stack of
this branch, "reading" = found in the code only.

## Where the game rules are implemented

| Rule | Code |
|---|---|
| Set: 11 points, 2 ahead | `domain/model/individualmatch/SetScore.java:7,18-22`; ranking-service `domain/model/ranking/SetScore.java` |
| 3 winning sets, max. 5 | `domain/model/individualmatch/IndividualMatch.java:12-13`, `setFinalScores` from line 53 |
| Wins needed, draw | `domain/model/match/MatchFormat.java:6-7` (games, doubles), `:17-18` (`max/2+1`, `max/2`), `:25` |
| Draw → `OPPONENT_WIN` | `MatchFormat.java:28-37`: after `isDecided` only `wins == winsNeeded` is checked |
| Doubles first | `domain/model/match/Match.java:72-87` (`addMatch`) |
| Season | `adapter/out/kafka/MatchResultConfirmedEventPayload.java:45-47` |

## Changes in match-service and their tests

Each test failed before the fix.

| Commit | Where | Test |
|---|---|---|
| `a564017` | `IndividualMatch`: `WINNING_SETS = 3`, `MAX_SETS = 5`, scores validated before they are assigned; `checkNewPlayerList` checks the parameter instead of the old list | `IndividualMatchTest` |
| `b657ffe` | `PUT /matches/{id}/confirm` → `ConfirmMatchResultUseCase` → `MatchResultConfirmedPublisher` (`MessageSender`, topic `match`); 409 `MATCH_RESULT_NOT_DECIDED_EXCEPTION` if open | `MatchTest`, `ConfirmMatchResultTest`, `MessageSenderTest` |
| `cecf706` | `adapter/out/player/PlayerClient.java`: player-service returns `members` as `[{"playerId":…}]`; adapter records `TeamResponse`/`MemberResponse` | `PlayerClientTest` |
| `f79bcd3` | `MatchJpaEntity`: `cascade = ALL`, `orphanRemoval`, `@OrderBy("slot")` (was: 500 "No row with the given identifier exists"); `IndividualMatchJpaEntity`: `@OrderColumn` for set scores (new column `set_scores_order`, added by `ddl-auto=update`); `Match` 9-arg constructor sets `matchFormat` before `addAllMatches` (was: NPE) | `MatchPersistenceAdapterTest` |
| `f4eb278` | The workflow branch used `additional_contexts`. On `stage`, Lennard's `ccd608e` builds `kafka-common/pom.xml` from the repository root before building match-service; no extra context is needed. | `docker compose build match-service` |

## Found, not changed

| Where | Problem | Evidence |
|---|---|---|
| match `adapter/out/persistence/mysql/MatchMapper.java:13` | `mapToJpaEntity` calls `didOurTeamWin()`, which throws for a cancelled match | live: `PUT /matches/{id}/cancel` → 409 `MATCH_CANCELLED_EXCEPTION`, match stays `SCHEDULED` |
| match `application/service/MatchService.java:74` | `update` throws `MatchStatusIllegalChangeRequestException` after every status change | live: `PUT /matches/{id}` `{"matchStatus":"CANCELLED"}` → 500 `INTERNAL_ERROR` |
| match `MatchService.java:131` | `playersOutOfTeam` keeps the players that **are** in the team; `List<UUID>.contains(Player)` is always false | reading |
| match `domain/model/match/MatchFormat.java:28-37` | a draw (5:5 / 9:9) is returned as `OPPONENT_WIN` and published like that | reading |
| match `domain/model/match/MatchFormat.java:7` | `SIX_PLAYER` = 18 games / 10 wins; WO E 6.2 = 16 games / 9 wins with Schlussdoppel after the singles, which `addMatch` does not allow | demo: 13 games until decided |
| match `adapter/in/web/ApiExceptionHandler.java:35` | unexpected exceptions are not logged | live: 500 without a log line |
| match `adapter/out/player/PlayerClient.java:38,45` | every player-service error, also 404, becomes 502 | live: `POST /matches` with an unknown `teamId` → 502 "Player Service unavailable" |
| match `adapter/out/kafka/MessageSender.java:31` | `MatchCreatedEvent` goes to topic `lineup` (`matchday.topic-name`) | reading |
| match `MessageSender.java:59` | `correlationid` comes from `CorrelationContext`, which is only set by the Kafka listener | live: `null` in `MatchResultConfirmedEvent` after `PUT …/confirm` |
| exception classes `NotFoundException:5`, `BusinessRuleViolation:6`, `InvalidStateException:5` (match) / `:8` (player) | `super(message, code)` into `DomainException(code, message)` | live: `"detail":"MATCH_RESULT_NOT_DECIDED_EXCEPTION"`, `"code":"Das Match ist noch nicht entschieden! …"` |
| player `domain/model/player/Player.java:35-36` | `isInTeam()` is `true` if `activeTeamId == null` | live: `POST /players` with `teamId` → 500. Workaround: create without `teamId`, then `PUT /teams/members/{id}` |
| player `adapter/in/web/TeamController.java:56,62` | `@PathVariable TeamId id`, path has `{teamId}` | live: `PUT /teams/{teamId}/add/{memberId}` → 500 "Required path variable 'id' is not present." |
| `docker-compose.yml:133,159` | MySQL and MongoDB of match-service share volume `match-db-data`; Mongo mounts it at `/var/lib/mongodb`, its data dir is `/data/db` | reading |
| `MatchControllerTest`, `MatchHttpIntegrationTest` | written for the old API | `mvn test`, see below |

Fixed on `stage` meanwhile (no longer bugs): unknown team/player in player-service → 404 (was 500);
`kafka-database-schedule` non-final fields in `MessageSender`/`MessageListener` and replication factor 3 on one broker.

## Tests

match-service: 44 tests, 19 failures – the same 19 as before this branch (29 tests then). All new tests pass.

| Class | Tests | Failures |
|---|---|---|
| `IndividualMatchTest` | 5 | 0 |
| `MatchTest` | 3 | 0 |
| `ConfirmMatchResultTest` | 2 | 0 |
| `MessageSenderTest` | 3 | 0 |
| `PlayerClientTest` | 1 | 0 |
| `MatchPersistenceAdapterTest` | 1 | 0 |
| `MatchControllerTest` | 26 | 16 |
| `MatchHttpIntegrationTest` | 3 | 3 |

lineup-service 48, llm-service 15, ranking-service 37 tests – all green (`mvn test` in each folder).

## End-to-end check

`docs/workflows/examples/workflow-demo.sh` against the compose stack, real model (`gpt-oss-120b`): 50.5 s, output
`match-service: 13 games entered, result OWN_WIN confirmed`, UC1 verdict `CHANGE_SUGGESTED`. The
`MatchResultConfirmedEvent` on topic `match`: key = matchId, header `type`, `source` match-prime,
season `2026/27`, slots 1-based, set scores `"own:opponent"`. Expected output: [use-cases.md](workflows/use-cases.md#run).

## Reproduce

```sh
docker compose up -d --build
docs/workflows/examples/workflow-demo.sh

# match-service tests without a local JDK (DB tests need the compose network)
cd match-service
docker run --rm -v swa-m2:/root/.m2 -v "$PWD":/src -w /src \
  --network swa-26-2-starwarsalliance_default \
  -e MYSQL_DB_URL='jdbc:mysql://match-service-mysql-db:3306/matchdb?createDatabaseIfNotExist=true' \
  -e KAFKA_BOOTSTRAP_SERVERS=kafka:8080 \
  maven:3.9.9-eclipse-temurin-21 mvn -B test
```
