#!/usr/bin/env bash
# Dummy data + whole lineup flow against the running compose stack (docker compose up --build).
#   1. team "Herren 1" (SIX_PLAYER) with 8 players in player-service
#   2. a match in match-service (if it is running)
#   3. recommendation -> propose -> review -> confirm in lineup-service  => LineupConfirmedEvent
# Needs only curl and python3. Ports: player 8081, match 8082, lineup 8083.
set -euo pipefail

PLAYER=${PLAYER_URL:-http://localhost:8081}
MATCH=${MATCH_URL:-http://localhost:8082}
LINEUP=${LINEUP_URL:-http://localhost:8083}

json() { python3 -c "import json,sys; d=json.load(sys.stdin); print($1)"; }
post() { curl -sS -f -X POST "$1" -H 'Content-Type: application/json' -d "$2"; }

echo "== player-service: team + players"
TEAM=$(post "$PLAYER/teams" '{"name":"Herren 1","matchFormat":"SIX_PLAYER","active":true}' | json 'd["id"]')
echo "team      $TEAM"
# Players are created without teamId and then assigned via PUT /teams/members/{id}:
# on stage POST /players with a teamId fails with 500 (Player.isInTeam() is inverted for null),
# and PUT /teams/{teamId}/add/{memberId} fails with 500 (path variable name mismatch).
PLAYERS=()
for NAME in "Anton Albers" "Ben Becker" "Chris Conrads" "David Dahmen" "Emil Esser" "Finn Frings" "Georg Goertz" "Hannes Hilgers"; do
  ID=$(post "$PLAYER/players" "{\"name\":\"$NAME\",\"active\":true}" | json 'd["id"]')
  PLAYERS+=("$ID")
  echo "player    $ID  $NAME"
done
MEMBERS=$(printf '"%s",' "${PLAYERS[@]}")
curl -sS -f -X PUT "$PLAYER/teams/members/$TEAM" -H 'Content-Type: application/json' \
  -d "{\"members\":[${MEMBERS%,}]}" | json '"members   " + str(len(d["members"]))'

echo "== match-service: match"
MATCH_ID=$(post "$MATCH/matches" "{\"opponent\":\"TTC Würselen\",\"date\":\"2026-11-21\",\"teamId\":\"$TEAM\",\"venue\":\"HOME\",\"format\":\"SIX_PLAYER\",\"matches\":[]}" 2>/dev/null | json 'd["id"]' || true)
if [ -z "${MATCH_ID:-}" ]; then
  MATCH_ID=$(python3 -c 'import uuid; print(uuid.uuid4())')
  echo "match-service not reachable - using random match id"
fi
echo "match     $MATCH_ID"

echo "== lineup-service: recommendation"
REC=$(post "$LINEUP/lineup-recommendations" "{\"matchId\":\"$MATCH_ID\",\"teamId\":\"$TEAM\"}")
REC_ID=$(echo "$REC" | json 'd["id"]')
# async modes answer 202 PENDING - wait for the AI (or the fallback after the timeout)
for _ in $(seq 1 30); do
  STATUS=$(echo "$REC" | json 'd["status"]')
  [ "$STATUS" = "COMPLETED" ] && break
  sleep 1
  REC=$(curl -sS -f "$LINEUP/lineup-recommendations/$REC_ID")
done
echo "$REC" | json '"recommendation " + d["id"] + "  " + d["status"] + " / " + str(d["source"]) + "\n  " + str(d["rationale"])'

echo "== lineup-service: propose (by the 1st player) -> review (by the 2nd) -> confirm (by the 1st)"
BODY=$(echo "$REC" | python3 -c "import json,sys; d=json.load(sys.stdin); print(json.dumps({'matchId':d['matchId'],'teamId':d['teamId'],'proposedBy':'${PLAYERS[0]}','singles':d['singles'],'doubles':d['doubles']}))")
LINEUP_ID=$(post "$LINEUP/lineups" "$BODY" | json 'd["id"]')
post "$LINEUP/lineups/$LINEUP_ID/review" "{\"reviewedBy\":\"${PLAYERS[1]}\"}" | json '"lineup " + d["id"] + "  " + d["status"]'
post "$LINEUP/lineups/$LINEUP_ID/confirmation" "{\"confirmedBy\":\"${PLAYERS[0]}\"}" | json '"lineup " + d["id"] + "  " + d["status"]'

echo
echo "LineupConfirmedEvent for match $MATCH_ID was published (MESSAGING_PROVIDER of lineup-service)."
echo "Kafka: http://localhost:8091 (topic lineup) | MQTT: mosquitto_sub -t 'matchday/lineup/+/events/lineup-confirmed' -v"
