package de.rwth.matchday.match.adapter.out.kafka;

import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.individualmatch.OpponentPlayer;
import de.rwth.matchday.match.domain.model.individualmatch.Player;
import de.rwth.matchday.match.domain.model.individualmatch.SetScore;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * data of a MatchResultConfirmedEvent (see docs/workflows/asyncapi.yaml)
 *
 * @param individualMatches empty for a walkover
 */
public record MatchResultConfirmedEventPayload(
        UUID matchId,
        UUID teamId,
        String opponent,
        String format,
        String result,
        List<IndividualMatchPayload> individualMatches
) {
    /**
     * @param slot      1-based position in the match
     * @param setScores "own:opponent" per set
     */
    public record IndividualMatchPayload(int slot, String type, List<UUID> ownPlayers, List<String> opponentPlayers,
                                         List<String> setScores) {
        static IndividualMatchPayload from(IndividualMatch individualMatch) {
            return new IndividualMatchPayload(individualMatch.getSlot() + 1, individualMatch.getType().name(), individualMatch.getOwnPlayers().stream().map(Player::playerId).toList(), individualMatch.getOpponentPlayers().stream().map(OpponentPlayer::name).toList(), individualMatch.getSetScores().stream().map(SetScore::toString).toList());
        }
    }

    public static MatchResultConfirmedEventPayload from(Match match) {
        List<IndividualMatchPayload> individualMatches = match.getStatus() == MatchStatus.WALKOVER ? List.of() : match.getMatches().stream().map(IndividualMatchPayload::from).toList();
        return new MatchResultConfirmedEventPayload(match.getId().matchId(), match.getTeam().teamId(), match.getOpponentTeam().name(), match.getMatchFormat().name(), match.didOurTeamWin().name(), individualMatches);
    }
}
