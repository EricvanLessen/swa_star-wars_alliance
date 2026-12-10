package de.rwth.matchday.calendar.adapter.in.scheduler;

import de.rwth.matchday.calendar.domain.MatchId;
import de.rwth.matchday.calendar.port.in.SendMatchRemindersUseCase;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MatchReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(MatchReminderScheduler.class);
    private final SendMatchRemindersUseCase reminderUseCase;

    public MatchReminderScheduler(SendMatchRemindersUseCase reminderUseCase) {
        this.reminderUseCase = reminderUseCase;
    }

    @Scheduled(fixedDelayString = "${calendar.reminder.poll-interval:PT15M}")
    public void checkUpcomingMatches() {
        try {
            List<MatchId> sent = reminderUseCase.sendDueReminders();
            if (!sent.isEmpty()) {
                log.info("Triggered 3-day reminders for {} match(es)", sent.size());
            }
        } catch (Exception e) {
            log.error("Match reminder scheduler run failed: {}", e.getMessage(), e);
        }
    }
}