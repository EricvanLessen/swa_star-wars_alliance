# Exercise 7 – executable workflows in Operaton (lineup-service)

lineup-service runs an **embedded Operaton engine** (Spring Boot starter). Three executable BPMN models are deployed from
[`lineup-service/src/main/resources/bpmn`](../../lineup-service/src/main/resources/bpmn). Kafka events start them;
service tasks call the existing use cases (in-ports), and team members decide in the Operaton **Tasklist**.

| Process (key) | Model | Preview | Started by |
|---|---|---|---|
| `LineupProposalProcess` – propose a lineup after the availabilities are in | [lineup-proposal.bpmn](../../lineup-service/src/main/resources/bpmn/lineup-proposal.bpmn) | [SVG](executable/lineup-proposal.svg) | Kafka `All_Availabilities_Submitted` (availability-service, topic `lineup`) |
| `LineupCheckAfterRankingProcess` – check planned lineups after a ranking update (UC1) | [lineup-check-after-ranking.bpmn](../../lineup-service/src/main/resources/bpmn/lineup-check-after-ranking.bpmn) | [SVG](executable/lineup-check-after-ranking.svg) | Kafka `PlayerRankingUpdatedEvent` (ranking-service, topic `ranking`) |
| `AwaitLineupRecommendationProcess` – wait for the asynchronous AI answer | [await-lineup-recommendation.bpmn](../../lineup-service/src/main/resources/bpmn/await-lineup-recommendation.bpmn) | [SVG](executable/await-lineup-recommendation.svg) | call activity of both processes above |

The non-executable diagrams in [use-cases.md](use-cases.md) still describe the choreography *between* the services.
The models here are the orchestration *inside* lineup-service.

## Requirements of Exercise 7

| Requirement | Where |
|---|---|
| Operaton as workflow engine | embedded engine 1.1.5 in lineup-service (`pom.xml`, `application.properties`) |
| at least two workflows | `LineupProposalProcess`, `LineupCheckAfterRankingProcess` (+ reused `AwaitLineupRecommendationProcess`) |
| invoke services | every service task calls an in-port of lineup-service; these use player-service, ranking-service and llm-service (REST/Kafka) |
| react to Kafka events | message start events, started by `LineupKafkaListener` and `RankingUpdatedKafkaListener` |
| user tasks | "Review proposed lineup", "Decide on suggested change" (generated forms, Tasklist) |
| gateways | XOR gateways (approved?, change suggested?, …), event-based gateway (AI answer vs. timer) |
| compensation | "Withdraw proposed lineup" compensates "Propose lineup" when the review deadline passes |
| timer / business exception | review deadline (boundary timer), AI waiting time (timer in the event-based gateway), BPMN errors `TEAM_NOT_FOUND`, `LINEUP_NOT_POSSIBLE`, `INVALID_DECISION` |

## The models

![LineupProposalProcess](executable/lineup-proposal.svg)

**LineupProposalProcess.** One instance is created per match and team; the business key is `matchId:teamId`.

1. **Load squad** reads the squad from player-service.
   - It is `asyncBefore`, so the Kafka listener only starts the instance. A technical failure is retried 3 times (`R3/PT10S`).
   - An unknown team throws `TEAM_NOT_FOUND`.
2. **Load player ranking** reads the internal ranking. If ranking-service is unavailable, the step uses an empty ranking.
3. **Request AI lineup suggestion** starts a `LineupRecommendation`.
   - Too few available players throws `LINEUP_NOT_POSSIBLE`.
4. **Await AI recommendation** is the call activity, see below.
5. **Propose lineup** stores the suggestion as a `PROPOSED` lineup.
   - It is `asyncBefore`, so it does not run on the Kafka reply thread.
   - If there is already a lineup for the match (rule R1), it throws `LINEUP_NOT_POSSIBLE`.
6. **Review proposed lineup** is a user task for the group `captains`.
   - The form shows the lineup with player names and the AI rationale.
   - The reviewer enters their player id and decides `approved` (and optionally gives a rejection reason).
   - Approved leads to **Confirm lineup**: the four-eyes review by `reviewerId` (rule R6), then the confirmation by the proposer. This publishes `LineupConfirmed` over Kafka/MQTT, which triggers the notification (e-mail).
   - Not approved leads to **Reject lineup**.
   - If the decision is not valid (e.g. the reviewer is the proposer), the step throws `INVALID_DECISION`. The flow goes back to the review, and the form shows the error.
7. **Review deadline** (`LINEUP_REVIEW_DEADLINE`, default `PT10M`) is an interrupting timer on the user task.
   - It throws a compensation event, and **Withdraw proposed lineup** undoes "Propose lineup" (the lineup is rejected with a reason).
   - This is the business compensation of a completed step (Lecture 11, saga).

![LineupCheckAfterRankingProcess](executable/lineup-check-after-ranking.svg)

**LineupCheckAfterRankingProcess (UC1).**

1. **Start AI checks of planned lineups** calls `CheckLineupsAfterRankingUpdateUseCase`. This starts one AI check per open lineup of the team.
2. If no lineup is open, the process ends.
3. Otherwise a **sequential multi-instance subprocess** handles one check after the other:
   - await the AI answer;
   - evaluate the verdict;
   - if a change is suggested, the user task **Decide on suggested change** shows the position changes.
4. Accepting the change in that task leads to **Apply suggested lineup**: the planned lineup is rejected and the suggested one is proposed. It then has to be reviewed again (HTTP/REST or the proposal flow).
5. If the lineup was changed in the meantime, the step throws `LINEUP_NOT_POSSIBLE`, and the check ends without a change.

![AwaitLineupRecommendationProcess](executable/await-lineup-recommendation.svg)

**AwaitLineupRecommendationProcess.**

- With `sync-http`, the recommendation is already complete, and the process ends immediately.
- With `async-http` or `kafka`, an **event-based gateway** waits for whichever comes first:
  - the message `LineupRecommendationCompleted`, correlated by `recommendationId`, or
  - the timer `LINEUP_RECOMMENDATION_WAIT` (default `PT30S`), which completes the recommendation with the rule-based fallback.
- The service itself already falls back after `LINEUP_RECOMMENDATION_TIMEOUT` (20 s). The timer is the safety net for a message that arrives before the process waits for it.

## Decision: embedded engine (not standalone)

We use the **embedded** engine (Operaton Spring Boot starter inside lineup-service). We do not run a standalone engine with external task workers.

- **Fit of the processes.** The workflows only orchestrate use cases of the lineup bounded context. The engine belongs to the service that owns the process (Lecture 11: *orchestration inside a service, choreography between services*). No other service has to know the engine.
- **Glue code is small.** Delegates call in-ports directly, in the same JVM and transaction.
  - A standalone engine would need external-task workers, REST polling and an extra container.
  - It would also need a deployment pipeline for the models.
- **Operations.** There is one container fewer in `docker-compose.yml`. Cockpit, Tasklist and the REST API are still available on port 8083.
- **Price.**
  - The engine scales with lineup-service, and its state lives in that service.
  - The engine database is an in-memory **H2** (`OPERATON_DB_URL`), like the in-memory lineup repositories, so a restart loses running instances.
  - For production, `OPERATON_DB_URL` can point to a PostgreSQL instance.
- **Version.**
  - Operaton 2.x requires Spring Boot 4. That is why the engine was disabled on `stage`: lineup-service ran Boot 3.4 with Operaton 2.2.2.
  - We use **Operaton 1.1.5**, the version line for Spring Boot 3.5, and raised lineup-service to Boot **3.5.16**. The other services stay as they are.

## Glue-code patterns

| Pattern | Implementation |
|---|---|
| Event → process start (message start event) | Kafka listeners call `runtimeService.startProcessInstanceByMessage(...)`: `LineupKafkaListener` → `All_Availabilities_Submitted` and `RankingUpdatedKafkaListener` → `PlayerRankingUpdatedEvent`. Both listeners are **idempotent receivers** (message id). If the engine is disabled (profile `no-workflows`), the ranking listener keeps its direct use-case call. |
| Service task = driving adapter | The delegates in `adapter/in/flow` (`JavaDelegate`, referenced as `${beanName}`) translate process variables into commands of the in-ports. The domain and application layers do not know Operaton (hexagonal architecture). |
| Message correlation for asynchronous answers | Out-port `NotifyRecommendationCompletedPort`, called by `LineupRecommendationService` when a recommendation completes. `OperatonRecommendationCompletedAdapter` correlates `LineupRecommendationCompleted` by the process variable `recommendationId`. Without an engine, `NoOpRecommendationCompletedAdapter` is used. |
| Business exception → BPMN error | Delegates catch `DomainException` and throw `BpmnError` (`FlowVariables.ERROR_*`). Boundary error events model the business alternative. |
| Technical failure → retry | `asyncBefore` + `failedJobRetryTimeCycle` (`R3/PT10S`). After the retries, an incident is shown in Cockpit. |
| Compensation | `Withdraw proposed lineup` (`isForCompensation`), linked to the compensation boundary event of "Propose lineup", triggered by the compensation throw event after the deadline. |
| Configurable timers | Bean `lineupWorkflow` (`${lineupWorkflow.reviewDeadline}`) reads ISO-8601 durations from the environment. |
| Process variables | Ids are stored as strings (readable in Cockpit, usable for correlation). Squad and ranking are stored as Spin JSON. Readable texts for the forms come from `LineupTexts`. |
| Reuse | `AwaitLineupRecommendationProcess` is a call activity in both processes. |

**Simplification:** player-service has no captain role. The workflow treats the **first squad member** as captain (proposer). It suggests the **second** member as reviewer, and the reviewer can change that in the form. The user tasks use the candidate group `captains`. The demo user sees them through the filter "All tasks".

## Demo

```bash
docker compose up -d --build            # LINEUP_REVIEW_DEADLINE=PT1M for a short compensation demo
```

1. Open the Tasklist and Cockpit at <http://localhost:8083/operaton/app/> and log in as `demo` / `demo`. The REST API is at `http://localhost:8083/engine-rest`.
2. Trigger the proposal. Either:
   - follow the normal flow: availability-service publishes `All_Availabilities_Submitted` when all availabilities of the next match are in (or after `POST /availabilities/deadlines/trigger`); or
   - publish the event yourself. Add `LINEUP_SQUAD_SOURCE=dummy` to use the dummy team `11111111-1111-1111-1111-000000000001`:

```bash
M=$(uuidgen); T=11111111-1111-1111-1111-000000000001
P='"22222222-2222-2222-0001-000000000001","22222222-2222-2222-0001-000000000002","22222222-2222-2222-0001-000000000003","22222222-2222-2222-0001-000000000004","22222222-2222-2222-0001-000000000005","22222222-2222-2222-0001-000000000006","22222222-2222-2222-0001-000000000007"'
printf 'type:All_Availabilities_Submitted\t%s\t{"type":"All_Availabilities_Submitted","id":"%s","source":"availability","specversion":"1.0","correlationid":"%s","data":{"id":"%s","availabilitySubmitted":[{"id":"%s","teamId":"%s","availablePlayers":[%s],"notSurePlayers":[]}]}}\n' \
  "$M" "$(uuidgen)" "$M" "$(uuidgen)" "$M" "$T" "$P" \
| docker compose exec -T kafka kafka-console-producer --bootstrap-server kafka:8080 --topic lineup \
    --property parse.headers=true --property parse.key=true --property key.separator=$'\t'
```

3. In Cockpit, the instance waits in *Await AI recommendation* until llm-service answers (or until the fallback after 20 s).
4. In the Tasklist, the task **Review proposed lineup** appears. Approve it and enter the second squad member as reviewer.
   - The lineup is then `CONFIRMED` (`GET /lineups?matchId=$M`), and `LineupConfirmedEvent` is published on topic `lineup`, which starts the notification.
   - If you do nothing until the deadline, the proposal is withdrawn (compensation).

Verified on 2026-12-07 with Docker Compose (Kafka, Mosquitto, lineup-service, no llm-service):

- the event started the instance;
- after 20 s the fallback completed the recommendation, and the message correlation continued the instance;
- the review task was completed through `/engine-rest/task/{id}/submit-form`;
- the lineup was `CONFIRMED`, and `LineupConfirmedEvent` was on Kafka.

### Full calendar-to-email test

In a separate Compose run on 2026-12-07, all eight application services were running with the real player, availability and ranking clients, `LLM_PROVIDER=mock` and local Mailpit:

1. Imported a CSV fixture for the seeded team `Alemannia Aachen IV` using `POST /calendar/import`. The import event opened an availability request automatically, without a manual Kafka event or deadline trigger.
2. Submitted `AVAILABLE` for all ten players via `PUT /availabilities/{matchId}/players/{playerId}`. The availability service started the lineup flow via Kafka, and the reply from llm-service completed the recommendation without the fallback.
3. Approved the Operaton review task and verified `CONFIRMED` on `GET /lineups?matchId=…`.
4. Checked the notification history for that match and the inbox in Mailpit: each of the ten players received exactly one lineup confirmation via SMTP. No external mail was sent.

The separate schedule announcement from the calendar import was sent twice per recipient, a pre-existing issue. This did not duplicate the lineup confirmations.

## Tests

[`LineupWorkflowsTest`](../../lineup-service/src/test/java/de/rwth/matchday/lineup/adapter/in/flow/LineupWorkflowsTest.java) runs the deployed models in the engine (H2, dummy squad, fallback instead of AI). The job executor is turned off, so the test runs the async steps and the timer itself. It covers:

- approve → confirmed;
- invalid decision → back to the review → reject;
- deadline → compensation;
- too few players → no lineup;
- ranking update with and without a planned lineup.

```bash
cd lineup-service && mvn test
```

## Limits

- The path "change suggested → decide → apply" in the check process needs a real AI answer: the fallback always keeps the planned lineup. That path is covered by the domain tests, but not by a workflow test.
- `SPRING_PROFILES_ACTIVE=mockup,no-workflows` switches the engine off (`application-no-workflows.properties`). lineup-service then behaves as before (REST and the ranking listener without workflows; availability events are only logged).
- The engine state is in memory (H2). Running instances are lost when the container restarts.
