package de.rwth.matchday.calendar.port.in;

import de.rwth.matchday.calendar.domain.LeagueFixture;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import java.util.List;

public interface ImportFixturesUseCase {
    ImportResult importFixtures(ImportFixturesCommand command);

    record ImportFixturesCommand(List<LeagueFixture> fixtures) {
        public ImportFixturesCommand {
            if (fixtures == null || fixtures.isEmpty()) {
                throw new IllegalArgumentException("At least one fixture is required");
            }
            fixtures = List.copyOf(fixtures);
        }
    }

    record ImportResult(int created, int updated, List<ScheduledMatch> matches) {}
}