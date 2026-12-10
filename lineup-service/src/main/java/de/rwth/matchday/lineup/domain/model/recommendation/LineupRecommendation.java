package de.rwth.matchday.lineup.domain.model.recommendation;

import de.rwth.matchday.common.exceptions.DomainException;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.exception.LineupNotOpenException;
import de.rwth.matchday.lineup.domain.model.exception.NotATeamMemberException;
import de.rwth.matchday.lineup.domain.model.exception.NotEnoughAvailablePlayersException;
import de.rwth.matchday.lineup.domain.model.exception.RecommendationAlreadyCompletedException;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupComposition;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.domain.service.LineupRules;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Aggregate Root - a lineup suggestion for the captain.
 * It is a resource of its own because the AI service may answer asynchronously (Exercise 5, Task 2.2).
 * Whatever the AI answers, the result always satisfies the lineup rules: invalid answers are replaced by the fallback.
 * <p>
 * A recommendation can also check a planned lineup (use cases "check before the match" and "check after a ranking
 * update"): the suggestion is then compared with the planned singles and gets a {@link CheckVerdict}.
 */
@Getter
public class LineupRecommendation {
    private final RecommendationId id;
    private final MatchId matchId;
    private final TeamId teamId;
    private final MatchFormat format;
    private final List<PlayerId> candidates;
    private final Instant requestedAt;
    private final RecommendationTrigger trigger;
    private final PlannedLineup planned;         // null unless a planned lineup is checked
    private final PlayerId requestedBy;          // null if the system asked (ranking update) or nobody is known
    private final MatchId triggeringMatchId;     // played match whose result updated the ranking (RANKING_UPDATED)
    // completed by scheduler/Kafka threads while GET requests read it: volatile and written last in complete()
    private volatile RecommendationStatus status;
    private RecommendationSource source;
    private LineupComposition composition;
    private String rationale;
    private Instant completedAt;

    /**
     * full constructor - used to reconstitute a recommendation (e.g. by a persistence adapter)
     */
    public LineupRecommendation(RecommendationId id, MatchId matchId, TeamId teamId, MatchFormat format,
                                List<PlayerId> candidates, Instant requestedAt, RecommendationTrigger trigger,
                                PlannedLineup planned, PlayerId requestedBy, MatchId triggeringMatchId,
                                RecommendationStatus status, RecommendationSource source,
                                LineupComposition composition, String rationale, Instant completedAt) {
        this.id = id;
        this.matchId = matchId;
        this.teamId = teamId;
        this.format = format;
        this.candidates = List.copyOf(candidates);
        this.requestedAt = requestedAt;
        this.trigger = trigger;
        this.planned = planned;
        this.requestedBy = requestedBy;
        this.triggeringMatchId = triggeringMatchId;
        this.status = status;
        this.source = source;
        this.composition = composition;
        this.rationale = rationale;
        this.completedAt = completedAt;
    }

    /**
     * Candidates are the available squad members in squad order; there have to be enough of them for the format.
     */
    public static LineupRecommendation request(MatchId matchId, Squad squad, Availability availability) {
        return new LineupRecommendation(new RecommendationId(), matchId, squad.teamId(), squad.format(),
                availableCandidates(squad.format(), squad, availability), Instant.now(),
                RecommendationTrigger.RECOMMENDATION_REQUESTED, null, null, null,
                RecommendationStatus.PENDING, null, null, null, null);
    }

    /**
     * Use case 2: before the match a team member (usually the captain) asks whether the planned lineup is good.
     */
    public static LineupRecommendation checkOnRequest(Lineup lineup, Squad squad, Availability availability, PlayerId requestedBy) {
        if (!squad.contains(requestedBy)) {
            throw new NotATeamMemberException(requestedBy, "prüfen lassen");
        }
        return check(lineup, squad, availability, RecommendationTrigger.CHECK_REQUESTED, requestedBy, null);
    }

    /**
     * Use case 1: the result of playedMatch updated the internal ranking - is the planned lineup still good?
     */
    public static LineupRecommendation checkAfterRankingUpdate(Lineup lineup, Squad squad, Availability availability, MatchId playedMatch) {
        return check(lineup, squad, availability, RecommendationTrigger.RANKING_UPDATED, null, playedMatch);
    }

    /**
     * Uses the AI ranking if it passes the lineup rules, otherwise falls back.
     *
     * @return the domain event that has to be published if a planned lineup should be changed
     */
    public Optional<LineupChangeSuggested> completeWithAdvice(LineupAdvice advice) {
        requirePending();
        try {
            LineupRules.checkRanking(format, candidates, advice.ranking());
        } catch (DomainException e) {
            return completeWithFallback("KI-Antwort verworfen: " + e.getMessage());
        }
        LineupComposition suggestion = LineupRules.composeFromRanking(format, advice.ranking());
        if (planned != null && suggestion.singles().equals(planned.composition().singles())) {
            // the AI only ranks players - with unchanged singles the doubles the captain planned are kept
            suggestion = planned.composition();
        }
        complete(RecommendationSource.AI, suggestion, advice.rationale());
        return changeSuggested();
    }

    /**
     * Deterministic suggestion that works without the AI service: the planned lineup if one is checked and all its
     * players are still available, otherwise squad order with doubles 1+2, 3+4, 5+6.
     *
     * @return the domain event that has to be published if a planned lineup should be changed
     */
    public Optional<LineupChangeSuggested> completeWithFallback(String reason) {
        requirePending();
        if (planned != null && candidates.containsAll(planned.composition().singles())) {
            complete(RecommendationSource.FALLBACK, planned.composition(),
                    "Geplante Aufstellung beibehalten, da keine verwendbare KI-Antwort vorliegt (" + reason + ").");
        } else {
            complete(RecommendationSource.FALLBACK, LineupRules.composeFromRanking(format, candidates),
                    "Standardvorschlag nach Mannschaftsreihenfolge, da keine verwendbare KI-Antwort vorliegt (" + reason + ").");
        }
        return changeSuggested();
    }

    public boolean isOverdue(Instant now, Duration timeout) {
        return status == RecommendationStatus.PENDING && requestedAt.plus(timeout).isBefore(now);
    }

    /**
     * @return null as long as the recommendation is pending or if no planned lineup is checked
     */
    public CheckVerdict getVerdict() {
        if (status != RecommendationStatus.COMPLETED || planned == null) {
            return null;
        }
        return composition.singles().equals(planned.composition().singles()) ? CheckVerdict.KEEP_PLANNED : CheckVerdict.CHANGE_SUGGESTED;
    }

    /**
     * Singles positions where the suggestion differs from the planned lineup (empty if nothing is checked or pending).
     */
    public List<PositionChange> getPositionChanges() {
        if (getVerdict() == null) {
            return List.of();
        }
        List<PlayerId> plannedSingles = planned.composition().singles();
        List<PositionChange> changes = new ArrayList<>();
        for (int i = 0; i < plannedSingles.size(); i++) {
            if (!plannedSingles.get(i).equals(composition.singles().get(i))) {
                changes.add(new PositionChange(i + 1, plannedSingles.get(i), composition.singles().get(i)));
            }
        }
        return changes;
    }

    // helpers
    private static LineupRecommendation check(Lineup lineup, Squad squad, Availability availability,
                                              RecommendationTrigger trigger, PlayerId requestedBy, MatchId triggeringMatchId) {
        if (!lineup.isOpen()) {
            throw new LineupNotOpenException(lineup.getId(), lineup.getStatus());
        }
        return new LineupRecommendation(new RecommendationId(), lineup.getMatchId(), lineup.getTeamId(), lineup.getFormat(),
                availableCandidates(lineup.getFormat(), squad, availability), Instant.now(), trigger,
                new PlannedLineup(lineup.getId(), lineup.getComposition()), requestedBy, triggeringMatchId,
                RecommendationStatus.PENDING, null, null, null, null);
    }

    private static List<PlayerId> availableCandidates(MatchFormat format, Squad squad, Availability availability) {
        List<PlayerId> candidates = squad.members().stream().filter(availability::isAvailable).toList();
        if (candidates.size() < format.playerCount()) {
            throw new NotEnoughAvailablePlayersException(format, candidates.size());
        }
        return candidates;
    }

    private Optional<LineupChangeSuggested> changeSuggested() {
        if (getVerdict() != CheckVerdict.CHANGE_SUGGESTED) {
            return Optional.empty();
        }
        return Optional.of(new LineupChangeSuggested(id, planned.lineupId(), matchId, teamId, trigger, triggeringMatchId,
                source, getPositionChanges(), composition, rationale, completedAt));
    }

    private void complete(RecommendationSource source, LineupComposition composition, String rationale) {
        this.source = source;
        this.composition = composition;
        this.rationale = rationale;
        this.completedAt = Instant.now();
        this.status = RecommendationStatus.COMPLETED;
    }

    private void requirePending() {
        if (status != RecommendationStatus.PENDING) {
            throw new RecommendationAlreadyCompletedException(id);
        }
    }
}
