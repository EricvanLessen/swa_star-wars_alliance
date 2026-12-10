package de.rwth.matchday.availability.adapter.in.scheduler;

import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.port.in.SendDueLineupAvailabilitiesUseCase;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LineupDeadlineScheduler {

    private static final Logger log = LoggerFactory.getLogger(LineupDeadlineScheduler.class);
    private final SendDueLineupAvailabilitiesUseCase deadlineUseCase;

    public LineupDeadlineScheduler(SendDueLineupAvailabilitiesUseCase deadlineUseCase) {
        this.deadlineUseCase = deadlineUseCase;
    }

    @Scheduled(fixedDelayString = "${availability.deadline.poll-interval:PT15M}")
    public void checkOneWeekDeadlines() {
        try {
            List<MatchId> sent = deadlineUseCase.processDueTeamDeadlines();
            if (!sent.isEmpty()) {
                log.info("Processed 1-week lineup deadline for {} match(es)", sent.size());
            }
        } catch (Exception e) {
            log.error("Lineup deadline scheduler failed: {}", e.getMessage(), e);
        }
    }
}