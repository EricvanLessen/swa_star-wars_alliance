package de.rwth.matchday.calendar.adapter.out.messaging;

import de.rwth.matchday.calendar.domain.ScheduledMatch;
import de.rwth.matchday.calendar.port.out.PublishCalendarEventPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
@ConditionalOnProperty(name = "messaging.provider", havingValue = "none", matchIfMissing = true)
public class NoOpCalendarEventPublisher implements PublishCalendarEventPort {

    private static final Logger log = LoggerFactory.getLogger(NoOpCalendarEventPublisher.class);

    @Override
    public void publishMatchScheduled(ScheduledMatch match) {
        log.debug("[NoOp] MatchScheduled match={}", match.getId().value());
    }

    @Override
    public void publishMatchRescheduled(ScheduledMatch match) {
        log.debug("[NoOp] MatchRescheduled match={}", match.getId().value());
    }

    @Override
    public void publishMatchReminder(ScheduledMatch match) {
        log.debug("[NoOp] MatchReminder match={}", match.getId().value());
    }

    @Override
    public void publishScheduleImported(List<ScheduledMatch> matches) {
        log.debug("[NoOp] ScheduleImported count={}", matches == null ? 0 : matches.size());
    }
}