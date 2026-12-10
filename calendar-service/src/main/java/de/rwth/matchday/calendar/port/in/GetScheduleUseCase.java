package de.rwth.matchday.calendar.port.in;

import de.rwth.matchday.calendar.domain.MatchId;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import java.util.List;

public interface GetScheduleUseCase {
    List<ScheduledMatch> list(String season);
    ScheduledMatch get(MatchId id);
}