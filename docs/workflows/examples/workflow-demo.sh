#!/usr/bin/env bash
# Both use cases against the running compose stack (docker compose up -d --build), see ../use-cases.md
#   setup  team "Herren 1" (8 players), match A (played) with a confirmed lineup, match B (next) with a planned lineup
#   UC2    the captain asks the AI service whether the planned lineup of match B is good (no ranking yet)
#   UC1    result of match A is confirmed -> ranking-service updates the ranking -> lineup-service checks match B
#   UC2    the captain asks again - now with the internal ranking
# Needs curl, python3 and the kafka container. Ports: player 8081, match 8082, lineup 8083, ranking 8085.
set -euo pipefail
cd "$(dirname "$0")"

PLAYER=${PLAYER_URL:-http://localhost:8081}
MATCH=${MATCH_URL:-http://localhost:8082}
LINEUP=${LINEUP_URL:-http://localhost:8083}
RANKING=${RANKING_URL:-http://localhost:8085}
export RANKING_URL=$RANKING

json() { python3 -c "import json,sys; d=json.load(sys.stdin); print($1)"; }
post() { curl -sS -f -X POST "$1" -H 'Content-Type: application/json' -d "$2"; }

echo "== setup: team + players (player-service)"
TEAM=$(post "$PLAYER/teams" '{"name":"Herren 1","matchFormat":"SIX_PLAYER","active":true}' | json 'd["id"]')
NAMES=("Anton Albers" "Ben Becker" "Chris Conrads" "David Dahmen" "Emil Esser" "Finn Frings" "Georg Goertz" "Hannes Hilgers")
P=()
for NAME in "${NAMES[@]}"; do
  P+=("$(post "$PLAYER/players" "{\"name\":\"$NAME\",\"active\":true}" | json 'd["id"]')")
done
MEMBERS=$(printf '"%s",' "${P[@]}")
curl -sS -f -o /dev/null -X PUT "$PLAYER/teams/members/$TEAM" -H 'Content-Type: application/json' -d "{\"members\":[${MEMBERS%,}]}"
# id -> name, used to print the results
export NAME_OF=$(python3 -c 'import json,sys; print(json.dumps(dict(zip(sys.argv[1:9], sys.argv[9:]))))' "${P[@]}" "${NAMES[@]}")
echo "team $TEAM, players: ${NAMES[*]}"

new_match() {
  post "$MATCH/matches" "{\"opponent\":\"$1\",\"date\":\"$2\",\"teamId\":\"$TEAM\",\"venue\":\"HOME\",\"format\":\"SIX_PLAYER\",\"matches\":[]}" 2>/dev/null \
    | json 'd["id"]' || python3 -c 'import uuid; print(uuid.uuid4())'
}
PLAYED=$(new_match "TTC Würselen" "2026-11-21")
NEXT=$(new_match "TTF Stolberg" "2026-11-28")
echo "match A (played) $PLAYED, match B (next) $NEXT"

# planned singles 1-6 = squad order, doubles 1+2, 3+4, 5+6
propose() {
  post "$LINEUP/lineups" "{\"matchId\":\"$1\",\"teamId\":\"$TEAM\",\"proposedBy\":\"${P[0]}\",
    \"singles\":[\"${P[0]}\",\"${P[1]}\",\"${P[2]}\",\"${P[3]}\",\"${P[4]}\",\"${P[5]}\"],
    \"doubles\":[[\"${P[0]}\",\"${P[1]}\"],[\"${P[2]}\",\"${P[3]}\"],[\"${P[4]}\",\"${P[5]}\"]]}" | json 'd["id"]'
}
LINEUP_A=$(propose "$PLAYED")
post "$LINEUP/lineups/$LINEUP_A/review" "{\"reviewedBy\":\"${P[1]}\"}" >/dev/null
post "$LINEUP/lineups/$LINEUP_A/confirmation" "{\"confirmedBy\":\"${P[0]}\"}" >/dev/null
LINEUP_B=$(propose "$NEXT")
echo "lineup A $LINEUP_A CONFIRMED, lineup B $LINEUP_B PROPOSED (planned: ${NAMES[*]:0:6})"

print_check() {
  python3 -c '
import json, os, sys
d, names = json.load(sys.stdin), json.loads(os.environ["NAME_OF"])
print("  %s  %s / %s  verdict: %s" % (d["trigger"], d["status"], d["source"], d["verdict"]))
for c in d["changes"] or []:
    print("  position %d: %s -> %s" % (c["position"], names.get(c["plannedPlayerId"], c["plannedPlayerId"]), names.get(c["suggestedPlayerId"], c["suggestedPlayerId"])))
print("  suggested singles: " + ", ".join(names.get(p, p) for p in d["singles"]))
print("  rationale: " + str(d["rationale"]))'
}

# async advisor modes answer 202 PENDING - poll until COMPLETED (AI answer or fallback after the timeout)
check() {
  local REC ID
  REC=$(post "$LINEUP/lineups/$LINEUP_B/checks" "{\"requestedBy\":\"${P[0]}\"}")
  ID=$(echo "$REC" | json 'd["id"]')
  for _ in $(seq 1 30); do
    [ "$(echo "$REC" | json 'd["status"]')" = "COMPLETED" ] && break
    sleep 1
    REC=$(curl -sS -f "$LINEUP/lineup-recommendations/$ID")
  done
  echo "$REC" | print_check
}

echo
echo "== use case 2 (before the result): captain checks lineup B"
check

echo
echo "== use case 1: result of match A confirmed (positions ${LOSERS:-1 5} lose their singles)"
# entered in match-service, which publishes the event; simulated on Kafka if match A could not be created there
if curl -sS -f -o /dev/null "$MATCH/matches/$PLAYED" 2>/dev/null; then
  RESULT_VIA=match
else
  RESULT_VIA=kafka
  echo "  match A is not in match-service - simulating its MatchResultConfirmedEvent"
fi
MATCH_URL=$MATCH PROVIDER=${PROVIDER:-$RESULT_VIA} ./publish-match-result.sh "$TEAM" "$PLAYED" "${P[@]:0:6}"
for _ in $(seq 1 30); do
  RANK=$(curl -sS -f "$RANKING/rankings/teams/$TEAM/players")
  [ "$(echo "$RANK" | json 'd["matchesCounted"]')" -ge 1 ] && break
  sleep 1
done
echo "$RANK" | python3 -c '
import json, os, sys
d, names = json.load(sys.stdin), json.loads(os.environ["NAME_OF"])
print("ranking-service: PlayerRankingUpdatedEvent")
for e in d["ranking"]:
    print("  %d. %-15s Einzel %d:%d  Doppel %d:%d" % (e["rank"], names.get(e["playerId"], e["playerId"]), e["singlesWins"], e["singlesLosses"], e["doublesWins"], e["doublesLosses"]))'
echo "lineup-service: automatic check of lineup B"
for _ in $(seq 1 30); do
  AUTO=$(curl -sS -f "$LINEUP/lineups/$LINEUP_B/checks" | python3 -c '
import json, sys
checks = [c for c in json.load(sys.stdin) if c["trigger"] == "RANKING_UPDATED" and c["status"] == "COMPLETED"]
print(json.dumps(checks[-1]) if checks else "")')
  [ -n "$AUTO" ] && break
  sleep 1
done
if [ -z "$AUTO" ]; then
  echo "  no automatic check - is RANKING_UPDATES_ENABLED=true and MESSAGING_PROVIDER=kafka set for lineup-service and ranking-service?" >&2
  exit 1
fi
echo "$AUTO" | print_check

echo
echo "== use case 2 (after the result): captain checks lineup B again"
check

echo
echo "== Kafka topic lineup: LineupChangeSuggestedEvent of match B"
docker compose exec -T kafka kafka-console-consumer --bootstrap-server kafka:8080 --topic lineup --from-beginning \
  --property print.headers=true --timeout-ms 8000 2>/dev/null | grep "type:LineupChangeSuggestedEvent" | grep "$NEXT" \
  | python3 -c '
import json, sys
for line in sys.stdin:
    d = json.loads(line[line.index("{"):])["data"]
    print("  %s  trigger %s, %d change(s), triggeredByMatchId %s" % (d["recommendationId"], d["trigger"], len(d["changes"]), d["triggeredByMatchId"]))' || true
echo "Kafka UI: http://localhost:8091 (topics match, ranking, lineup)"
