package de.rwth.matchday.calendar.port.out;

import de.rwth.matchday.calendar.domain.ScheduledMatch;

public interface SaveScheduledMatchPort {
    void save(ScheduledMatch match);
}