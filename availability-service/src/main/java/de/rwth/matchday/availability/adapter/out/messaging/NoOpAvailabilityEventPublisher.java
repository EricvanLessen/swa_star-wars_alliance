package de.rwth.matchday.availability.adapter.out.messaging;

import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.port.out.PublishAvailabilityEventPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "messaging.provider", havingValue = "none", matchIfMissing = true)
public class NoOpAvailabilityEventPublisher implements PublishAvailabilityEventPort {

    private static final Logger log = LoggerFactory.getLogger(NoOpAvailabilityEventPublisher.class);

    @Override
    public void publishAvailabilityRequested(MatchAvailability availability, boolean rescheduled) {
        log.debug("[NoOp] AvailabilityRequested match={} players={} rescheduled={}",
                availability.getMatchId().value(), availability.getExpectedPlayers().size(), rescheduled);
    }

    @Override
    public void publishAllAvailabilitiesCollected(MatchAvailability availability) {
        log.debug("[NoOp] AllAvailabilitiesCollected match={}", availability.getMatchId().value());
    }

    @Override
    public void publishAvailabilityChanged(
            MatchAvailability availability, PlayerId changedPlayer, AvailabilityStatus newStatus) {
        log.debug("[NoOp] AvailabilityChanged match={} player={} status={}",
                availability.getMatchId().value(), changedPlayer.value(), newStatus);
    }
}