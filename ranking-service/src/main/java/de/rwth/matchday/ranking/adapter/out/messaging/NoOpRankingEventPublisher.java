package de.rwth.matchday.ranking.adapter.out.messaging;

import de.rwth.matchday.ranking.domain.model.ranking.PlayerRankingUpdated;
import de.rwth.matchday.ranking.port.out.PublishRankingEventPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Used when no broker is configured (local development, tests).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "messaging.provider", havingValue = "none", matchIfMissing = true)
public class NoOpRankingEventPublisher implements PublishRankingEventPort {

    @Override
    public void publishPlayerRankingUpdated(PlayerRankingUpdated event) {
        log.info("messaging.provider=none - PlayerRankingUpdated for team {} is not published", event.teamId());
    }
}
