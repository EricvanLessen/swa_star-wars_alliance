# Exercise 5 – Task 2.1: Messaging (API, message design, broker configuration)

## Where we use asynchronous messaging – and why

| # | From → to | Message | Style | Why asynchronous |
|---|---|---|---|---|
| 1 | lineup → match | `LineupConfirmedEvent` | domain event (event-carried state transfer) | Confirming a lineup is a fact. lineup must not wait for (or fail because of) match-service; match-service may be down and catch up later (Kafka) or get it as soon as it is online again (MQTT with persistent session – see below). |
| 2 | lineup → llm | `RecommendLineupCommand` | command | An LLM answer takes seconds. The request survives an llm-service restart in Kafka. |
| 3 | llm → lineup | `LineupRecommendedEvent` / `LineupRecommendationFailedEvent` | reply event | Correlated with the command via `correlationid` and Kafka key. |

Synchronous HTTP stays where the caller needs the answer *now* and the data is owned by another service:
lineup reads the squad (`GET /teams/{id}`, `GET /players/{id}`) from player-service when a lineup is proposed.

Interaction 1 is implemented for **both** brokers (selected with `MESSAGING_PROVIDER=kafka|mqtt|none`),
interactions 2/3 use Kafka (`LINEUP_ADVISOR_MODE=kafka`, see the coupling report for the HTTP variants).

| Adapter | Direction | Kafka | MQTT |
|---|---|---|---|
| lineup `KafkaLineupEventPublisher` / `MqttLineupEventPublisher` | outgoing | ✔ | ✔ |
| lineup `LlmKafkaAdvisor` (command) | outgoing | ✔ | – |
| lineup `LlmAdviceKafkaListener` (reply, `adapter/in/llm`) | ingoing | ✔ | – |
| llm `LineupAdviceKafkaListener` | ingoing (+ reply out) | ✔ | – |
| match-service consumer for `LineupConfirmedEvent` | ingoing | open – see `review-notes.md` | open |

## Message design

### Envelope – CloudEvents 1.0, structured mode, JSON

All services use the same envelope (`common/Message`, identical fields to `Message` in branch
`kafka-database-schedule`):

| Field | Example | Meaning |
|---|---|---|
| `type` | `LineupConfirmedEvent` | message type (also sent as Kafka header `type`) |
| `id` | UUID | unique per message → consumers can deduplicate |
| `source` | `lineup` | producing service |
| `time` | `2026-11-29T17:50:19.841Z` | ISO-8601 UTC string |
| `datacontenttype` / `specversion` | `application/json` / `1.0` | CloudEvents attributes |
| `data` | object | payload, see below |
| `traceid` | UUID | follows a request across services (copied into replies) |
| `correlationid` | UUID | lineupId for events, recommendationId for command/reply |
| `group` | `matchday` | application |

### Payloads

`LineupConfirmedEvent.data` (full example: `examples/lineup-confirmed-event.json`):

```json
{
  "lineupId": "440837d3-…", "matchId": "69118baf-…", "teamId": "fe39e513-…", "format": "SIX_PLAYER",
  "singles": [{"position": 1, "playerId": "…"}, … 6 (or 4) entries],
  "doubles": [{"position": 1, "playerIds": ["…", "…"]}, … 3 (or 2) entries],
  "confirmedBy": "…", "confirmedAt": "2026-11-29T17:50:19.840Z"
}
```

Design decisions:
- **Event-carried state transfer**: the complete lineup is in the event, so match-service can create its
  individual matches (singles/doubles) without calling lineup-service back.
- **IDs instead of names**: player names are owned by player-service; no personal data is copied into the log.
- **Explicit positions** instead of relying on array order – robust and self-describing.
- **Published language** (strategic DDD): the payload is a separate record (`LineupConfirmedEventPayload`),
  not the domain object, so the domain model can change without breaking consumers.

`RecommendLineupCommand.data`: `{"matchFormat": "SIX_PLAYER", "playersNeeded": 6, "candidates": [{"playerId": "…", "name": "…"}]}`
`LineupRecommendedEvent.data`: `{"ranking": ["<playerId>", …], "rationale": "…"}`
`LineupRecommendationFailedEvent.data`: `{"status": "FAILED", "error": "…"}`

The same JSON bodies are used by the HTTP endpoints of llm-service, so all three interaction styles share one contract.

### Serialization

- Value: JSON text (Jackson), UTF-8, Kafka `StringSerializer`. Human readable in kafka-ui / `mosquitto_sub`,
  language independent, no schema registry needed for a student project. Downside: no schema enforcement –
  the contract is documented in `asyncapi.yaml` and checked by tests (`LineupEventPublisherTest`, `LlmAdviceMessagesTest`).
- Kafka key: `UUIDSerializer` (= the UUID as UTF-8 string, so any client can produce/consume it).
- Kafka header `type`: consumers can filter without parsing the JSON (`@Header("type")`).
- Unknown JSON fields are ignored by consumers (Jackson default in Spring Boot) → additive changes are compatible.

## Kafka configuration

| Decision | Value | Rationale |
|---|---|---|
| Image / mode | `confluentinc/cp-kafka:7.9.0`, KRaft, single node (broker + controller) | no ZooKeeper; pinned version instead of `latest` for reproducible builds |
| Listeners | `kafka:8080` (containers), `localhost:8090` (host), controller `8081` (container-internal only) | same ports as branch `kafka-database-schedule` |
| `CLUSTER_ID` | fixed | required by cp-kafka in KRaft mode |
| Replication | 1 (incl. `offsets`/`transaction state` topics) | only one broker; consumer groups do not work with the default RF 3 |
| Topics | `lineup`, `lineup-advice-requests`, `lineup-advice-replies`, 3 partitions each | created by the services (`NewTopic` beans) – no manual setup; 3 partitions allow 3 parallel consumers |
| Key | `lineup`: matchId; advice topics: recommendationId | all messages of one match (one recommendation) go to the same partition → ordered |
| Producer | `acks=all`, idempotence on, `max.block.ms=5000`, `delivery.timeout.ms=10000` | no duplicates from retries; fail fast instead of blocking 60 s if the broker is down |
| Consumer | own group per listener, `auto-offset-reset=earliest` | a new consumer group also gets messages sent before it existed |
| UI | kafka-ui on `localhost:8091` | inspect topics/messages |

## MQTT configuration

| Decision | Value | Rationale |
|---|---|---|
| Broker | `eclipse-mosquitto:2`, config from branch `availability_calender_service` (`mosquitto/config/mosquitto.conf`) | one broker setup for the group |
| Topic | `matchday/lineup/{matchId}/events/lineup-confirmed` | same layout as Murat's template `{prefix}/{aggregateId}/events/{event}`; consumers subscribe to `matchday/lineup/+/events/lineup-confirmed` |
| QoS | 1 (at least once) | an event must not be lost on the way; duplicates are possible → consumers deduplicate by `id`/`lineupId` |
| Retained | no | a retained message would be redelivered to every new subscriber as if it were new |
| Session | publisher: clean session, automatic reconnect | the publisher has no subscriptions to keep |
| Payload | same JSON envelope as Kafka | one consumer mapping for both brokers |

**Consumer hint (match-service):** to receive events that were published while match-service was offline, the
subscriber must use a fixed client id, `cleanSession=false` and QoS 1 (mosquitto has `persistence true`).
Messages published *before* the first subscription are never delivered – that is the main difference to Kafka.

## Delivery guarantees and known gap

The event is published **after** the confirmed lineup is stored. Publishing failures are logged and do not fail
the confirmation (measured in `coupling-report.md`). Without a database there is no transactional outbox yet, so
an event can be lost if the broker is down at that moment. Next step (Ex6, databases): transactional outbox +
relay. Consumers must be idempotent anyway (at-least-once on both brokers).
