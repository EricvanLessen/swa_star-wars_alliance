package de.rwth.matchday.lineup.adapter.in.scheduler;

import de.rwth.matchday.lineup.port.in.CompleteLineupRecommendationUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Driving adapter (time): recommendations that waited too long for the AI service get the fallback.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecommendationTimeoutScheduler {
    private final CompleteLineupRecommendationUseCase completeLineupRecommendationUseCase;

    @Scheduled(fixedDelayString = "${lineup.recommendation.check-interval-ms:1000}")
    public void completeOverdueRecommendations() {
        int completed = completeLineupRecommendationUseCase.completeOverdueRecommendations();
        if (completed > 0) {
            log.info("{} recommendation(s) completed with fallback after timeout", completed);
        }
    }
}
