# Review notes – lineup-service, llm-service, messaging

Notes for the reviewer: what to read first, and how match-service can consume `LineupConfirmedEvent`.
Rules: [rules.md](../rules.md). Open questions: [open-questions.md](../open-questions.md). Bugs in existing code and
the match-service changes: [from-lennard.md](../from-lennard.md), [details.md](../details.md).

## Suggested reading order (lineup-service)

1. `domain/model/lineup/Lineup.java`, `LineupStatus.java` – aggregate and state machine
   (PROPOSED → REVIEWED → CONFIRMED, reject from PROPOSED/REVIEWED).
2. `domain/service/LineupRules.java` – rules R1–R6 (see [lineup-domain.md](../exercise-4/lineup-domain.md)).
3. `domain/model/recommendation/LineupRecommendation.java` – AI ranking vs. fallback (`completeWithAdvice`).
4. `port/in/*`, `port/out/*` – use cases and driven ports.
5. `application/service/LineupService.java`, `LineupRecommendationService.java`.
6. Adapters: `adapter/in/web`, `adapter/out/player`, `adapter/out/llm` (3 interaction styles),
   `adapter/out/messaging` (Kafka/MQTT publisher), `adapter/in/llm` (Kafka reply listener, HTTP job poller).
7. Tests: `src/test/...` (`mvn test`).

## Changes outside lineup-service/llm-service

Only match-service and `docker-compose.yml`, see [from-lennard.md](../from-lennard.md). player-service is unchanged
from `stage`. `.env` is git-ignored, `.env.example` is the template.

## Bug found and fixed in this branch

`KafkaLineupEventPublisher`: with Kafka down, `kafkaTemplate.send()` threw a synchronous
`KafkaException` ("Failed to construct kafka producer"). The lineup was already stored as
CONFIRMED but the client got HTTP 500. `send()` is now wrapped in try/catch and the failure is
logged (`LineupEventPublisherTest.kafkaFailureDuringSendDoesNotFailTheConfirmation`). Live check:
confirmation succeeds with Kafka stopped, the log shows an ERROR. The event is lost in that case –
see "Delivery guarantees and known gap" in [messaging.md](messaging.md) (no outbox).

## Known gaps and simplifications

- R4 (singles order by Mannschaftsmeldung) is not enforced because player-service has no ranking.
  Details and the other simplifications: [lineup-domain.md](../exercise-4/lineup-domain.md).
- lineup-service and ranking-service keep their state in memory (`*RepositoryMockup`); match- and player-service
  use MySQL (from `stage`).
- The MQTT ingoing adapter is missing until match-service consumes the event (guide below).

## Guide: consuming `LineupConfirmedEvent` in match-service

Contract: [asyncapi.yaml](asyncapi.yaml), example: [examples/lineup-confirmed-event.json](examples/lineup-confirmed-event.json).
The envelope has exactly the fields of `Message<T>` in `kafka-common`
(`de.rwth.matchday.common.kafka.messages.Message`, already used by match-service), so that class can be reused with
a new payload record:

```java
public record LineupConfirmedEventPayload(UUID lineupId, UUID matchId, UUID teamId, String format,
        List<Single> singles, List<Double> doubles, UUID confirmedBy, Instant confirmedAt) {
    public record Single(int position, UUID playerId) { }
    public record Double(int position, List<UUID> playerIds) { }
}
```

### Option A – Kafka (topic `lineup`)

Lennard's `MessageListener` already listens on `${matchday.topic-name:lineup}` with a UUID key and a
`type` header; add a second branch:

```java
} else if ("LineupConfirmedEvent".equals(messageType)) {
    Message<LineupConfirmedEventPayload> message = objectMapper.readValue(messagePayloadJson,
            new TypeReference<Message<LineupConfirmedEventPayload>>() {});
    applyLineupUseCase.apply(message.getId(), message.getData());   // new port/in use case
}
```

Needed config (already in match-service): `spring-boot-starter-kafka`,
`spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.UUIDDeserializer`,
value = `StringDeserializer` (default). Note: match-service on stage is Spring Boot 4.1.1, so Jackson 3
(`tools.jackson.databind.ObjectMapper`) like in Lennard's listener.

### Option B – MQTT (completes the MQTT ingoing adapter for Ex5 Task 2.1)

Start lineup with `MESSAGING_PROVIDER=mqtt`. Subscribe with Eclipse Paho
(`org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5`, same as lineup's publisher):

```java
MqttConnectOptions options = new MqttConnectOptions();
options.setAutomaticReconnect(true);
options.setCleanSession(false);          // broker keeps QoS-1 messages while match-service is down
MqttClient client = new MqttClient(brokerUrl, "match-service", new MemoryPersistence()); // fixed client id
client.connect(options);
client.subscribe("matchday/lineup/+/events/lineup-confirmed", 1, (topic, msg) -> {
    String json = new String(msg.getPayload(), StandardCharsets.UTF_8);
    // same parsing as in option A, the type is in the envelope ("type": "LineupConfirmedEvent")
});
```

`cleanSession=false` + fixed client id + QoS 1 is what makes the broker queue messages for an offline
subscriber (mosquitto has `persistence true`). QoS 1 means at-least-once.

### Mapping to the match domain

- Deduplicate by envelope `id` (or by `lineupId`): Kafka redelivers after a rebalance, MQTT QoS 1 can
  deliver twice.
- Check `matchId` exists and `teamId` matches the match's team; otherwise log and drop.
- `Match.addMatch` requires the **doubles first** (`domain/model/match/Match.java:72-87`: the first
  `matchFormat.amountOfDoubles()` slots must be `DOUBLE`, then `SINGLE`).
- Do **not** use the 4-argument `IndividualMatch` constructor: it calls `setFinalScores`, which needs
  3–5 set scores of a decided game (`domain/model/individualmatch/IndividualMatch.java:37`, `53`). Use
  `new IndividualMatch(MatchType.DOUBLE)` + `addPlayer(new Player(..))`.
- The event only contains *our* players. Which single plays against which opponent (Paarkreuz schedule)
  is still match-service's decision. Simplest first step: store the confirmed lineup on the match and
  create the 3 (6er) or 2 (4er) doubles from `doubles[]`.

### Testing without lineup-service

```sh
# publishes examples/lineup-confirmed-event.json with your matchId (random UUID if omitted)
docs/exercise-5/examples/publish-test-event.sh kafka [matchId]
docs/exercise-5/examples/publish-test-event.sh mqtt  [matchId]

# or the full flow: team + players + match + recommendation + propose/review/confirm
docs/exercise-5/examples/seed-and-demo.sh
```
