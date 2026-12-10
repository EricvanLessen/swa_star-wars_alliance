package de.rwth.matchday.lineup.adapter.out.messaging;

import de.rwth.matchday.lineup.domain.model.lineup.LineupConfirmed;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupChangeSuggested;
import de.rwth.matchday.lineup.port.out.PublishLineupEventPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Used when no broker is configured (local development, tests).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "messaging.provider", havingValue = "none", matchIfMissing = true)
public class NoOpLineupEventPublisher implements PublishLineupEventPort {

    @Override
    public void publishLineupConfirmed(LineupConfirmed event) {
        log.info("messaging.provider=none - LineupConfirmed for match {} is not published", event.matchId());
    }

    @Override
    public void publishLineupChangeSuggested(LineupChangeSuggested event) {
        log.info("messaging.provider=none - LineupChangeSuggested for lineup {} is not published", event.lineupId());
    }
}
