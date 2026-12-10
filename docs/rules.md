# Rules – current state

What the code on branch `lineup-ranking-workflows` does today. Source of the rules: DTTB Wettspielordnung (WO),
men's teams of Tivoli Aachen (WTTV). ⚠ = differs from the WO. Code lines and evidence: [details.md](details.md).

## Games and matches (match-service, ranking-service)

| Rule | Where |
|---|---|
| A set is won with 11 points and 2 ahead; after 10:10 until one side leads by 2 (12:10, 13:11, …) | `SetScore` (both services) |
| A game is won with 3 sets (3:0, 3:1, 3:2), at most 5 sets, no set after the game is decided (WO A 2.2) | `IndividualMatch`, ranking `GameOutcomeRules` |
| A match is entered doubles first, then singles | `Match.addMatch` |
| `FOUR_PLAYER` (Bundessystem, WO E 6.3.1): 10 games, 2 doubles; 6 wins decide, 5:5 is a draw | `MatchFormat` |
| ⚠ `SIX_PLAYER`: 18 games, 3 doubles; 10 wins decide, 9:9 is a draw. WO E 6.2: 16 games incl. a final doubles (Schlussdoppel) after the singles, 9 wins decide | `MatchFormat` |
| ⚠ A draw is reported as `OPPONENT_WIN` (`DRAW` is never returned) | `MatchFormat.DidOurTeamWin` |
| A result can only be confirmed when it is decided; a walkover is only `OWN_WIN` or `OPPONENT_WIN` | `Match.confirmResult`, `Match.triggerWalkover` |
| Season runs July 1 – June 30, written `2026/27` (WO A 9) | `MatchResultConfirmedEventPayload.seasonOf` |

## Lineup (lineup-service)

Full table with WO references: [lineup-domain.md](exercise-4/lineup-domain.md).

| # | Rule |
|---|---|
| R1 | At most one non-rejected lineup per match |
| R2 | 6 singles players (`SIX_PLAYER`) or 4 (`FOUR_PLAYER`) |
| R3 | Only available squad members, nobody twice |
| R4 | ⚠ Singles in the order of the Mannschaftsmeldung – **not enforced**, player-service has no order/Q-TTR |
| R5 | n/2 doubles pairs, nobody in two pairs; `SIX_PLAYER`: doubles 2 and 3 ordered by Platzziffer |
| R6 | Four-eyes: proposer ≠ reviewer, only the proposer confirms; reject with a reason |

## Internal ranking (ranking-service)

- Order: singles balance (W − L) ↓, singles wins ↓, doubles balance ↓, playerId ↑. Only players with games.
- Advisory only – it is not the official Mannschaftsmeldung (WO E 4.1).
- A result for the same match again replaces the old one; an identical result changes nothing (no event).
- Counted over all confirmed matches, no season filter.

## AI check of a lineup (lineup-service + llm-service)

- UC1: after a confirmed result every open lineup (`PROPOSED`/`REVIEWED`) of the team is checked, except the one
  of the played match. UC2: any team member can request a check.
- The AI answer must pass R1–R6. If not, or after 20 s (`LINEUP_RECOMMENDATION_TIMEOUT`), the fallback is used:
  the planned lineup if all its players are still available, otherwise squad order.
- Verdict `KEEP_PLANNED` or `CHANGE_SUGGESTED`; the latter publishes `LineupChangeSuggestedEvent`.
- A lineup is never changed automatically – only through the four-eyes workflow (R6).

## Technical conventions

Set by us; object in [open-questions.md](open-questions.md) if you disagree.

- Kafka is the default broker, MQTT optional (topic `matchday/{service}/{aggregateId}/events/{event}`).
- One topic per sending bounded context (`match`, `ranking`, `lineup`), key = aggregate id (UUID), header `type`,
  envelope with the fields of `Message<T>` (CloudEvents style).
- Set scores are strings `"own:opponent"`, e.g. `"11:7"`.
- LLM default is the mock; real model via KI:connect, model id `gpt-oss-120b`, key only in `.env` (never committed).
