# LLM Service (Matchday)

Spring Boot 3.4.5 / Java 21 service that wraps a language model behind a hexagon
(`port/out/LanguageModelPort`). Two use cases:

- **Lineup advice** for lineup-service: ranks the candidates of a team by playing strength.
  The answer is only a suggestion – lineup-service validates it against the rules and falls back
  to the squad order if the answer is invalid or late (see [docs/exercise-5/coupling-report.md](../docs/exercise-5/coupling-report.md)).
  Candidates may carry the internal ranking (rank, singles/doubles W:L); with `plannedSingles` the request is a
  check of a planned lineup and the model is told to keep it unless the balance clearly justifies a change
  ([docs/workflows/use-cases.md](../docs/workflows/use-cases.md)).
- **Match report**: short German match report from result data.

## Run

```sh
docker compose up -d --build llm-service     # localhost:8086, mock provider
mvn test                                     # 15 tests
```

## REST API

| Method and path | Body | Response |
|---|---|---|
| `POST /llm/lineup-recommendations` | `{matchFormat, playersNeeded, candidates:[{playerId, name, rank?, singlesWins?, singlesLosses?, doublesWins?, doublesLosses?}], plannedSingles?:[ids]}` | 200 `{ranking:[ids], rationale}` (synchronous) |
| `POST /llm/lineup-recommendation-jobs` | same | 202 `{jobId, status:"PENDING", …}` + `Location` |
| `GET /llm/lineup-recommendation-jobs/{jobId}` | – | `{jobId, status: PENDING/DONE/FAILED, result, error}` (polling, used by `LINEUP_ADVISOR_MODE=async-http`) |
| `POST /llm/match-reports` | `{team, opponent, date, ownGames, opponentGames, highlights:[…]}` | 200 `{text}` |
| `POST /llm/match-reports/from-match/{matchId}` | – | 200 `{text}`, data from match-service `GET /matches/{id}/report-data` |

Reports read from Match Service omit the date if it is not supplied. A direct `POST /llm/match-reports` still requires a date.

Kafka (when `MESSAGING_KAFKA_ENABLED=true`, used by `LINEUP_ADVISOR_MODE=kafka`): consumes
`RecommendLineupCommand` on `lineup-advice-requests`, answers `LineupRecommendedEvent`/`LineupRecommendationFailedEvent`
on `lineup-advice-replies` (key = recommendation id, type in header `type`). Contract: [docs/exercise-5/asyncapi.yaml](../docs/exercise-5/asyncapi.yaml).

```sh
curl -s -X POST localhost:8086/llm/match-reports -H 'Content-Type: application/json' \
  -d '{"team":"Tivoli Herren 1","opponent":"TTC Würselen","date":"2026-12-05","ownGames":9,"opponentGames":5,"highlights":["Doppel 1 gewinnt im fünften Satz"]}'
```

## Providers

| `LLM_PROVIDER` | Behaviour |
|---|---|
| `mock` (default) | offline and deterministic; every answer starts with `[MOCK – KEINE KI-ANTWORT]`. Lineup advice keeps the given order; if the candidates have a ranking they are sorted stably by singles balance. With `plannedSingles` the available planned players are sorted that way and unavailable ones are replaced by the next candidates. `LLM_MOCK_DELAY_MS` simulates a slow model. |
| `kiconnect` | KI:connect.NRW, OpenAI-compatible `POST {base-url}/chat/completions` with `Authorization: Bearer <key>` |

### KI:connect.NRW key (RWTH)

1. Log in at https://chat.kiconnect.nrw/app with RWTH single sign-on.
2. Click your name (bottom left) → **API Key Management** → **Create Key**.
3. Put it into the untracked `.env` next to `docker-compose.yml` (template: `.env.example`) – **never commit it**:

   ```sh
   LLM_PROVIDER=kiconnect
   KI_CONNECT_API_KEY=<your key>
   KI_CONNECT_MODEL=gpt-oss-120b   # the model id, not the display name "OpenAI GPT OSS 120B"
   ```

   The ids your key may use:

   ```sh
   curl -s -H "Authorization: Bearer $KI_CONNECT_API_KEY" https://chat.kiconnect.nrw/api/v1/models
   ```

4. `docker compose up -d llm-service`

A wrong model name gives HTTP 503 "KI:connect ist nicht erreichbar"; the log of llm-service shows the real
cause (`404 … model_not_found`).

Keys are valid for one month and are extended when you log in to the web UI (otherwise "Rotate").
The quota is shared with the web UI and parallel requests per person are limited.
Documentation: [RWTH IT Center – KI:connect.NRW API](https://help.itc.rwth-aachen.de/en/service/1808737e10424937b76e564ed15d8028/article/4f07ebbbc8c4477a8db9baa441494941/).

| Property (env) | Default |
|---|---|
| `ki.connect.base-url` (`KI_CONNECT_BASE_URL`) | `https://chat.kiconnect.nrw/api/v1` |
| `ki.connect.read-timeout` (`KI_CONNECT_READ_TIMEOUT`) | `30s` |
| `match.service.url` (`MATCH_SERVICE_URL`) | `http://localhost:8082` |
| `messaging.kafka.enabled` (`MESSAGING_KAFKA_ENABLED`) | `false` (compose: `true`) |
