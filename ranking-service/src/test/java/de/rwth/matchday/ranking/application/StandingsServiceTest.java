package de.rwth.matchday.ranking.application;

import de.rwth.matchday.ranking.adapter.out.persistence.ConfirmedResultRepositoryMockup;
import de.rwth.matchday.ranking.application.service.StandingsService;
import de.rwth.matchday.ranking.domain.model.exception.InvalidSeasonException;
import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.domain.model.standing.Standing;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import de.rwth.matchday.ranking.port.in.RecordConfirmedResultUseCase.RecordConfirmedResultCommand;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StandingsServiceTest {
    private final ConfirmedResultRepositoryMockup repository = new ConfirmedResultRepositoryMockup();
    private final StandingsService service = new StandingsService(repository, repository);

    private void record(MatchId match, TeamId team, String season, MatchOutcome outcome) {
        service.recordResult(new RecordConfirmedResultCommand(match, team, season, outcome));
    }

    @Test
    void calculatesProvisionalStandingsPerSeason() {
        TeamId a = new TeamId();
        TeamId b = new TeamId();
        record(new MatchId(), a, "2026-27", MatchOutcome.OWN_WIN);
        record(new MatchId(), a, "2026-27", MatchOutcome.DRAW);
        record(new MatchId(), b, "2026-27", MatchOutcome.DRAW);
        record(new MatchId(), b, "2026-27", MatchOutcome.OPPONENT_WIN);
        record(new MatchId(), a, "2027-28", MatchOutcome.OPPONENT_WIN);

        List<Standing> table = service.getStandings("2026-27");
        assertThat(table).containsExactly(new Standing(a, 2, 1, 1, 0, 3, 1), new Standing(b, 2, 0, 1, 1, 1, 2));
        assertThat(service.getStandings("2027-28")).containsExactly(new Standing(a, 1, 0, 0, 1, 0, 1));
        assertThat(service.getStandings("2025-26")).isEmpty();
    }

    @Test
    void correctedResultIsReplacedWithoutDoubleCounting() {
        TeamId team = new TeamId();
        MatchId match = new MatchId();
        record(match, team, "2026-27", MatchOutcome.OWN_WIN);
        record(match, team, "2026-27", MatchOutcome.OWN_WIN);
        assertThat(service.getStandings("2026-27")).containsExactly(new Standing(team, 1, 1, 0, 0, 2, 1));

        record(match, team, "2026-27", MatchOutcome.OPPONENT_WIN);
        assertThat(service.getStandings("2026-27")).containsExactly(new Standing(team, 1, 0, 0, 1, 0, 1));
    }

    @Test
    void tiesShareTheRankWithoutInventingLeagueTieBreaks() {
        record(new MatchId(), new TeamId(), "2026-27", MatchOutcome.DRAW);
        record(new MatchId(), new TeamId(), "2026-27", MatchOutcome.DRAW);

        assertThat(service.getStandings("2026-27")).extracting(Standing::rank).containsExactly(1, 1);
    }

    @Test
    void rejectsBlankSeason() {
        assertThatThrownBy(() -> service.getStandings(" ")).isInstanceOf(InvalidSeasonException.class);
    }
}
