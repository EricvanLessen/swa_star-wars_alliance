package de.rwth.matchday.match.adapter.out.persistence.mysql;

import de.rwth.matchday.match.domain.model.individualmatch.*;

public class IndividualMatchMapper {
    static IndividualMatch mapToDomainEntity(IndividualMatchJpaEntity individualMatch){
        return new IndividualMatch(new IndividualMatchId(individualMatch.getId()), MatchType.valueOf(individualMatch.getType()), individualMatch.getOwnPlayers().stream().map(Player::new).toList(), individualMatch.getOpponentPlayers().stream().map(OpponentPlayer::new).toList(), individualMatch.getSlot(), individualMatch.getSetScores().stream().map(SetScore::parse).toList());
    }
    static IndividualMatchJpaEntity mapToJpaEntity(IndividualMatch match){
        return new IndividualMatchJpaEntity(match.getId().individualMatchId(), match.getSlot(), match.getType().name(), match.getOwnPlayers().stream().map(Player::playerId).toList(),match.getOpponentPlayers().stream().map(OpponentPlayer::name).toList(), match.getSetScores().stream().map(SetScore::toString).toList());
    }
}
