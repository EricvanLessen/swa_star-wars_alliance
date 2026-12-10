package de.rwth.matchday.ranking.domain.model.standing;

import de.rwth.matchday.ranking.domain.model.exception.InvalidResultException;
import de.rwth.matchday.ranking.domain.model.exception.InvalidSeasonException;
import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.team.TeamId;

import java.util.Objects;

/**
 * Value Object - immutable snapshot of a confirmed team match result received from match-service.
 * Ranking does not own the match and does not decide when its confirmation is valid.
 * Stored per match id: a corrected result replaces the previous snapshot.
 */
public record ConfirmedResult(MatchId matchId, String season, TeamId teamId, MatchOutcome outcome) {

    public ConfirmedResult {
        Objects.requireNonNull(matchId, "matchId must not be null");
        Objects.requireNonNull(teamId, "teamId must not be null");
        if (season == null || season.isBlank()) {
            throw new InvalidSeasonException();
        }
        season = season.strip();
        if (outcome == null || outcome == MatchOutcome.PENDING) {
            throw new InvalidResultException("Nur ein abgeschlossenes, bestätigtes Ergebnis (OWN_WIN, OPPONENT_WIN, DRAW) kann gewertet werden.");
        }
    }
}
