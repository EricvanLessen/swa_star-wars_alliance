# Exercise 7 changes (one commit on `stage`)

This commit makes the Exercise 7 part runnable. Before it, no executable BPMN existed on any branch, and the
Operaton engine in lineup-service was switched off. Everything is in **one commit**, so it can be undone with
`git revert <commit>`. Details: [workflows/operaton.md](workflows/operaton.md).

## What did not work before

| Problem | Cause |
|---|---|
| Operaton was disabled (`operaton.bpm.enabled=false`) | lineup-service used Spring Boot 3.4.5, but Operaton 2.2.2 requires Spring Boot 4. The DataSource and Jersey autoconfigurations were excluded, so the engine could not start. |
| No executable process | All `.bpmn` files in `docs/workflows` are documentation (`isExecutable="false"`). Lennard's delegates in `adapter/in/flow` were not used by any model. |
| `All_Availabilities_Submitted` reached lineup-service but was only logged | The listener correlated a message that no process waited for. The payload field `availabilitySubmitted` (name used by availability-service) was not mapped, so the list was always empty. |
| Lennard's delegates did not fit the event | They expected two teams per match and a "relative rating" port. The availability event contains one team per entry. |

## What was changed

**lineup-service, build/config**

- `pom.xml`: Spring Boot **3.5.16**, Operaton **1.1.5** (the version line for Boot 3.5), H2 + `spring-boot-starter-jdbc`. The exclusions of Spring Boot from the Operaton starters were removed.
- `application.properties`: engine on by default (switch off with the profile `no-workflows`, see `application-no-workflows.properties`), admin `demo/demo`, H2 in memory, and the durations `LINEUP_REVIEW_DEADLINE` and `LINEUP_RECOMMENDATION_WAIT`.
- `docker-compose.yml`: `LINEUP_REVIEW_DEADLINE` for lineup-service.

**lineup-service, models and glue code**

- New: `src/main/resources/bpmn/` (3 executable models).
- `adapter/in/flow/`: the delegates for the service tasks.
  - Lennard's classes keep their names and are adapted to one team: `RetrieveTeamsAdapter`, `RetrieveRankingsAdapter`, `ProposeLineupAdapter`.
  - New: `ProposeSuggestedLineupAdapter`, `ConfirmLineupAdapter`, `RejectLineupAdapter`, `WithdrawLineupAdapter`, `CheckOpenLineupsAdapter`, `EvaluateCheckAdapter`, `ApplySuggestedLineupAdapter`, `LoadRecommendationStatusAdapter`, `CompleteOverdueRecommendationAdapter`, `FlowVariables`, `LineupWorkflow`, `LineupTexts`.
- `LineupKafkaListener`: starts one `LineupProposalProcess` per team in the event (message start event). It remains an idempotent receiver.
- `AllAvailabilitiesReceivedEventPayload`: `@JsonAlias("availabilitySubmitted")`, so the field name of availability-service is read.
- `RankingUpdatedKafkaListener`: when the engine is on, it starts `LineupCheckAfterRankingProcess`. Otherwise it calls the use case directly, as before.
- New out-port `NotifyRecommendationCompletedPort`, called by `LineupRecommendationService` when a recommendation completes.
  - The Operaton adapter correlates the waiting process instance.
  - Without the engine, a no-op adapter is used.

**Tests**

- New `LineupWorkflowsTest` (6 workflow tests in the engine) and `AllAvailabilitiesReceivedEventPayloadTest`.
- Two existing tests were adapted to the new constructor parameters.
- `mvn test` in lineup-service: **55 tests, all green**.

**Documentation**

- New: `docs/workflows/operaton.md` (models, engine decision, glue-code patterns, demo) and SVG previews in `docs/workflows/executable/`.
- `use-cases.md` and `open-questions.md` (question 2) point to the new models.

## Verified

- Unit and workflow tests (see above).
- lineup-service started as a jar:
  - Cockpit and Tasklist are available under `/operaton/app/`, and the REST API under `/engine-rest`.
  - The 3 process definitions are deployed.
  - Starting a process by message and completing the review task over REST gives a `CONFIRMED` lineup.
- Docker Compose (Kafka, Mosquitto, lineup-service, llm-service switched off):
  - The availability event on topic `lineup` started the workflow.
  - After 20 s the fallback completed the recommendation, and the message correlation continued the instance.
  - After the review, the lineup was `CONFIRMED`, and `LineupConfirmedEvent` was on Kafka.
- Full [Docker Compose run](workflows/operaton.md#full-calendar-to-email-test): CSV import opened the availability request automatically. After all ten players responded, Operaton used the recommendation from llm-service (mock provider over Kafka). After review, the lineup was `CONFIRMED` and Mailpit received exactly one lineup confirmation per player via SMTP.

## Still open / not tested

- The full run used the mock LLM provider and local Mailpit, not an external AI provider or mail server.
- The path "change suggested → decide → apply" needs a real AI answer, so there is no workflow test for it.
- There is no captain role in player-service. The workflow uses the first squad member as captain. It suggests the second member as reviewer, and the reviewer can change that in the form.
- The engine state is in memory (H2). Running instances are lost on restart, just like the lineups.
- Known, not changed:
  - A new calendar import sends the separate schedule announcement twice per recipient. The calendar service publishes `ScheduleImported` twice when the import creates a fixture. The lineup confirmation emails were not duplicated.
  - match-service sends `FinalMatchResultChangedEvent` as `{oldMatch, newMatch}`, which ranking-service does not understand.
  - Several services have no tests.

## Undo

- Everything: `git revert <commit>`.
- Only switch the engine off: `SPRING_PROFILES_ACTIVE=mockup,no-workflows` (engine, Cockpit/Tasklist and `/engine-rest` off; verified: app starts, `/engine-rest` → 404, `POST /lineup-recommendations` works). lineup-service then behaves as before the commit (REST and ranking listener without workflows).
