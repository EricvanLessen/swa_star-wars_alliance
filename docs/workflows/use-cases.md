# Workflows – check the planned lineup with the AI service

Two use cases around the internal player ranking. Both reuse the lineup recommendation of Exercise 5
(AI service + fallback, see [../exercise-5/README.md](../exercise-5/README.md)): a **check** is a
`LineupRecommendation` that knows the planned lineup and therefore has a **verdict**.

| Use case | Trigger | Style | Entry point |
|---|---|---|---|
| UC1 – check the planned lineups after a match result | `MatchResultConfirmedEvent` (match) → `PlayerRankingUpdatedEvent` (ranking) | choreography over Kafka | `RankingUpdatedKafkaListener` → `CheckLineupsAfterRankingUpdateUseCase` |
| UC2 – check the planned lineup before the match | captain, `POST /lineups/{id}/checks` | request/response (+ async completion) | `LineupController` → `CheckLineupUseCase` |

Contracts: [asyncapi.yaml](asyncapi.yaml). Scripts and sample event: [examples/](examples/).

## BPMN models (implemented workflows)

These are **as-is BPMN 2.0 collaboration diagrams**, traced against `stage` at `3147b55`.
The `.bpmn` files contain layout information and can be opened in a BPMN modeler;
the SVGs are visual previews. The sequence diagrams below remain supplementary technical views.

| View | Editable model | Preview |
|---|---|---|
| UC1: ranking update starts checks for open lineups | [uc1-ranking-update.bpmn](uc1-ranking-update.bpmn) | [SVG](uc1-ranking-update.svg) |
| UC2: a team member requests a check over HTTP | [uc2-requested-check.bpmn](uc2-requested-check.bpmn) | [SVG](uc2-requested-check.svg) |
| Shared check: AI answer, timeout, fallback and verdict | [lineup-ai-check.bpmn](lineup-ai-check.bpmn) | [SVG](lineup-ai-check.svg) |

![UC1 BPMN collaboration](uc1-ranking-update.svg)

![UC2 BPMN collaboration](uc2-requested-check.svg)

![Shared AI check BPMN collaboration](lineup-ai-check.svg)

How to read the models (Lecture 11, especially slides 16 and 27–36):

- A **pool** is an independent participant. Solid sequence flows stay inside its process;
  dashed message flows cross pools. Kafka is the transport, not a separate business participant.
  Black-box pools hide participants' internal steps.
- Rounded tasks describe actions; circles describe events. An **XOR diamond** chooses one path;
  an **event-based gateway** waits for the first result. An interrupting boundary error/timer
  routes the check to its fallback, not to an automatic lineup change.
- UC1's sequential multi-instance task **starts** one check per eligible lineup. In async modes
  it proceeds to the next lineup without waiting for the answer. Failed preparation of one lineup
  is logged and skipped. Each started check then follows the shared detail model independently.
- UC2 ends the HTTP interaction with **201** if already completed or **202** if still pending.
  The shared detail model represents the longer-lived check, not a blocking HTTP call.
  Async HTTP uses **polling**, not a callback; Kafka replies use `correlationid = recommendationId`.
- The timer abstracts the existing scheduler: the deadline is measured from `requestedAt`,
  with overdue checks inspected approximately once per second. Sync HTTP also has its own client timeouts.
  Boundary errors abstract Java exception handling; they do not imply engine-driven handling.
- The shared model begins after lineup/candidate preparation. Kader, availability and player-name
  loading are abstracted as preparation/enrichment rather than separate collaborations with every adapter.
  Publication depends on the configured Kafka/MQTT publisher; `none` does not deliver an event.

**Documentation models:** these processes have `isExecutable="false"`. They describe the collaboration between
the services. The **executable** workflows (Exercise 7) run in the embedded Operaton engine of lineup-service.
These are the lineup proposal after the availabilities and the UC1 check after a ranking update, and both
are documented in [operaton.md](operaton.md). When the engine is enabled (default), `RankingUpdatedKafkaListener`
starts `LineupCheckAfterRankingProcess` instead of calling the use case directly.

**Current integration limit:** ranking-service also accepts the header `FinalMatchResultChangedEvent`,
but match-service currently sends its data as `{oldMatch, newMatch}` whereas the ranking listener expects
the flat confirmed-result payload. That correction path is **not** drawn as a working event chain.
UC1 models `MatchResultConfirmedEvent`; replacement through a compatible confirmed-result message or
the ranking REST endpoint is supported. No runtime fix is included here.

## Terms

| Term | Meaning |
|---|---|
| internal ranking ("Bilanz") | per team, from the counted individual matches: singles balance (W − L) ↓, singles wins ↓, doubles balance ↓, playerId ↑. Kept by **ranking-service**. Advisory only (see [limits](#limits)). |
| planned lineup | a `Lineup` in state `PROPOSED` or `REVIEWED` (`Lineup.isOpen()`). Confirmed or rejected lineups are not checked. |
| check | `LineupRecommendation` with trigger `CHECK_REQUESTED` (UC2) or `RANKING_UPDATED` (UC1) and the planned lineup |
| verdict | `KEEP_PLANNED` if the suggested singles order equals the planned one, else `CHANGE_SUGGESTED` |
| position change | `{position, plannedPlayerId, suggestedPlayerId}` for every singles position that differs |

## UC1 – Check the planned lineups after a match result

| | |
|---|---|
| Goal | After a match day the team learns whether the planned lineups of the next matches still fit the current form. |
| Primary actor | none – the system reacts to the confirmed result (choreography). The captain is informed by `LineupChangeSuggestedEvent`. |
| Trigger | the decided result is confirmed with `PUT /matches/{id}/confirm`; match-service publishes `MatchResultConfirmedEvent` on topic `ranking` (for tests without match-service: [publish-match-result.sh](examples/publish-match-result.sh) `PROVIDER=kafka` or `PUT /rankings/teams/{teamId}/results/{matchId}`). |
| Preconditions | the result contains the individual matches with set scores; the team has at least one planned lineup for another match. |
| Postconditions | if the Bilanz changes, `PlayerRankingUpdatedEvent` is published; one check is started per eligible lineup whose preparation succeeds (possibly still pending). Completion publishes `LineupChangeSuggestedEvent` only for `CHANGE_SUGGESTED`, if a publisher is enabled. The planned lineups themselves are **not** changed. |

Main flow:

1. The individual matches are entered in match-service (`POST /matches/{id}/addIndividualMatch`, 3 winning sets).
   Once the match is decided, `PUT /matches/{id}/confirm` (`ConfirmMatchResultUseCase`) saves it and publishes
   `MatchResultConfirmedEvent` (topic `ranking`, key = matchId, slots 1-based). The current payload has no
   `season`; ranking-service defaults it to `2026/27` for team standings. The player ranking has no season filter.
2. ranking-service (`MatchResultKafkaListener` → `RecordMatchResultUseCase`) derives the winner of every
   individual match from the set scores, stores the games of this match in the `TeamPlayerRanking` aggregate and
   recomputes the ranking.
3. ranking-service publishes `PlayerRankingUpdatedEvent` on topic `ranking` (key = teamId) with the **whole** new ranking.
4. lineup-service (`RankingUpdatedKafkaListener`) calls `checkOpenLineups`: every open lineup of the team except
   the one of the played match.
5. For each: `LineupRecommendation.checkAfterRankingUpdate(...)` – candidates = available squad members.
6. lineup-service asks llm-service (mode `kafka`, `async-http` or `sync-http`) with candidates **plus their ranking
   from the event** and the planned singles order.
7. llm-service answers with a ranking of player ids and a rationale. lineup-service checks the required player count,
   available candidates and uniqueness (not official Q-TTR order or four-eyes approval), then
   composes singles and doubles (`completeWithAdvice`).
8. Verdict and position changes are computed. On `CHANGE_SUGGESTED` lineup-service publishes
   `LineupChangeSuggestedEvent` (Kafka topic `lineup` or MQTT `matchday/lineup/{matchId}/events/lineup-change-suggested`).
9. The captain reads the check (`GET /lineups/{id}/checks`) and, if he follows it, rejects the lineup and proposes
   the new one (four-eyes workflow unchanged).

Extensions:

| Step | Situation | Behaviour |
|---|---|---|
| 1 | match not decided yet (`matchResult` `PENDING`) | 409 `MATCH_RESULT_NOT_DECIDED_EXCEPTION`, no event |
| 2 | invalid set score, game not decided over three winning sets, set after the end of the game, wrong number of own players | result rejected (ranking-service: 400 over HTTP; Kafka: logged and skipped), no event |
| 2 | the same result again (Kafka redelivery, manual retry) | no change → no `PlayerRankingUpdatedEvent` |
| 2 | corrected result for the same matchId in a compatible result message | the games of that match are replaced; event only if ranks or balances change (see the integration limit above) |
| 2 | walkover / no individual matches | team standings recorded; no ranking event if the Bilanz is unchanged (removing previously recorded games can change it) |
| 4 | same `PlayerRankingUpdatedEvent` delivered twice | idempotent receiver (last 1000 message ids) → ignored |
| 4 | no planned lineup | logged, nothing to do |
| 5 | not enough available players or availability loading fails for one lineup | that lineup is skipped (logged), the others are checked |
| 6/7 | llm-service down, too slow (`LINEUP_RECOMMENDATION_TIMEOUT`), invalid answer | fallback: planned lineup kept if all its players are available (`KEEP_PLANNED`), else squad order (`CHANGE_SUGGESTED`) |

```mermaid
sequenceDiagram
    participant M as match-service
    participant K as Kafka
    participant R as ranking-service
    participant L as lineup-service
    participant AI as llm-service
    participant C as captain
    M->>K: MatchResultConfirmedEvent (topic ranking)
    K->>R: MatchResultConfirmedEvent
    R->>R: TeamPlayerRanking.record(match games)
    R->>K: PlayerRankingUpdatedEvent (topic ranking, whole ranking)
    K->>L: PlayerRankingUpdatedEvent
    loop every open lineup of the team (not the played match)
        L->>L: LineupRecommendation.checkAfterRankingUpdate
        L->>AI: candidates + ranking + planned singles
        AI-->>L: ranking of ids + rationale
        L->>L: candidate rules, composition, verdict, position changes
        opt verdict CHANGE_SUGGESTED
            L->>K: LineupChangeSuggestedEvent (topic lineup)
        end
    end
    C->>L: GET /lineups/{id}/checks
```

## UC2 – Check the planned lineup before the match

| | |
|---|---|
| Goal | The captain gets a second opinion on the planned lineup and possibly a better one. |
| Primary actor | captain (any member of the team, the domain checks membership) |
| Trigger | `POST /lineups/{lineupId}/checks {"requestedBy": "<playerId>"}` |
| Preconditions | the lineup exists and is open (`PROPOSED`/`REVIEWED`); the requester is a member of the team. |
| Postconditions | a completed (or pending) check with verdict and position changes; on `CHANGE_SUGGESTED` a `LineupChangeSuggestedEvent`. The lineup itself is unchanged. |

Main flow:

1. The captain posts the check.
2. lineup-service loads lineup, squad and availability; `LineupRecommendation.checkOnRequest(...)` checks membership and
   that the lineup is open.
3. lineup-service loads the **current** ranking from ranking-service (`GET /rankings/teams/{teamId}/players`,
   `LoadPlayerRankingPort`).
4. Steps 6–8 of UC1.
5. Response `201` with the completed check (`sync-http` or fallback) or `202` + `Location: /lineup-recommendations/{id}`
   while the AI answer is pending (`async-http`, `kafka`); poll that URL or `GET /lineups/{id}/checks`.

Extensions:

| Step | Situation | Behaviour |
|---|---|---|
| 2 | unknown lineup | 404 `LINEUP_NOT_FOUND_EXCEPTION` |
| 2 | requester not in the team | 422 `NOT_A_TEAM_MEMBER_EXCEPTION` |
| 2 | lineup confirmed or rejected | 409 `LINEUP_NOT_OPEN_EXCEPTION` |
| 3 | ranking-service unreachable or `LINEUP_RANKING_SOURCE=none` | the AI service is asked without ranking (warning on an unreachable service; `none` deliberately supplies an empty ranking) |
| 4 | AI service down/slow/invalid | fallback as in UC1 |

```mermaid
sequenceDiagram
    participant C as captain
    participant L as lineup-service
    participant R as ranking-service
    participant AI as llm-service
    C->>L: POST /lineups/{id}/checks {requestedBy}
    L->>L: checkOnRequest (member? lineup open?)
    L->>R: GET /rankings/teams/{teamId}/players
    R-->>L: ranking (empty if no result yet)
    L->>AI: candidates + ranking + planned singles
    alt sync-http
        AI-->>L: ranking of ids + rationale
        L-->>C: 201 check with verdict + changes
    else async-http / kafka
        L-->>C: 202 Location /lineup-recommendations/{rid}
        AI-->>L: answer (poll result or topic lineup-advice-replies)
        C->>L: GET /lineup-recommendations/{rid}
    end
```

## What the AI service gets and does

`LineupAdviceService` (llm-service) builds the prompt. The candidate list now has the ranking, and a planned
order is added when a lineup is checked:

```text
Geplante Einzelreihenfolge:
1. <playerId>
2. <playerId> (nicht verfügbar)
...
Kandidaten:
- playerId: <id>, Name: Ben Becker, internes Ranking: 1, Einzel 2:0, Doppel 1:0
```

The system prompt tells the model to keep the planned order unless the balance clearly justifies a change, to
replace unavailable players, to name the changed positions, and that the official order is the Mannschaftsmeldung.

`LLM_PROVIDER=mock` is deterministic so the workflows can be tested offline: the available planned players are
sorted stably by singles balance (only if statistics exist; a player without games counts as 0), unavailable ones
are replaced by the next candidates.
Without statistics the planned order is kept. The rationale always starts with `[MOCK – KEINE KI-ANTWORT]`.

lineup-service never trusts the answer: `LineupRules.checkRanking` checks enough players, availability and uniqueness;
composition and fallback stay as in Exercise 5. Official order and four-eyes approval are not checked by the AI path.
If the suggested singles equal the planned ones, the planned doubles are kept (the AI only ranks players).

## Code map

| Step | lineup-service | ranking-service | llm-service |
|---|---|---|---|
| receive result | – | `adapter/in/match/MatchResultKafkaListener`, `port/in/RecordMatchResultUseCase` | – |
| update ranking | – | `application/service/PlayerRankingService`, `domain/model/ranking/TeamPlayerRanking`, `domain/service/GameOutcomeRules` | – |
| publish ranking | – | `port/out/PublishRankingEventPort`, `adapter/out/messaging/KafkaRankingEventPublisher` | – |
| receive ranking (UC1) | `adapter/in/kafka/ranking/RankingUpdatedKafkaListener`, `port/in/CheckLineupsAfterRankingUpdateUseCase` | – | – |
| check request (UC2) | `adapter/in/web/LineupController` (`/lineups/{id}/checks`), `port/in/CheckLineupUseCase` | `adapter/in/web` `GET /rankings/teams/{id}/players` | – |
| load ranking (UC2) | `port/out/LoadPlayerRankingPort`, `adapter/out/ranking/RankingServiceClient` / `NoRankingAdapter` | `port/in/GetPlayerRankingQuery` | – |
| use cases | `application/service/LineupRecommendationService` (`check`, `checkOpenLineups`, `askAdvisor`) | | |
| domain | `domain/model/recommendation/LineupRecommendation` (`checkOnRequest`, `checkAfterRankingUpdate`, `getVerdict`, `getPositionChanges`), `PlannedLineup`, `CheckVerdict`, `PositionChange`, `RecommendationTrigger`, `LineupChangeSuggested`; `domain/model/ranking/PlayerRanking` | | `domain/model/advice/CandidateRanking`, `LineupAdviceRequest.plannedSingles` |
| ask AI | `adapter/out/llm/LlmAdviceMessages` (rank + W/L per candidate, `plannedSingles`) | – | `application/service/LineupAdviceService` (prompt), `adapter/out/llm/MockLanguageModelAdapter` |
| publish suggestion | `port/out/PublishLineupEventPort.publishLineupChangeSuggested`, Kafka/MQTT publishers, `LineupChangeSuggestedEventPayload` | – | – |

Tests: `LineupRecommendationTest`, `LineupRecommendationServiceTest`, `RankingUpdatedKafkaListenerTest`,
`LineupEventPublisherTest`, `LineupHttpIntegrationTest.checkPlannedLineup` (lineup-service); `LineupAdviceServiceTest`,
`LlmHttpIntegrationTest.mockChecksPlannedSinglesByBilanz` (llm-service); ranking-service has its own suite (see its README).

match-service side of UC1: `adapter/in/web/MatchController` (`PUT /matches/{id}/confirm`), `port/in/ConfirmMatchResultUseCase`,
`application/service/MatchService.confirmResult`, `domain/model/match/Match.confirmResult`,
`port/out/MatchResultConfirmedPublisher`, `adapter/out/kafka/MessageSender`, `MatchResultConfirmedEventPayload`.
Tests: `MatchTest`, `ConfirmMatchResultTest`, `MessageSenderTest`, `IndividualMatchTest`, `PlayerClientTest`,
`MatchPersistenceAdapterTest` (needs the MySQL of the compose stack).

## Design decisions

- **Choreography for UC1.** Each service reacts to the previous event; nobody orchestrates the chain. match-service does not
  know that a ranking exists, ranking-service does not know lineups. New consumers (notification, statistics) only
  subscribe. The price: the flow is only visible in the event contracts and the logs – this document and
  [asyncapi.yaml](asyncapi.yaml) are the "map".
- **Event-carried state transfer.** `PlayerRankingUpdatedEvent` carries the whole ranking, so lineup-service does not call
  ranking-service back in UC1 (no temporal coupling, no race between event and REST read). UC2 is started by a user,
  so a synchronous read of the current ranking is fine; if ranking-service is down the check still works without it.
- **"Planned lineups" instead of "the next match".** lineup-service does not know the fixture list. Checking every open
  lineup of the team (except the played match) needs no call to match-service and avoids a cycle
  match → ranking → lineup → match.
- **A check is a recommendation.** Reuses the three coupling modes, the timeout/fallback and the polling URL of
  Exercise 5. `GET /lineup-recommendations/{id}` shows `trigger`, `lineupId`, `verdict`, `changes`.
- **The lineup is never changed automatically.** The four-eyes workflow stays the only way to change a lineup; the AI
  only advises. `LineupChangeSuggestedEvent` is a notification for the captain (UI, push via MQTT).
- **Idempotency.** ranking-service: a result is stored per matchId, an identical result changes nothing and publishes
  nothing. lineup-service: remembers processed message ids (only after success).

## Limits

- **WO E 4.1:** the official order of a team is the Mannschaftsmeldung by Q-TTR values. The internal balance is
  advisory; a suggested order may not be allowed in the real league. Rule R4 (order) is not enforced in lineup-service.
- The ranking counts every confirmed result the team publishes; there is no season filter for the player ranking.
- `sync-http`: the Kafka listener thread of UC1 waits for the AI answer (up to the timeout per lineup).
- State is in memory (`*RepositoryMockup`); there is no transactional outbox, an event can be lost if a service
  crashes between saving and publishing.
- Context map: the ranking now flows ranking → lineup → llm (llm-service stays stateless and has no dependency on ranking-service).
- ranking-service answers domain errors with 400, lineup-service with 422.

## Open points for the team

See [open-questions.md](../open-questions.md).

## Run

```sh
docker compose up -d --build                    # ranking-service on :8085, lineup listens on topic ranking
docs/workflows/examples/workflow-demo.sh        # both use cases with real player-/match-service data
```

The demo creates a team with 8 players, match A (lineup confirmed) and match B (lineup proposed in squad order),
runs UC2, enters the games of match A in match-service (`LOSERS="1 5"`: positions 1 and 5 lose their singles, the
others win 3:1) until match-service reports a decision, confirms the result (`PUT /matches/{id}/confirm`), shows the
ranking, the automatic check of lineup B (UC1), UC2 again, and the events on topic `lineup`. If match A is not in
match-service, the demo falls back to the simulated event (`PROVIDER=kafka`). Output (mock LLM, `LINEUP_ADVISOR_MODE=kafka`):

```text
== use case 2 (before the result): captain checks lineup B
  CHECK_REQUESTED  COMPLETED / AI  verdict: KEEP_PLANNED
  suggested singles: Anton Albers, Ben Becker, Chris Conrads, David Dahmen, Emil Esser, Finn Frings
  rationale: [MOCK – KEINE KI-ANTWORT] Geplante Einzelreihenfolge beibehalten.

== use case 1: result of match A confirmed (positions 1 5 lose their singles)
match-service: 13 games entered, result OWN_WIN confirmed
MatchResultConfirmedEvent for match 195eb7a9-21e3-470e-ba75-065ed037e46c (team 706a0dda-53cd-4711-ab96-6bbc29c63249, losers: 1 5) published via match
ranking-service: PlayerRankingUpdatedEvent
  1. Ben Becker      Einzel 2:0  Doppel 1:0
  2. Chris Conrads   Einzel 2:0  Doppel 1:0
  3. David Dahmen    Einzel 2:0  Doppel 1:0
  4. Finn Frings     Einzel 1:0  Doppel 1:0
  5. Emil Esser      Einzel 0:1  Doppel 1:0
  6. Anton Albers    Einzel 0:2  Doppel 1:0
lineup-service: automatic check of lineup B
  RANKING_UPDATED  COMPLETED / AI  verdict: CHANGE_SUGGESTED
  position 1: Anton Albers -> Ben Becker
  position 2: Ben Becker -> Chris Conrads
  position 3: Chris Conrads -> David Dahmen
  position 4: David Dahmen -> Finn Frings
  position 6: Finn Frings -> Anton Albers
  suggested singles: Ben Becker, Chris Conrads, David Dahmen, Finn Frings, Emil Esser, Anton Albers
  rationale: [MOCK – KEINE KI-ANTWORT] Geplante Spieler nach Einzel-Bilanz sortiert.

== use case 2 (after the result): captain checks lineup B again
  CHECK_REQUESTED  COMPLETED / AI  verdict: CHANGE_SUGGESTED
  ...
== Kafka topic lineup: LineupChangeSuggestedEvent of match B
  4ec2edf1-80d5-41a3-aeb2-6a5f77a88fad  trigger RANKING_UPDATED, 5 change(s), triggeredByMatchId 195eb7a9-21e3-470e-ba75-065ed037e46c
  f232c326-f9b0-498e-9b5f-b8a4f3fcff20  trigger CHECK_REQUESTED, 5 change(s), triggeredByMatchId None
```

13 games = 3 doubles + 10 singles, because match-service's `SIX_PLAYER` format needs 10 wins (see
[rules.md](../rules.md)).
The mock sorts the **planned** order stably, so equal players (Ben, Chris, David with 2:0) keep their planned order;
ranking-service orders equal players by playerId.

### With the real model (KI:connect `gpt-oss-120b`)

`.env`: `LLM_PROVIDER=kiconnect`, `KI_CONNECT_API_KEY=…`, `KI_CONNECT_MODEL=gpt-oss-120b` (see
[llm-service/README.md](../../llm-service/README.md)). Same demo, `LINEUP_ADVISOR_MODE=kafka`, excerpt:

```text
== use case 2 (before the result): captain checks lineup B
  CHECK_REQUESTED  COMPLETED / AI  verdict: KEEP_PLANNED
  rationale: Keine Änderungen nötig, alle geplanten Spieler sind verfügbar und es liegen keine zusätzlichen Leistungsdaten vor.
...
match-service: 13 games entered, result OWN_WIN confirmed
ranking-service: PlayerRankingUpdatedEvent
  1. Chris Conrads   Einzel 2:0  Doppel 1:0
  2. David Dahmen    Einzel 2:0  Doppel 1:0
  3. Ben Becker      Einzel 2:0  Doppel 1:0
  4. Finn Frings     Einzel 1:0  Doppel 1:0
  5. Emil Esser      Einzel 0:1  Doppel 1:0
  6. Anton Albers    Einzel 0:2  Doppel 1:0
lineup-service: automatic check of lineup B
  RANKING_UPDATED  COMPLETED / AI  verdict: CHANGE_SUGGESTED
  position 1: Anton Albers -> Chris Conrads
  position 2: Ben Becker -> David Dahmen
  position 3: Chris Conrads -> Ben Becker
  position 4: David Dahmen -> Finn Frings
  position 6: Finn Frings -> Anton Albers
  suggested singles: Chris Conrads, David Dahmen, Ben Becker, Finn Frings, Emil Esser, Anton Albers
  rationale: Interne Rankings zeigen die wahre Spielstärke (1 = stärkster). Anton und Emil haben schlechte Einzelbilanzen, daher werden sie ans Ende gestellt. Die Reihenfolge spiegelt nun die interne Rangfolge wider.
```

The whole demo took 50.5 s with the real model.

- The model sorts the planned players by the internal ranking; before any result it keeps the planned order.
  The answer is not deterministic: equal players (2:0 or 1:0) were ordered differently in different runs.
- Time from request to completed check (one laptop, single runs, result simulated via Kafka):

  | Path | Measured |
  |---|---|
  | `POST /llm/lineup-recommendations` directly, 8 candidates with statistics | 4.3–8.1 s |
  | `kafka`: UC2 before the result / UC1 / UC2 after the result | 3.1 / 16.7 / 17.9 s; three more UC2 checks 9.1–12.1 s |
  | `sync-http` with the default read timeout 10 s | UC1 and UC2 after the result: fallback after exactly 10.0 s ("KI-Dienst nicht erreichbar") |
  | `sync-http` with `HTTP_CLIENT_READ_TIMEOUT=30s` | 9.3 / 14.5 / 12.2 s, all AI |

- The checks are close to the 20 s deadline of `kafka`/`async-http`. If fallbacks appear, raise
  `LINEUP_RECOMMENDATION_TIMEOUT` (and for `sync-http` `HTTP_CLIENT_READ_TIMEOUT`) in `.env`; llm-service itself
  gives up after `KI_CONNECT_READ_TIMEOUT` (30 s). The `sync-http` result confirms the finding of the
  [coupling report](../exercise-5/coupling-report.md): the read timeout throws a valid but slow answer away.

Variants:

| What | How |
|---|---|
| start UC1 without match-service (simulated event) | `PROVIDER=kafka docs/workflows/examples/publish-match-result.sh <teamId> <matchId> <p1> … <p6>` |
| start UC1 without Kafka on the match side | `PROVIDER=http docs/workflows/examples/publish-match-result.sh <teamId> <matchId> <p1> … <p6>` |
| UC2 only | `curl -X POST localhost:8083/lineups/<id>/checks -H 'Content-Type: application/json' -d '{"requestedBy":"<playerId>"}'` |
| suggestions via MQTT | `MESSAGING_PROVIDER=mqtt docker compose up -d --no-deps lineup-service`, then `docker compose exec mosquitto mosquitto_sub -v -t 'matchday/lineup/+/events/lineup-change-suggested'` |
| other coupling to the AI service | `LINEUP_ADVISOR_MODE=sync-http\|async-http docker compose up -d --no-deps lineup-service` |
| without ranking-service | `LINEUP_RANKING_SOURCE=none` (UC2 asks without statistics); UC1 needs `RANKING_UPDATES_ENABLED=true` |
| watch the events | kafka-ui http://localhost:8091, topics `match`, `ranking`, `lineup` |
