package de.rwth.matchday.availability.port.in;

import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.TeamId;
import java.time.Instant;
import java.util.Set;

public interface StartAvailabilityRequestUseCase {
    MatchAvailability startOrRefresh(StartAvailabilityCommand command);

    record StartAvailabilityCommand(
            MatchId matchId,
            Set<TeamId> teamIds,
            Instant kickoffAt,
            String matchLocation,
            String homeTeam,
            String guestTeam,
            boolean rescheduled) {

        public StartAvailabilityCommand(
                MatchId matchId,
                Set<TeamId> teamIds,
                Instant kickoffAt,
                String matchLocation,
                boolean rescheduled) {
            this(matchId, teamIds, kickoffAt, matchLocation, "", "", rescheduled);
        }
    }
}