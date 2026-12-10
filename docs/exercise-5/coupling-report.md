# Exercise 5 – Task 2.2: Coupling between lineup-service and the AI service

## Setup

**Use case:** `POST /lineup-recommendations {matchId, teamId}` – lineup-service loads the squad (player-service),
asks llm-service to rank the available players and builds a rule-conforming lineup from the ranking
(`LineupRules`). If no usable AI answer arrives, it uses a **fallback** (squad order).

The interaction style is an **adapter decision**. All three variants implement the same driven port
`LineupAdvisorPort`; the domain and application layer are identical. Switch with `LINEUP_ADVISOR_MODE`:

| Mode | lineup-service adapter | llm-service endpoint | Client sees |
|---|---|---|---|
| a) `sync-http` | `LlmSyncHttpAdvisor` waits for the answer (connect timeout 2 s, read timeout 10 s) | `POST /llm/lineup-recommendations` → 200 | `201 COMPLETED` |
| b) `async-http` | `LlmAsyncHttpAdvisor` starts a job; `LlmAdviceJobPoller` polls every 1 s | `POST /llm/lineup-recommendation-jobs` → `202` + `Location`; `GET …/{jobId}` | `202 PENDING`, then poll `GET /lineup-recommendations/{id}` |
| c) `kafka` | `LlmKafkaAdvisor` sends `RecommendLineupCommand`; `LlmAdviceKafkaListener` receives the reply | `LineupAdviceKafkaListener` | `202 PENDING`, then poll |

In b) and c) `RecommendationTimeoutScheduler` completes recommendations that are still pending after **20 s**
with the fallback (business deadline: a captain waits for the suggestion). Late or duplicate answers are ignored.

**Measurement:** `docker compose` on one laptop (WSL2), llm-service with the mock model; the LLM latency is
simulated with `LLM_MOCK_DELAY_MS`. One run per scenario – the numbers are indicative, not statistics.
Reproduce with `examples/seed-and-demo.sh` (data) and `examples/measure-recommendation.sh`.

## Results

| Mode | Scenario | Client request blocked | Result | Recommendation done after |
|---|---|---|---|---|
| a) sync-http | llm up, no delay | 0.42 s | AI | 0.48 s |
| a) sync-http | llm stopped | 2.06 s | FALLBACK | 2.12 s (connect timeout) |
| a) sync-http | llm answers after 15 s | **10.09 s** | FALLBACK | 10.18 s (read timeout – answer lost) |
| b) async-http | llm answers after 15 s | 0.18 s | **AI** | 15.72 s (+ up to 1 s polling delay) |
| b) async-http | llm answers after 25 s | 0.25 s | FALLBACK | 21.08 s (deadline 20 s) |
| b) async-http | llm stopped | 2.05 s | FALLBACK | 2.11 s (job cannot be started) |
| b) async-http | llm (15 s delay) restarted 3 s after the request | 0.48 s | FALLBACK | 7.49 s ("KI-Auftrag unbekannt" – job lost with the in-memory job store) |
| c) kafka | llm up, no delay | 0.07 s | AI | 0.67 s |
| c) kafka | llm stopped | 0.05 s | FALLBACK | 20.92 s (deadline 20 s) |
| c) kafka | llm restarted afterwards | – | buffered command processed, late reply ignored | – |

With the real model (KI:connect `gpt-oss-120b`, later run) a check with ranking statistics took 9–18 s: `sync-http`
fell back after the 10 s read timeout, `kafka` got the AI answer. Details: [use-cases.md](../workflows/use-cases.md#with-the-real-model-kiconnect-gpt-oss-120b).

Broker failures (messaging infrastructure, `MESSAGING_PROVIDER`):

| Scenario | Observation |
|---|---|
| Kafka down while a lineup is confirmed | Confirmation succeeds, event is lost and logged. **Found by this experiment:** `KafkaTemplate.send` throws synchronously when the producer cannot be created – before the fix the client got HTTP 500 although the lineup was stored as CONFIRMED. Fixed + regression test. |
| Mosquitto down while a lineup is confirmed | Confirmation succeeds after the MQTT connect timeout (demo 4.8 s instead of ~1 s), event lost and logged. |
| lineup-service starts in `kafka` mode while Kafka is down | Start fails (Kafka consumer cannot resolve the broker). With `restart: on-failure` the container restarted 4 times and came up as soon as Kafka was back. |
| Kafka outage while llm-service runs | llm-service reconnected automatically. |

## Findings by coupling facet (lecture 7 "Facets of coupling", lecture 8 "Decoupling via pub/sub")

**Synchronization coupling – does the caller block?**
a) The client request and a Tomcat thread in both services are blocked for the whole LLM latency. The read
timeout must be shorter than the client's patience, so a slow but valid answer (15 s) is thrown away.
b) and c) return in < 0.3 s and still use the 15 s answer – the deadline is a business decision (20 s), not a
technical read timeout.

**Temporal coupling – must both be running?**
a) and b) need llm-service at request time (fallback after 2 s if it is down). b) additionally needs it until the
job is fetched; jobs live in llm-service memory, so a restart loses them (measured: 404 → fallback after 7.5 s) and
llm-service became **stateful**. c) llm-service may be down: the command waits in Kafka and was processed after the restart.
But the time decoupling is limited by the 20 s deadline – the late reply was useless. Messaging moves the
temporal coupling to the broker: lineup-service now depends on Kafka (see start-up failure above).

**Space / location coupling – who knows whom?**
a) and b) need `LLM_SERVICE_URL`. c) only knows the broker and topic names; any number of llm-service instances
in the consumer group can answer (3 partitions → up to 3 in parallel). KI:connect limits parallel requests per
user, so the queue also works as **load leveling** – with HTTP, too many parallel calls would simply fail.

**Static coupling – what is needed to deploy and run?**
a) and b) need only HTTP. c) adds spring-kafka and a broker to the deployment (bigger architecture quantum).
All three share the same JSON contract (`LineupAdviceMessages` / `asyncapi.yaml`): **schema coupling remains**
with every style, asynchrony only removes the dynamic coupling.

**Semantic coupling and trust.** Both sides must agree on what a "ranking" is (strongest first, `playersNeeded`
entries). lineup-service treats the AI answer as untrusted input: `LineupRules.checkRanking` rejects unknown,
missing or duplicate players and falls back – the domain rules never depend on the LLM.

**Complexity.** a) one call + timeout. b) job resource, `Location` header, polling (interval = latency vs. load),
job store in llm-service. c) broker, topics, correlation id, reply listener, deadline scheduler, idempotent
handling of late/duplicate replies.

## Conclusion

For an AI call that takes seconds and has a business deadline, **asynchronous** interaction is clearly better
than synchronous HTTP: nobody blocks, slow answers are still used, and the deadline is explicit.
Between b) and c) we prefer **c) Kafka**: no polling, no job state in llm-service, the request survives llm
restarts and the queue levels the load against the KI:connect limits. The price is the broker as new critical
infrastructure, which we mitigate with fail-fast producer timeouts, the fallback recommendation and a restart policy.
Synchronous HTTP stays useful for local development (`LINEUP_ADVISOR_MODE=sync-http`, no broker needed).
