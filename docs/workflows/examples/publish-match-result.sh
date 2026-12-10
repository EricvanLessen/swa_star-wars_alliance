#!/usr/bin/env bash
# Enters the result of a played match (use case 1, step 1).
#   ./publish-match-result.sh <teamId> <matchId> <player1> ... <player6>
#     players = singles order of the played lineup (position 1 first), six-player team (Sechser-Paarkreuz-System)
#   LOSERS="1 5"     positions that lose all their singles (default "1 5"), the others win them, all doubles are won
#   PROVIDER=match   enters the games in match-service (POST /matches/{id}/addIndividualMatch) until the match is
#                    decided and confirms it (PUT /matches/{id}/confirm) - match-service then publishes the
#                    MatchResultConfirmedEvent (default, the match must exist in match-service)
#   PROVIDER=kafka   simulates match-service: topic "match", key = matchId, header type=MatchResultConfirmedEvent
#   PROVIDER=http    PUT ranking-service /rankings/teams/{teamId}/results/{matchId} (manual "Update ranking")
# Needs python3 and curl; PROVIDER=kafka needs the compose stack (kafka container).
set -euo pipefail
cd "$(dirname "$0")"

if [ $# -ne 8 ]; then
  echo "usage: $0 <teamId> <matchId> <player1> ... <player6>" >&2
  exit 1
fi
TEAM_ID=$1
MATCH_ID=$2
shift 2
PROVIDER=${PROVIDER:-match}
MATCH=${MATCH_URL:-http://localhost:8082}
RANKING=${RANKING_URL:-http://localhost:8085}

# 3 doubles (1+2, 3+4, 5+6), then singles 1..6, 1..6, ... (WO: Sechser-Paarkreuz-System)
# simulated: until one team has 9 points; match: all games, the caller stops when match-service says the match is decided
EVENT=$(PROVIDER="$PROVIDER" TEAM_ID="$TEAM_ID" MATCH_ID="$MATCH_ID" LOSERS="${LOSERS:-1 5}" PLAYERS="$*" python3 -c '
import json, os, uuid, datetime
players = os.environ["PLAYERS"].split()
losers = {int(p) for p in os.environ["LOSERS"].split()}
simulated = os.environ["PROVIDER"] != "match"
WON, LOST = ["11:7", "9:11", "11:9", "11:5"], ["8:11", "11:13", "6:11"]
games, own, opponent = [], 0, 0
for i in range(3):
    games.append({"slot": i + 1, "type": "DOUBLE", "ownPlayers": players[2 * i:2 * i + 2],
                  "opponentPlayers": ["Gast %d" % (2 * i + 1), "Gast %d" % (2 * i + 2)], "setScores": WON})
    own += 1
for position in list(range(1, 7)) * 3:
    if simulated and (own == 9 or opponent == 9):
        break
    won = position not in losers
    own, opponent = own + won, opponent + (not won)
    games.append({"slot": len(games) + 1, "type": "SINGLE", "ownPlayers": [players[position - 1]],
                  "opponentPlayers": ["Gast %d" % position], "setScores": WON if won else LOST})
if not simulated:
    # AddIndividualMatchRequest of match-service, the slot is given by the order
    for g in games:
        print(json.dumps({"type": g["type"], "ownPlayers": g["ownPlayers"], "OpponentPlayers": g["opponentPlayers"],
                          "setScores": g["setScores"]}))
    raise SystemExit
e = json.load(open("match-result-confirmed-event.json"))
e["id"] = str(uuid.uuid4())
e["time"] = datetime.datetime.now(datetime.timezone.utc).isoformat().replace("+00:00", "Z")
e["data"].update({"matchId": os.environ["MATCH_ID"], "teamId": os.environ["TEAM_ID"], "individualMatches": games,
                  "result": "OWN_WIN" if own > opponent else "OPPONENT_WIN" if opponent > own else "DRAW",
                  "date": datetime.date.today().isoformat()})
print(json.dumps(e, separators=(",", ":"), ensure_ascii=False))')

case "$PROVIDER" in
  match)
    GAMES=0
    while read -r GAME; do
      curl -sS --fail-with-body -o /dev/null -X POST "$MATCH/matches/$MATCH_ID/addIndividualMatch" \
        -H 'Content-Type: application/json' -d "$GAME"
      GAMES=$((GAMES + 1))
      RESULT=$(curl -sS --fail-with-body "$MATCH/matches/$MATCH_ID" | python3 -c 'import json,sys; print(json.load(sys.stdin)["matchResult"])')
      [ "$RESULT" != "PENDING" ] && break
    done <<< "$EVENT"
    curl -sS --fail-with-body -o /dev/null -X PUT "$MATCH/matches/$MATCH_ID/confirm"
    echo "match-service: $GAMES games entered, result $RESULT confirmed"
    ;;
  kafka)
    printf 'type:MatchResultConfirmedEvent\t%s|%s\n' "$MATCH_ID" "$EVENT" | docker compose exec -T kafka \
      kafka-console-producer --bootstrap-server kafka:8080 --topic match \
      --property parse.headers=true --property parse.key=true --property 'key.separator=|'
    ;;
  http)
    echo "$EVENT" | python3 -c 'import json,sys; print(json.dumps(json.load(sys.stdin)["data"]))' \
      | curl -sS -f -o /dev/null -X PUT "$RANKING/rankings/teams/$TEAM_ID/results/$MATCH_ID" \
        -H 'Content-Type: application/json' --data-binary @-
    ;;
  *) echo "PROVIDER must be match, kafka or http" >&2; exit 1 ;;
esac
echo "MatchResultConfirmedEvent for match $MATCH_ID (team $TEAM_ID, losers: ${LOSERS:-1 5}) published via $PROVIDER"
