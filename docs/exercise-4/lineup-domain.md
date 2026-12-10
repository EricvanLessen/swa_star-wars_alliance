# Lineup Service – domain model

Bounded context **Lineup** (Mannschaftsaufstellung) for the men's teams of Tivoli Aachen.
Rules source: DTTB Wettspielordnung (WO), sections E 4–6 and G 1–2 (WTTV).

## Ubiquitous language

| Term | Meaning |
|---|---|
| Lineup (Aufstellung) | The players of one team for one match: singles order + doubles pairs |
| Squad (Mannschaftsmeldung) | The players registered for a team (owned by player-service) |
| Match format | `SIX_PLAYER` (Paarkreuzsystem, WO E 6.2) or `FOUR_PLAYER` (Bundessystem, WO E 6.3.1) |
| Singles position | Position 1..n in the singles order |
| Doubles pair | Two players playing together; position 1..n/2 |
| Platzziffer | Sum of the singles positions of both doubles players (WO E 5.2) |
| Recommendation | A suggested lineup from the AI service or from the fallback rule |

## Aggregates

```
Lineup (aggregate root)                 LineupRecommendation (aggregate root)
 ├─ LineupId                             ├─ RecommendationId
 ├─ MatchId, TeamId (references by id)   ├─ MatchId, TeamId, MatchFormat
 ├─ MatchFormat                          ├─ candidates (available squad members)
 ├─ LineupComposition                    ├─ status PENDING → COMPLETED
 │   ├─ singles: List<PlayerId>          ├─ source AI | FALLBACK
 │   └─ doubles: List<DoublesPair>       ├─ LineupComposition (when completed)
 ├─ status PROPOSED → REVIEWED → CONFIRMED   └─ rationale
 │                 ↘ REJECTED ↙
 └─ proposedBy / reviewedBy / confirmedBy / rejectedBy (+ reason)
```

`LineupRules` is a stateless **domain service**: the same rules check a manual proposal and an AI recommendation.
`LineupConfirmed` is the **domain event** that leaves the bounded context (see `docs/exercise-5/messaging.md`).

## Business rules

| # | Rule | WO | Where | HTTP on violation |
|---|---|---|---|---|
| R1 | At most one non-rejected lineup per match | – | `LineupService.propose` | 409 |
| R2 | Number of singles players = team size: 6 (`SIX_PLAYER`) or 4 (`FOUR_PLAYER`) | E 6.2, E 6.3.1, G 1 | `LineupRules.checkComposition` | 422 |
| R3 | Only squad members, only available players, no player twice | E 4.1 | `LineupRules.checkComposition` | 422 |
| R4 | Singles in the order of the Mannschaftsmeldung | E 4.1 | **not enforced** – see gap below | – |
| R5 | n/2 doubles pairs, no player in two pairs; `SIX_PLAYER`: doubles 2 and 3 ordered by Platzziffer (tie: pair with the best placed player first), doubles 1 is free | E 5.2, E 5.5 | `LineupRules.checkDoubles` | 422 |
| R6 | Four-eyes principle: PROPOSED → REVIEWED by a *different* member → CONFIRMED only by the proposer; reject from PROPOSED or REVIEWED with a reason | – (club rule) | `Lineup.review/confirm/reject` | 409 / 422 |

### Known gap: R4 (singles order)

WO E 4.1 requires the singles order to follow the Mannschaftsmeldung (ranking by Q-TTR).
player-service stores team members as an unordered set without TTR values, so lineup-service cannot check it.
Decision (team agreement pending): the **reviewer** checks the order (R6). As soon as player-service offers an
ordered squad, `LineupRules.checkComposition` can enforce it. The fallback recommendation keeps the squad order;
the AI is asked to rank by playing strength but to keep the given order when it lacks information (it only gets
names today). With R4 enforced, a deviating AI ranking would be rejected by the rules and the fallback used.

### Simplifications

- Only lined-up singles players can play doubles. WO E 5.1 allows other players in the doubles.
- The full team size is required (Sollstärke). WO E 6.2 / 6.3 also allow a minimum strength (4 resp. 3 players).
- Substitutes (Ersatzspieler, WO E 4.1 "aufrücken") and the timing rules of E 4.2 / E 5.5 are not modelled.
- Werner-Scheffler and Braunschweiger systems (WO G 2.1, lower leagues) are not supported.

## Use cases (port/in)

| Use case | REST |
|---|---|
| `RequestLineupRecommendationUseCase` | `POST /lineup-recommendations` |
| `GetLineupRecommendationQuery` | `GET /lineup-recommendations/{id}` |
| `CompleteLineupRecommendationUseCase` | internal – AI answer or timeout |
| `ProposeLineupUseCase` | `POST /lineups` |
| `ReviewLineupUseCase` | `POST /lineups/{id}/review` |
| `ConfirmLineupUseCase` | `POST /lineups/{id}/confirmation` |
| `RejectLineupUseCase` | `POST /lineups/{id}/rejection` |
| `GetLineupQuery` | `GET /lineups/{id}`, `GET /lineups?matchId=` |

## Driven ports (port/out)

| Port | Adapter(s) |
|---|---|
| `LoadSquadPort`, `LoadPlayerNamesPort` | `PlayerServiceClient` (HTTP) or `DummyPlayerDataAdapter` |
| `LoadAvailabilityPort` | `UnknownAvailabilityAdapter` (everyone available) or `AvailabilityServiceClient` |
| `LineupAdvisorPort` | `LlmSyncHttpAdvisor`, `LlmAsyncHttpAdvisor`, `LlmKafkaAdvisor` |
| `PublishLineupEventPort` | `KafkaLineupEventPublisher`, `MqttLineupEventPublisher`, `NoOpLineupEventPublisher` |
| `Load/SaveLineupPort`, `Load/SaveRecommendationPort` | in-memory mockups (`@Profile("mockup")`) |
