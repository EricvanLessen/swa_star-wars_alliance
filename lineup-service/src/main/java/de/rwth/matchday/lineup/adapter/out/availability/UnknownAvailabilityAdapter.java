package de.rwth.matchday.lineup.adapter.out.availability;

import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.port.out.LoadAvailabilityPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default as long as the availability context is not part of stage: every squad member counts as available.
 */
@Component
@ConditionalOnProperty(name = "lineup.availability.source", havingValue = "none", matchIfMissing = true)
public class UnknownAvailabilityAdapter implements LoadAvailabilityPort {

    @Override
    public Availability loadAvailability(MatchId matchId) {
        return Availability.unknown();
    }
}
