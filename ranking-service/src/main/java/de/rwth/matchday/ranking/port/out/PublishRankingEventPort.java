package de.rwth.matchday.ranking.port.out;

import de.rwth.matchday.ranking.domain.model.ranking.PlayerRankingUpdated;

public interface PublishRankingEventPort {

    void publishPlayerRankingUpdated(PlayerRankingUpdated event);
}
