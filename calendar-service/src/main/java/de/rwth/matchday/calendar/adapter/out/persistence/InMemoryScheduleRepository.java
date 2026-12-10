package de.rwth.matchday.calendar.adapter.out.persistence;

import de.rwth.matchday.calendar.domain.MatchId;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import de.rwth.matchday.calendar.port.out.LoadScheduledMatchPort;
import de.rwth.matchday.calendar.port.out.SaveScheduledMatchPort;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryScheduleRepository implements LoadScheduledMatchPort, SaveScheduledMatchPort {

    private final ConcurrentMap<MatchId, ScheduledMatch> matches = new ConcurrentHashMap<>();

    @Override
    public Optional<ScheduledMatch> loadById(MatchId id) {
        return Optional.ofNullable(matches.get(id));
    }

    @Override
    public List<ScheduledMatch> loadAll() {
        return matches.values().stream()
                .sorted(Comparator.comparing(m -> m.getTimeSlot().start()))
                .toList();
    }

    @Override
    public List<ScheduledMatch> loadBySeason(String season) {
        return matches.values().stream()
                .filter(m -> m.getSeason().equalsIgnoreCase(season))
                .sorted(Comparator.comparing(m -> m.getTimeSlot().start()))
                .toList();
    }

    @Override
    public void save(ScheduledMatch match) {
        matches.put(match.getId(), match);
    }
}