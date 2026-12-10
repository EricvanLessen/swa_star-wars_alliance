package de.rwth.matchday.lineup.application.service;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.lineup.application.exception.LineupNotFoundException;
import de.rwth.matchday.lineup.application.exception.RecommendationNotFoundException;
import de.rwth.matchday.lineup.application.exception.TeamNotFoundException;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupId;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRanking;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupAdvice;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupChangeSuggested;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationStatus;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.in.*;
import de.rwth.matchday.lineup.port.out.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Application Service - asks the AI service for a lineup suggestion or to check a planned lineup.
 * The captain always gets a suggestion that satisfies the lineup rules: if the AI service is unavailable,
 * too slow or answers nonsense, the deterministic fallback is used.
 * If a check suggests changing a planned lineup, LineupChangeSuggestedEvent is published - no matter whether the
 * answer arrived synchronously, asynchronously or the fallback was used.
 */
@Slf4j
@Service
public class LineupRecommendationService implements RequestLineupRecommendationUseCase, CheckLineupUseCase,
        CheckLineupsAfterRankingUpdateUseCase, GetLineupRecommendationQuery, CompleteLineupRecommendationUseCase, CompleteLineupRecommendationsRequestUseCase {
    private final LoadSquadPort loadSquadPort;
    private final LoadAvailabilityPort loadAvailabilityPort;
    private final LoadPlayerNamesPort loadPlayerNamesPort;
    private final LoadPlayerRankingPort loadPlayerRankingPort;
    private final LoadLineupPort loadLineupPort;
    private final LineupAdvisorPort lineupAdvisorPort;
    private final LoadRecommendationPort loadRecommendationPort;
    private final SaveRecommendationPort saveRecommendationPort;
    private final PublishLineupEventPort publishLineupEventPort;
    private final NotifyRecommendationCompletedPort notifyRecommendationCompletedPort;
    private final Duration timeout;

    public LineupRecommendationService(LoadSquadPort loadSquadPort, LoadAvailabilityPort loadAvailabilityPort,
                                       LoadPlayerNamesPort loadPlayerNamesPort, LoadPlayerRankingPort loadPlayerRankingPort,
                                       LoadLineupPort loadLineupPort, LineupAdvisorPort lineupAdvisorPort,
                                       LoadRecommendationPort loadRecommendationPort,
                                       SaveRecommendationPort saveRecommendationPort,
                                       PublishLineupEventPort publishLineupEventPort,
                                       NotifyRecommendationCompletedPort notifyRecommendationCompletedPort,
                                       @Value("${lineup.recommendation.timeout:20s}") Duration timeout) {
        this.loadSquadPort = loadSquadPort;
        this.loadAvailabilityPort = loadAvailabilityPort;
        this.loadPlayerNamesPort = loadPlayerNamesPort;
        this.loadPlayerRankingPort = loadPlayerRankingPort;
        this.loadLineupPort = loadLineupPort;
        this.lineupAdvisorPort = lineupAdvisorPort;
        this.loadRecommendationPort = loadRecommendationPort;
        this.saveRecommendationPort = saveRecommendationPort;
        this.publishLineupEventPort = publishLineupEventPort;
        this.notifyRecommendationCompletedPort = notifyRecommendationCompletedPort;
        this.timeout = timeout;
    }

    @Override
    public LineupRecommendation request(RequestLineupRecommendationCommand command) {
        Squad squad = loadSquad(command.teamId());
        Availability availability = loadAvailabilityPort.loadAvailability(Lineup.availabilityMatchId(command.matchId(), command.scheduleId()));
        LineupRecommendation recommendation = LineupRecommendation.request(command.matchId(), squad, availability);
        return askAdvisor(recommendation, loadRanking(squad.teamId()));
    }

    @Override
    public LineupRecommendation check(CheckLineupCommand command) {
        Lineup lineup = loadLineupPort.loadLineup(command.lineupId());
        if (lineup == null) {
            throw new LineupNotFoundException(command.lineupId());
        }
        Squad squad = loadSquad(lineup.getTeamId());
        Availability availability = loadAvailabilityPort.loadAvailability(lineup.availabilityMatchId());
        LineupRecommendation recommendation = LineupRecommendation.checkOnRequest(lineup, squad, availability, command.requestedBy());
        return askAdvisor(recommendation, loadRanking(squad.teamId()));
    }

    @Override
    public List<LineupRecommendation> checkOpenLineups(RankingUpdatedCommand command) {
        List<Lineup> openLineups = loadLineupPort.loadLineupsForTeam(command.teamId()).stream()
                .filter(Lineup::isOpen)
                .filter(lineup -> !lineup.getMatchId().equals(command.playedMatchId()))
                .toList();
        if (openLineups.isEmpty()) {
            log.info("Ranking of team {} updated by match {}: no planned lineup to check", command.teamId(), command.playedMatchId());
            return List.of();
        }
        Squad squad = loadSquad(command.teamId());
        List<LineupRecommendation> checks = new ArrayList<>();
        for (Lineup lineup : openLineups) {
            try {
                Availability availability = loadAvailabilityPort.loadAvailability(lineup.availabilityMatchId());
                checks.add(askAdvisor(LineupRecommendation.checkAfterRankingUpdate(lineup, squad, availability,
                        command.playedMatchId()), command.ranking()));
            } catch (DomainException | ExternalServiceUnavailableException e) {
                // e.g. not enough available players or availability unreachable - the other planned lineups are still checked
                log.warn("Lineup {} could not be checked after ranking update: {}", lineup.getId(), e.getMessage());
            }
        }
        return checks;
    }

    @Override
    public LineupRecommendation getRecommendation(RecommendationId recommendationId) {
        LineupRecommendation recommendation = loadRecommendationPort.loadRecommendation(recommendationId);
        if (recommendation == null) {
            throw new RecommendationNotFoundException(recommendationId);
        }
        return recommendation;
    }

    @Override
    public List<LineupRecommendation> getRecommendationsForLineup(LineupId lineupId) {
        return loadRecommendationPort.loadRecommendationsForLineup(lineupId);
    }

    @Override
    public synchronized boolean completeWithAdvice(RecommendationId recommendationId, LineupAdvice advice) {
        Optional<LineupRecommendation> pending = loadPending(recommendationId);
        pending.ifPresent(recommendation -> completed(recommendation, recommendation.completeWithAdvice(advice)));
        return pending.isPresent();
    }

    @Override
    public synchronized boolean completeWithFallback(RecommendationId recommendationId, String reason) {
        Optional<LineupRecommendation> pending = loadPending(recommendationId);
        pending.ifPresent(recommendation -> completed(recommendation, recommendation.completeWithFallback(reason)));
        return pending.isPresent();
    }

    @Override
    public synchronized int completeOverdueRecommendations() {
        Instant now = Instant.now();
        List<LineupRecommendation> overdue = loadRecommendationPort.loadPendingRecommendations().stream()
                .filter(recommendation -> recommendation.isOverdue(now, timeout))
                .toList();
        for (LineupRecommendation recommendation : overdue) {
            completed(recommendation, recommendation.completeWithFallback(
                    "KI-Dienst hat nicht innerhalb von " + timeout.toSeconds() + " s geantwortet"));
        }
        return overdue.size();
    }

    // helpers
    private LineupRecommendation askAdvisor(LineupRecommendation recommendation, PlayerRanking ranking) {
        // stored before the AI service is asked: an asynchronous answer may arrive before this method returns
        saveRecommendationPort.saveRecommendation(recommendation);

        Map<PlayerId, String> names = loadPlayerNamesPort.loadPlayerNames(recommendation.getCandidates());
        List<LineupAdvisorPort.Candidate> candidates = recommendation.getCandidates().stream()
                .map(id -> new LineupAdvisorPort.Candidate(id, names.get(id), ranking.entryOf(id).orElse(null)))
                .toList();
        List<PlayerId> plannedSingles = recommendation.getPlanned() == null ? List.of() : recommendation.getPlanned().composition().singles();
        try {
            Optional<LineupAdvice> advice = lineupAdvisorPort.requestAdvice(new LineupAdvisorPort.AdviceRequest(
                    recommendation.getId(), recommendation.getFormat(), candidates, plannedSingles));
            // empty: asynchronous interaction, the answer arrives via CompleteLineupRecommendationUseCase
            advice.ifPresent(answer -> completed(recommendation, recommendation.completeWithAdvice(answer)));
        } catch (LineupAdvisorPort.AdvisorUnavailableException e) {
            log.warn("AI service unavailable for recommendation {}: {}", recommendation.getId(), e.getMessage());
            completed(recommendation, recommendation.completeWithFallback("KI-Dienst nicht erreichbar"));
        }
        return recommendation;
    }

    private void completed(LineupRecommendation recommendation, Optional<LineupChangeSuggested> changeSuggested) {
        saveRecommendationPort.saveRecommendation(recommendation);
        changeSuggested.ifPresent(publishLineupEventPort::publishLineupChangeSuggested);
        notifyRecommendationCompletedPort.recommendationCompleted(recommendation.getId());
    }

    private Squad loadSquad(TeamId teamId) {
        Squad squad = loadSquadPort.loadSquad(teamId);
        if (squad == null) {
            throw new TeamNotFoundException(teamId);
        }
        return squad;
    }

    private PlayerRanking loadRanking(TeamId teamId) {
        try {
            return loadPlayerRankingPort.loadPlayerRanking(teamId);
        } catch (ExternalServiceUnavailableException e) {
            // the ranking only enriches the request - without it the AI service still gets all candidates
            log.warn("Ranking of team {} unavailable, asking the AI service without it: {}", teamId, e.getMessage());
            return PlayerRanking.empty(teamId);
        }
    }

    private Optional<LineupRecommendation> loadPending(RecommendationId recommendationId) {
        LineupRecommendation recommendation = loadRecommendationPort.loadRecommendation(recommendationId);
        if (recommendation == null || recommendation.getStatus() != RecommendationStatus.PENDING) {
            // late answer (after the timeout) or duplicate message - nothing to do
            log.info("Ignoring answer for recommendation {}: unknown or already completed", recommendationId);
            return Optional.empty();
        }
        return Optional.of(recommendation);
    }
    /**
     * Used by the lineup proposal workflow: squad, availability and ranking were already collected by the workflow.
     */
    @Override
    public LineupRecommendation request(CompleteLineupRecommendationRequestCommand command) {
        LineupRecommendation recommendation = LineupRecommendation.request(command.matchId(), command.squad(), command.availability());

        return askAdvisor(recommendation, command.playerRanking());
    }
}
