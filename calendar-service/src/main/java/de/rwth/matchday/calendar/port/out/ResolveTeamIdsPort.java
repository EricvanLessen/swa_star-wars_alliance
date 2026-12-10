package de.rwth.matchday.calendar.port.out;

import de.rwth.matchday.calendar.domain.TeamId;
import java.util.Set;

public interface ResolveTeamIdsPort {
    Set<TeamId> resolveTeamIds(String homeTeamName, String guestTeamName);
}