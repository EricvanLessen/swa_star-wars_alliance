#!/usr/bin/env bash
# Publishes the example LineupConfirmedEvent (lineup-confirmed-event.json) without running lineup-service,
# e.g. to develop the consumer in match-service.
#   ./publish-test-event.sh kafka [matchId]   -> topic "lineup", key = matchId, header type=LineupConfirmedEvent
#   ./publish-test-event.sh mqtt  [matchId]   -> topic matchday/lineup/{matchId}/events/lineup-confirmed, QoS 1
# Needs the compose stack (kafka / mosquitto containers) and python3.
set -euo pipefail
cd "$(dirname "$0")"

PROVIDER=${1:-kafka}
MATCH_ID=${2:-$(python3 -c 'import uuid; print(uuid.uuid4())')}

# same envelope as the real event; fresh id/time, chosen matchId, one line (console producer = one message per line)
EVENT=$(MATCH_ID="$MATCH_ID" python3 -c '
import json, os, uuid, datetime
e = json.load(open("lineup-confirmed-event.json"))
e["id"] = str(uuid.uuid4())
e["time"] = datetime.datetime.now(datetime.timezone.utc).isoformat().replace("+00:00", "Z")
e["data"]["matchId"] = os.environ["MATCH_ID"]
print(json.dumps(e, separators=(",", ":"), ensure_ascii=False))')

case "$PROVIDER" in
  kafka)
    printf 'type:LineupConfirmedEvent\t%s|%s\n' "$MATCH_ID" "$EVENT" | docker compose exec -T kafka \
      kafka-console-producer --bootstrap-server kafka:8080 --topic lineup \
      --property parse.headers=true --property parse.key=true --property 'key.separator=|'
    ;;
  mqtt)
    docker compose exec -T mosquitto mosquitto_pub -q 1 \
      -t "matchday/lineup/$MATCH_ID/events/lineup-confirmed" -m "$EVENT"
    ;;
  *) echo "usage: $0 kafka|mqtt [matchId]" >&2; exit 1 ;;
esac
echo "LineupConfirmedEvent for match $MATCH_ID published via $PROVIDER"
