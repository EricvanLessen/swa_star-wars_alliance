# Ranking Service — independently reviewable implementation

A minimal Java 21 / Spring Boot REST service following **the same package structure**
as Matchday's Player and Lineup services (RWTH Software Architecture lecture 6,
slide 33): `domain`, `port/in`, `port/out`, `application/service`,
`adapter/in/web`, and `adapter/out/persistence`.

## Implemented

- Provisional **club-team standings** from confirmed team-match outcomes, by season.
- `MatchId` and `TeamId` are UUID value objects; external aggregates are not embedded.
- `PUT` is idempotent: sending the same confirmed result twice does **not**
  double-count; sending a corrected result replaces the previous snapshot.
- Recalculation from stored snapshots; no incremental counter drift.
- A real domain check rejects `PENDING` outcomes.
- In-memory repository via outgoing ports, REST adapter, unit + HTTP tests.
- Works standalone; no dependency on a functioning Match Service yet.

## Contract (demo / adapter seam)

The current Match Service uses result enum names `OWN_WIN`, `OPPONENT_WIN`,
`DRAW`, and `PENDING`. This service accepts only the first three, **after**
the caller has verified both teams' confirmation. It cannot authenticate that
confirmation by itself; integrating with the result-confirmation workflow is
future work. A trusted coordinator or Match adapter should send snapshots.

# Ranking Service (Matchday)

Spring Boot 3.4.5 / Java 21 service for the **Ranking** bounded context. It has two features:

1. **Internal player ranking ("Bilanz") per team.** This is the use case "Update ranking" from the Event Storming.
   When a match result is confirmed, the service counts the singles and doubles of the team's own players and
   publishes `PlayerRankingUpdatedEvent` (choreography; lineup-service reacts to it).
2. **Team standings per season**, carried over from the earlier draft: win = 2, draw = 1, loss = 0 points (demo rule `DEMO_WIN_2_DRAW_1_LOSS_0`).

> The internal ranking is **advisory only**. It is **not** the official Mannschaftsmeldung, which follows
> WO E 4.1 and the Q-TTR values, and it does not change the official order of the players.

Workflow with lineup-service and llm-service: [docs/workflows/use-cases.md](../docs/workflows/use-cases.md).

Package structure (Buckpal style, like lineup-service):
`domain` (model, service, exception) – `port/in`, `port/out` – `application/service` – `adapter/in`, `adapter/out`.

## Domain rules

- `TeamPlayerRanking` is the Aggregate Root, one per team. It stores the counted games per match and
  recomputes the ranking from them.
  - Sending a result again for the same `matchId` **replaces** that match's games (a correction).
  - Sending an identical result changes nothing: no event is published.
- **Who won an individual match** is derived from its set scores (`"own:opponent"`, e.g. `"11:8"`).
  - Every game is played over three winning sets (best of five, WO); the side that won three sets wins.
  - The whole result is rejected (400) if a set score is invalid, if the list is empty, if no side won three sets,
    or if a set follows after the game was decided.
- A `SINGLE` has exactly one own player and a `DOUBLE` has exactly two.
- **Order**, from first to last criterion:
  1. singles balance (wins − losses), descending
  2. singles wins, descending
  3. doubles balance, descending
  4. `playerId`, ascending
- Ranks run 1..n with no gaps. Only players with at least one game are listed.
- `previousRank` is the rank before the latest change. It is `null` if the player was not ranked before.

## Run

```sh
# Standalone:
mvn -f ranking-service/pom.xml spring-boot:run
# Or Docker, exposed on localhost:8084:
docker compose up --build ranking-service
docker compose up -d --build                 # whole stack, ranking on localhost:8085
mvn spring-boot:run                          # standalone on :8080 (no messaging)
mvn test                                     # 37 tests
```

curl -i -X PUT http://localhost:8084/rankings/results/11111111-1111-1111-1111-111111111111 \
  -H 'Content-Type: application/json' \
  -d '{"season":"2026-27","teamId":"22222222-2222-2222-2222-222222222222","result":"OWN_WIN"}'
Without a local JDK:
`docker run --rm -v swa-m2:/root/.m2 -v "$PWD":/src -w /src maven:3.9.9-eclipse-temurin-21 mvn -B test`.

curl 'http://localhost:8084/rankings?season=2026-27'
## REST API

| Method and path | Body | Response |
|---|---|---|
| `GET /rankings/teams/{teamId}/players` | – | 200 `{teamId, matchesCounted, ranking:[{rank, previousRank, playerId, singlesWins, singlesLosses, doublesWins, doublesLosses}]}`. An unknown team gets an empty ranking. |
| `PUT /rankings/teams/{teamId}/results/{matchId}` | `data` of `MatchResultConfirmedEvent`; `matchId`/`teamId` are optional but must match the path | 200, same body as GET. Idempotent. |
| `PUT /rankings/results/{matchId}` | `{season, teamId, result}` | 200 `{matchId, season, teamId, result}` (team standings only) |
| `GET /rankings?season=…` | – | 200 `{season, scoringRule, standings:[{teamId, played, wins, draws, losses, points, rank}]}` |

`result` is one of `OWN_WIN`, `OPPONENT_WIN` or `DRAW`.

On `PUT …/teams/{teamId}/results/{matchId}`, `season` and `result` are optional:
- If both are present, the team standings are updated as well.
- If `result` is present without a `season`, the request is rejected.

Errors are RFC 9457 problem details with a `code`:
- 400 for a rule violation, e.g. `INVALID_SET_SCORE_EXCEPTION`, `UNDECIDED_GAME_EXCEPTION`, `INVALID_GAME_PLAYERS_EXCEPTION`, `INVALID_RESULT_EXCEPTION`, `INVALID_SEASON_EXCEPTION`
- 400 `VALIDATION_EXCEPTION` for a missing field
- 400 `ID_MISMATCH_EXCEPTION` when an id in the body differs from the path

```sh
R=http://localhost:8085; T=11111111-1111-1111-1111-000000000001; M=$(python3 -c 'import uuid;print(uuid.uuid4())')
p() { echo 22222222-2222-2222-0001-00000000000$1; }

curl -s -X PUT $R/rankings/teams/$T/results/$M -H 'Content-Type: application/json' -d "{\"season\":\"2026/27\",\"result\":\"OWN_WIN\",
  \"individualMatches\":[{\"slot\":1,\"type\":\"DOUBLE\",\"ownPlayers\":[\"$(p 1)\",\"$(p 2)\"],\"setScores\":[\"11:8\",\"9:11\",\"11:7\",\"11:5\"]},
                         {\"slot\":4,\"type\":\"SINGLE\",\"ownPlayers\":[\"$(p 2)\"],\"setScores\":[\"11:3\",\"11:4\",\"11:9\"]}]}"
curl -s $R/rankings/teams/$T/players
curl -s "$R/rankings?season=2026/27"
```

`PUT` returns 200 with the stored result; `GET` returns 200 with the
`season`, `scoringRule`, and `standings` array. Invalid input returns 400.
## Messaging (Kafka)

All messages use the CloudEvents-style envelope `Message`:
`{type, id, source, time, datacontenttype, specversion, correlationid, data}`. Unknown fields are ignored.

Tests: `mvn -f ranking-service/pom.xml test`.
**Consumed** – topic `match`, listener id `ranking-match-results`, consumer group `ranking-service`.
- Only messages with header `type = MatchResultConfirmedEvent` are processed; all other types are ignored.
- `data`:
  `{matchId, teamId, season, result, individualMatches:[{slot, type, ownPlayers:[uuid], setScores:["11:8", …]}]}`.
- A broken or invalid message is logged and skipped, so it does not block the partition.

## Assumptions and deliberately limited scope
**Published** – topic `ranking`, key = `teamId` (UUID), header `type = PlayerRankingUpdatedEvent`, `source = ranking`,
`correlationid = matchId`. The event is sent only if the ranking actually changed:

**This is a preliminary ranking of Matchday's OWN club teams, not a complete
German table-tennis league ranking or a player TTR ranking.**
The current Match entity has `teamId` and `opponentTeamName` but no
opposing team ID or confirmed-results endpoint. Because the upstream models
do not provide a full league roster, this draft cannot compute an official
opponent-inclusive league table. It lists only club teams with recorded results.
```json
{"teamId":"uuid","matchId":"uuid","updatedAt":"2026-11-28T18:30:00Z",
 "ranking":[{"rank":1,"previousRank":null,"playerId":"uuid","singlesWins":2,"singlesLosses":0,"doublesWins":1,"doublesLosses":0}]}
```

The points policy **win=2, draw=1, loss=0** is explicitly a demonstration
assumption, not a confirmed league regulation. Ties on points share a rank;
within a tie, display order is deterministic by team UUID only. No official
tiebreakers (game/sets difference, direct comparison, etc.) are claimed.
If a send fails, the error is logged and the ranking update still stands. There is no transactional outbox yet.

Additional work after team review:
- Confirm whether `Ranking` means local club-team standings, official league
  tables, or individual-player performance. Adjust the domain if different.
- Agree the league's actual scoring and tiebreak policy.
- Receive only *confirmed* results through a Match/Coordination adapter, not
  arbitrary requests. Add authorization only if supported by the group workflow.
- Integrate Team names and other teams' identifiers if official league tables
  are in scope.
- Keep myTischtennis parsing in its separately owned integration; do not
  conflate external league standings with these computed internal metrics.
- In-memory storage resets on restart; use a database only when required.
## Configuration

No changes to Player, Match, Availability or Lineup logic are included.
| Property (env) | Values | Default |
|---|---|---|
| `messaging.provider` (`MESSAGING_PROVIDER`) | `kafka` (listener and publisher), `none` (no listener; events are only logged) | `none` |
| `messaging.topic.match-events` (`MATCH_EVENTS_TOPIC`) | topic with `MatchResultConfirmedEvent` | `match` |
| `messaging.topic.ranking-events` (`RANKING_EVENTS_TOPIC`) | topic for `PlayerRankingUpdatedEvent` | `ranking` |
| `spring.kafka.bootstrap-servers` (`KAFKA_BOOTSTRAP_SERVERS`) | broker | `localhost:8090` |

State is held in memory (`*RepositoryMockup`, profile `mockup`) and resets on restart.
