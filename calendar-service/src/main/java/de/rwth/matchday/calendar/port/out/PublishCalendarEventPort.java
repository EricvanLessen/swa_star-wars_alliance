package de.rwth.matchday.calendar.port.out;

import de.rwth.matchday.calendar.domain.ScheduledMatch;
import java.util.List;

public interface PublishCalendarEventPort {
    void publishMatchScheduled(ScheduledMatch match);
    void publishMatchRescheduled(ScheduledMatch match);
    void publishMatchReminder(ScheduledMatch match);
    void publishScheduleImported(List<ScheduledMatch> matches);
}