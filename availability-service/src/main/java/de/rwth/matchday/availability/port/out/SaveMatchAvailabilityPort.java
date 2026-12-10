package de.rwth.matchday.availability.port.out;

import de.rwth.matchday.availability.domain.MatchAvailability;

public interface SaveMatchAvailabilityPort {
    void save(MatchAvailability availability);
}