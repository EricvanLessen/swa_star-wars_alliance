# Exercise 5 – lineup-service, AI service, messaging

## Task mapping

| Task | Where |
|---|---|
| 1 – Lineup bounded context as a hexagon (domain, ports, adapters, tests) | `lineup-service/`, [../exercise-4/lineup-domain.md](../exercise-4/lineup-domain.md) |
| 2.1 – Messaging: API, message design, broker configuration | [messaging.md](messaging.md), [asyncapi.yaml](asyncapi.yaml) |
| 2.2 – Coupling lineup ↔ AI service: sync HTTP vs. async HTTP vs. Kafka | [coupling-report.md](coupling-report.md) |
| Review, match-service consumer guide | [review-notes.md](review-notes.md) |
| Follow-up: check the planned lineup after a match result / before the match (ranking-service) | [../workflows/use-cases.md](../workflows/use-cases.md) |
| Current rules, code taken over from Lennard, open questions, details | [../rules.md](../rules.md), [../from-lennard.md](../from-lennard.md), [../open-questions.md](../open-questions.md), [../details.md](../details.md) |

## Run

```sh
cp .env.example .env          # optional: KI:connect key, modes (never commit .env)
docker compose up -d --build
docs/exercise-5/examples/seed-and-demo.sh
```

| Service | Host port |
|---|---|
| player-service | 8081 |
| match-service | 8082 |
| lineup-service | 8083 |
| ranking-service | 8085 |
| llm-service | 8086 |
| Kafka (host listener) | 8090 (`kafka:8080` inside compose) |
| kafka-ui | 8091 |
| Mosquitto (MQTT) | 1883 |

## Switches (`.env` or environment)

| Variable | Values | Default (compose) |
|---|---|---|
| `LINEUP_ADVISOR_MODE` | `kafka`, `async-http`, `sync-http` | `kafka` |
| `MESSAGING_PROVIDER` | `kafka`, `mqtt`, `none` | `kafka` |
| `LINEUP_SQUAD_SOURCE` | `player-service`, `dummy` | `player-service` |
| `LINEUP_RANKING_SOURCE` | `ranking-service`, `none` | `ranking-service` |
| `LLM_PROVIDER` | `mock`, `kiconnect` | `mock` |
| `LLM_MOCK_DELAY_MS` | milliseconds (slow-model experiments) | `0` |

Change a mode for one service only (otherwise compose also recreates its dependencies):

```sh
LINEUP_ADVISOR_MODE=async-http docker compose up -d --no-deps lineup-service
```

## Scripts and sample data (`examples/`)

| Script | Purpose |
|---|---|
| `seed-and-demo.sh` | creates team "Herren 1" (SIX_PLAYER, 8 players) in player-service, a match in match-service, requests a recommendation, then propose → review → confirm. Prints the ids. |
| `publish-test-event.sh kafka\|mqtt [matchId]` | publishes `lineup-confirmed-event.json` directly to the broker – for testing a consumer without lineup-service |
| `measure-recommendation.sh` | timing of `POST /lineup-recommendations` until COMPLETED (used for the coupling report) |
| `lineup-confirmed-event.json` | a real event captured from topic `lineup` |

Watch the events:

```sh
docker compose exec kafka kafka-console-consumer --bootstrap-server kafka:8080 --topic lineup \
  --from-beginning --property print.key=true --property print.headers=true
docker compose exec mosquitto mosquitto_sub -t 'matchday/lineup/#' -v
```

Or open kafka-ui at http://localhost:8091.
