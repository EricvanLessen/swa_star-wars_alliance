package de.rwth.matchday.match.adapter.out.persistence.mongodb;

import de.rwth.matchday.match.domain.model.individualmatch.*;

public class IndividualMatchMapper {
    public static IndividualMatchDocument mapToDocumentEntity(IndividualMatch match) {
        return new IndividualMatchDocument(match.getId().individualMatchId(), match.getSlot(), match.getType().name(), match.getOwnPlayers().stream().map(Player::playerId).toList(),match.getOpponentPlayers().stream().map(OpponentPlayer::name).toList(), match.getSetScores().stream().map(SetScore::toString).toList());
    }
    public static IndividualMatch mapToIndividualMatch(IndividualMatchDocument individualMatch) {
        return new IndividualMatch(new IndividualMatchId(individualMatch.id()), MatchType.valueOf(individualMatch.type()), individualMatch.ownPlayers().stream().map(Player::new).toList(), individualMatch.opponentPlayers().stream().map(OpponentPlayer::new).toList(), individualMatch.slot(), individualMatch.setScores().stream().map(SetScore::parse).toList());
    }
}
