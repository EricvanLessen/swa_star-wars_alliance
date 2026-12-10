package de.rwth.matchday.ranking.domain;

import de.rwth.matchday.ranking.domain.model.exception.InvalidResultException;
import de.rwth.matchday.ranking.domain.model.exception.InvalidSeasonException;
import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.standing.ConfirmedResult;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StandingsTest {
    private final MatchId match = new MatchId();
    private final TeamId team = new TeamId();

    @Test
    void onlyConfirmedCompletedResultsCanEnterStandings() {
        assertThatThrownBy(() -> new ConfirmedResult(match, "2026-27", team, MatchOutcome.PENDING))
                .isInstanceOf(InvalidResultException.class);
        assertThatThrownBy(() -> new ConfirmedResult(match, "2026-27", team, null))
                .isInstanceOf(InvalidResultException.class);
        assertThatThrownBy(() -> new ConfirmedResult(match, " ", team, MatchOutcome.OWN_WIN))
                .isInstanceOf(InvalidSeasonException.class);
        assertThat(new ConfirmedResult(match, " 2026-27 ", team, MatchOutcome.DRAW).season()).isEqualTo("2026-27");
    }
}
