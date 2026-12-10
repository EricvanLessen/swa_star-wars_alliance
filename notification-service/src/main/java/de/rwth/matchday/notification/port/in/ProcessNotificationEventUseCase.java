package de.rwth.matchday.notification.port.in;

import de.rwth.matchday.notification.domain.MatchId;
import de.rwth.matchday.notification.domain.NotificationEventType;
import de.rwth.matchday.notification.domain.PlayerId;
import de.rwth.matchday.notification.domain.TeamId;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public interface ProcessNotificationEventUseCase {
    void process(NotificationEventCommand command);

    record MatchSummary(
            int matchDay,
            Instant startTimestamp,
            Instant endTimestamp,
            String homeTeam,
            String guestTeam,
            String matchLocation,
            String season) {}

    record NotificationEventCommand(
            NotificationEventType eventType,
            MatchId matchId,
            Set<PlayerId> playerIds,
            Set<TeamId> teamIds,
            Instant kickoffAt,
            String matchLocation,
            String homeTeam,
            String guestTeam,
            Integer matchDay,
            String season,
            String extraDetails,
            List<MatchSummary> scheduledMatches) {

        public NotificationEventCommand {
            if (eventType == null) throw new IllegalArgumentException("eventType is required");
            playerIds = playerIds == null ? Set.of() : Set.copyOf(playerIds);
            teamIds = teamIds == null ? Set.of() : Set.copyOf(teamIds);
            scheduledMatches = scheduledMatches == null ? List.of() : List.copyOf(scheduledMatches);
            if (playerIds.isEmpty() && teamIds.isEmpty()) {
                throw new IllegalArgumentException("Either playerIds or teamIds must be provided");
            }
        }

        public NotificationEventCommand(
                NotificationEventType eventType,
                MatchId matchId,
                Set<PlayerId> playerIds,
                Set<TeamId> teamIds,
                Instant kickoffAt,
                String matchLocation,
                String extraDetails) {
            this(eventType, matchId, playerIds, teamIds, kickoffAt, matchLocation,
                    null, null, null, null, extraDetails, List.of());
        }
    }
}