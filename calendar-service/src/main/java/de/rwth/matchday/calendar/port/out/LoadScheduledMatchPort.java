package de.rwth.matchday.calendar.port.out;

import de.rwth.matchday.calendar.domain.MatchId;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import java.util.List;
import java.util.Optional;

public interface LoadScheduledMatchPort {
    Optional<ScheduledMatch> loadById(MatchId id);
    List<ScheduledMatch> loadAll();
    List<ScheduledMatch> loadBySeason(String season);
}