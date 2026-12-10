# MQTT Messaging Template & Integration Guide

Runnable Hexagonal Architecture template demonstrating asynchronous pub/sub communication via **Eclipse Mosquitto (MQTT)**. Both publisher and subscriber slices live in `mqtt-template/` for local verification; split them across two core services and delete `mqtt-template/` before final submission.

---

## 1. MQTT Protocol Recap

MQTT is a lightweight publish-subscribe protocol where clients communicate exclusively through a central broker (**Smart Endpoints, Dumb Pipes**). Inserting a broker splits synchronous service chains into independent architectural quanta through **space** (topics instead of URLs), **time** (offline buffering), and **synchronization** (non-blocking) decoupling.

| Mechanism | Configuration in This Project | Purpose |
| :--- | :--- | :--- |
| **Topic Tree** | `matchday/<context>/<id>/events/<event>` (wildcards `+`, `#`) | General-to-specific API design; lowercase, no leading `/`, no mutable values. |
| **Delivery Guarantee** | **QoS 1** (at-least-once) + **Idempotent Receiver** (`eventId`) | Achieves end-to-end **effectively-once** processing without QoS 2 overhead. |
| **Persistent Sessions** | `cleanSession=false`, unique `clientId`, `persistence true` | Buffers QoS 1 messages while a consuming service is offline. |
| **Retained & LWT** | `retained=true` + Last Will on `.../status`; `retained=false` on events | Tracks service online/offline status without replaying stale business events. |
| **Mosquitto 2.x Docker** | `listener 1883 0.0.0.0` + `allow_anonymous true` *(dev only)* | Allows container-to-container access (Mosquitto defaults to `localhost` only). |

---

## 2. Template Architecture & File Roles

All dependencies point inward—`domain/`, `port/`, and `application/` have zero MQTT or Jackson imports.

```text
REST / Trigger ──► Input Port ──► Application Service ──► PublishEventPort
                                                                │
                                                  MqttEventPublisherAdapter (JSON DTO, QoS 1)
                                                                │
                                                        [Mosquitto Broker]
                                                                │
                                                  MqttEventSubscriberAdapter (ACL + Idempotency + DLQ)
                                                                │
                                                          Input Port ──► Application Service
```

| File / Folder | Hexagonal Role | Target Service | Responsibility |
| :--- | :--- | :--- | :--- |
| `mosquitto/config/mosquitto.conf` | Shared Infra | Repo root | Opens port `1883` inside Docker and enables broker disk persistence. |
| `port/out/PublishEventPort.java` | Outbound Port | **Service A (Pub)** | Technology-agnostic contract (implemented by MQTT now, Kafka later). |
| `adapter/out/messaging/NoOpEventPublisher.java` | Fallback Adapter | **Service A (Pub)** | Active when `messaging.provider=none` so `mvn test` passes offline. |
| `adapter/out/messaging/mqtt/MqttEventPublisherAdapter.java` | Outbound Adapter | **Service A (Pub)** | Maps domain event → CloudEvents-style JSON DTO; publishes with QoS 1 & LWT. |
| `adapter/in/messaging/mqtt/MqttEventSubscriberAdapter.java` | Inbound Adapter | **Service B (Sub)** | Subscribes with `cleanSession=false`, ignores unknown JSON fields (Tolerant Reader), deduplicates by `eventId`, maps DTO → domain (ACL), and routes invalid payloads to `matchday/dlq/...`. |
| `adapter/in/web/TemplateTestController.java` | Test Harness | Template only | Local REST trigger/inspector (`POST /template/publish`, `GET /template/received`). |

---

## 3. Adapting to Two Existing Core Services

1. **Shared Infrastructure (`docker-compose.yml`):** Move the `mosquitto` service (with healthcheck and `mosquitto-data` volume) into your main `docker-compose.yml`. Add `MESSAGING_PROVIDER=${MESSAGING_PROVIDER:-mqtt}`, `MQTT_BROKER_URL=tcp://mosquitto:1883`, and `depends_on: { mosquitto: { condition: service_healthy } }` to both core services.
2. **Dependencies & Properties:** Add `org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5` to both `pom.xml` files. In each `application.properties`, set a **unique** `spring.application.name` (used for `mqtt.client.id` to avoid disconnect loops) and default `messaging.provider=${MESSAGING_PROVIDER:none}`.
3. **Service A (Publisher):** Copy `PublishEventPort`, `NoOpEventPublisher`, and `MqttEventPublisherAdapter`. Adapt the DTO to your Published Language (Event-Carried State Transfer) and invoke the port in the application service **only after** persisting the aggregate state change.
4. **Service B (Consumer):** Copy only `MqttEventSubscriberAdapter`. Point `topicFilter` to Service A's topic, translate the DTO into Service B's domain model inside `handleMessage(...)`, and call Service B's existing `port/in` use case. Ensure the handler is idempotent.
5. **Cleanup:** Remove `mqtt-template/` and `docker-compose.mqtt-template.yml` once both real services pass end-to-end verification.

---

## 4. Docker Commands to Run & Verify (Two-Service Setup)

Replace `<service-a>` (publisher) and `<service-b>` (subscriber) with your actual Compose service names (e.g., `match-service` and `ranking-service`).

### Start & Check Health
```bash
# Build and start Mosquitto + both core services
docker compose up -d --build

# Verify all containers are running and mosquitto is "(healthy)"
docker compose ps
```

### Verify Broker Connections in Logs
```bash
# Stream logs for Mosquitto and both services
docker compose logs -f --tail=50 mosquitto <service-a> <service-b>
```
**What to look for:**
* `mosquitto`: `mosquitto version 2.x running` and `Opening ipv4 listen socket on port 1883` (no repeated client disconnect/reconnect loops, which would indicate duplicate `mqtt.client.id` values).
* `<service-a>`: `MQTT Publisher connected to tcp://mosquitto:1883 as <service-a>-pub`.
* `<service-b>`: `MQTT Subscriber connected to tcp://mosquitto:1883 and subscribed to '<topic-filter>' (QoS 1)`.

### Watch Live Events & Retained Status
```bash
# Open in a second terminal before triggering Service A's REST endpoint
docker exec -it mosquitto mosquitto_sub -t 'matchday/#' -q 1 -v
```
**What to look for:**
* Immediate retained `matchday/<context>/status online` message on subscribe.
* When you trigger Service A via REST, the JSON integration event appears on `matchday/<context>/<id>/events/<event>`, and Service B's `GET` endpoint reflects the updated state without any HTTP call between them.

### Verify Resilience & Decoupling
```bash
# 1. Time decoupling (offline queueing): stop consumer, trigger Service A, restart consumer
docker compose stop <service-b>
# ... trigger event on <service-a> via REST ...
docker compose start <service-b>
# Confirm <service-b> processes the queued QoS 1 message on reconnect

# 2. Dead Letter Channel (poison message isolation)
docker exec -it mosquitto mosquitto_pub -t "matchday/<context>/test-id/events/broken" -m "not-json" -q 1
# Confirm payload appears on "matchday/dlq/..." in mosquitto_sub and <service-b> stays up
```

### Stop & Reset
```bash
# Stop and remove containers (keeps persisted Mosquitto session volume)
docker compose down

# Stop and also wipe persisted Mosquitto data/sessions for a clean slate
docker compose down -v
```