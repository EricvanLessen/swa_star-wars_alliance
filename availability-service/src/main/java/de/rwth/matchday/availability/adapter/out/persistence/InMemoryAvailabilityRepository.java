package de.rwth.matchday.availability.adapter.out.persistence;

import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.port.out.LoadMatchAvailabilityPort;
import de.rwth.matchday.availability.port.out.SaveMatchAvailabilityPort;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryAvailabilityRepository implements LoadMatchAvailabilityPort, SaveMatchAvailabilityPort {

    private final ConcurrentMap<MatchId, MatchAvailability> store = new ConcurrentHashMap<>();

    @Override
    public Optional<MatchAvailability> loadByMatchId(MatchId matchId) {
        return Optional.ofNullable(store.get(matchId));
    }

    @Override
    public void save(MatchAvailability availability) {
        store.put(availability.getMatchId(), availability);
    }

    @Override
    public List<MatchAvailability> loadAll() {
        return List.copyOf(store.values());
    }
}