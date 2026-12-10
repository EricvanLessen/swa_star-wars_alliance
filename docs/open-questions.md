# Open questions

★ = blocks the merge into `stage` or the next exercise sheet. "Today" = what the code does until it is decided.
Background: [rules.md](rules.md), [from-lennard.md](from-lennard.md), [details.md](details.md).

## Team

1. ★ Who reviews `lineup-ranking-workflows` before the MR into `stage`?
2. ~~Sheets 6/7: is BPMN only modelled, or executed in Operaton?~~ Sheet 7 requires execution: lineup-service now
   runs an embedded Operaton engine with executable models ([workflows/operaton.md](workflows/operaton.md)).
   Between the services it stays a choreography over Kafka. Please review: [ex7-changes.md](ex7-changes.md).
3. Who fixes the bugs in [details.md](details.md#found-not-changed)? Today: none fixed, none blocks UC1/UC2.
4. player-service: should it store the order of the Mannschaftsmeldung (Q-TTR) and a captain role?
   Today R4 is not checked and every team member can request a check.
5. Who shows `LineupChangeSuggestedEvent` to the captain (UI/notification)? Today nobody consumes it.
6. Should all services use `kafka-common` instead of their own `Message` class?

## Lennard (match-service)

7. ★ Are our match-service changes OK ([from-lennard.md](from-lennard.md#changed-by-us-please-review))?
8. `SIX_PLAYER`: switch to the WO E 6.2 Sechser-Paarkreuz (16 games, 9 wins, Schlussdoppel after the singles)?
   Today 18 games / 10 wins, doubles first.
9. Draw: should `DRAW` be returned instead of `OPPONENT_WIN`?
10. `MatchCreatedEvent` and `CreateMatchCommand` use topic `lineup`. Move them to `match`? Who sends
    `CreateMatchCommand`? lineup-service does not.
11. `MatchControllerTest` and `MatchHttpIntegrationTest` test the old API (19 failures): update or delete?

## Murat

12. When is availability-service merged? lineup-service already has a client
    (`LINEUP_AVAILABILITY_SOURCE=availability-service`); today everyone counts as available.
