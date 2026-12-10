#!/usr/bin/env bash
# Ex5 Task 2.2: requests one lineup recommendation and measures
#   - how long the HTTP request of the client is blocked (POST -> 201 completed / 202 pending)
#   - when the recommendation is COMPLETED and whether it came from the AI or the FALLBACK
# usage: ./measure-recommendation.sh [label]   (uses the newest team with >= 6 members, run seed-and-demo.sh first)
set -euo pipefail
PLAYER=${PLAYER_URL:-http://localhost:8081}
LINEUP=${LINEUP_URL:-http://localhost:8083}
LABEL=${1:-measurement}

field() { python3 -c "import json,sys; print(json.load(sys.stdin).get('$1', ''))"; }
now() { python3 -c 'import time; print(time.time())'; }
since() { python3 -c "import time; print(round(time.time() - $1, 2))"; }

TEAM=$(curl -sS -f "$PLAYER/teams" | python3 -c 'import json,sys; print([t for t in json.load(sys.stdin) if len(t["members"]) >= 6][-1]["id"])')
MATCH=$(python3 -c 'import uuid; print(uuid.uuid4())')

START=$(now)
OUT=$(curl -sS -w '\n%{http_code}' -X POST "$LINEUP/lineup-recommendations" -H 'Content-Type: application/json' \
  -d "{\"matchId\":\"$MATCH\",\"teamId\":\"$TEAM\"}")
BLOCKED=$(since "$START")
CODE=$(echo "$OUT" | tail -1)
BODY=$(echo "$OUT" | head -n -1)
ID=$(echo "$BODY" | field id)
STATUS=$(echo "$BODY" | field status)
while [ "$STATUS" = "PENDING" ]; do
  sleep 0.5
  BODY=$(curl -sS -f "$LINEUP/lineup-recommendations/$ID")
  STATUS=$(echo "$BODY" | field status)
done
echo "$LABEL | POST -> $CODE after ${BLOCKED}s | $STATUS / $(echo "$BODY" | field source) after $(since "$START")s"
echo "  $(echo "$BODY" | field rationale)"
