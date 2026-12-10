package de.rwth.matchday.availability.port.out;

import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.PlayerId;

public interface PublishAvailabilityEventPort {
    void publishAvailabilityRequested(MatchAvailability availability, boolean rescheduled);
    void publishAllAvailabilitiesCollected(MatchAvailability availability);
    void publishAvailabilityChanged(MatchAvailability availability, PlayerId changedPlayer, AvailabilityStatus newStatus);
}
