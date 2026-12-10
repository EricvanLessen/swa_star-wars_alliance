package de.rwth.matchday.calendar.adapter.out.messaging.kafka;

import de.rwth.matchday.calendar.domain.ScheduledMatch;
import de.rwth.matchday.calendar.domain.TeamId;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CalendarEventPayload(
        UUID matchId,
        List<UUID> teamIds,
        Instant startTimestamp,
        Instant endTimestamp,
        String homeTeam,
        String guestTeam,
        String matchLocation,
        String season,
        int matchDay,
        String details) {

    public static CalendarEventPayload from(ScheduledMatch match, String details) {
        return new CalendarEventPayload(
                match.getId().value(),
                match.getTeamIds().stream().map(TeamId::value).toList(),
                match.getTimeSlot().start(),
                match.getTimeSlot().end(),
                match.getHomeTeam(),
                match.getGuestTeam(),
                match.getMatchLocation(),
                match.getSeason(),
                match.getMatchDay(),
                details);
    }
}