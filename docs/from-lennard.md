# Taken over from Lennard

`stage` (Lennard's commits `fd06ad2` … `57b441f`, including branch `kafka-database-schedule`) is merged into
`lineup-ranking-workflows` (`6a09f5f`). Evidence and tests: [details.md](details.md).

## Used as it is

| What | Used by us for |
|---|---|
| match-service: domain model and REST API (`/matches`, `addIndividualMatch`, `setScore`, `cancel`, `walkover`) | UC1 – the games of a match are entered here |
| match-service and player-service: MySQL persistence (profile `mysql`, default via `ACTIVE_PROFILE`); MongoDB adapter for match-service | stored data for all demos |
| `kafka-common`: `Message<T>`, `CorrelationContext` | match-service only; lineup, ranking and llm have their own `Message` with the same fields |
| match-service Kafka: `MessageSender` (`MatchCreatedEvent`), `MessageListener` (`CreateMatchCommand`), both on topic `lineup` | not used by us |
| `docker-compose.yml`: databases and the single Kafka broker (`kafka:8080`, host `localhost:8090`) | all services |
| Exception style: `DomainException` with a code, RFC 9457 problem details | our new exception follows it |

## Changed by us (please review)

| Commit | Change | Why |
|---|---|---|
| `f4eb278` | `kafka-common` is built inside the match-service Docker image | `docker compose up --build` failed, the library is not in Maven Central |
| `a564017` | 3 winning sets, at most 5 sets; `checkNewPlayerList` checks the new list | only 2:0 was accepted (WO A 2.2) |
| `b657ffe` | `PUT /matches/{id}/confirm` publishes `MatchResultConfirmedEvent` on topic `match` | trigger of UC1 |
| `cecf706` | `PlayerClient` maps the team members of player-service to ids | `POST /matches` returned 502 |
| `f79bcd3` | JPA: cascade and order of individual matches and set scores; `Match` constructor sets the format first | `addIndividualMatch` returned 500, loading a match threw an NPE |
| `24e148b`, `6a09f5f` (merge) | compose: `cp-kafka:7.9.0` instead of `latest`, `CLUSTER_ID`, `KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1`, Kafka healthcheck; in the merge: healthchecks for the two MySQL DBs | reproducible broker; services start only when Kafka/DB are ready |

Before these changes no game could be entered over REST. Problems found but **not** changed are listed in
[details.md](details.md#found-not-changed).
