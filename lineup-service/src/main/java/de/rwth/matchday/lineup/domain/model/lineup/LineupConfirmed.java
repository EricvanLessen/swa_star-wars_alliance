package de.rwth.matchday.lineup.domain.model.lineup;

import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.TeamId;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain Event - raised by {@link Lineup#confirm(PlayerId)}; carries the full lineup (event-carried state transfer)
 * so that consumers (match-service) do not have to call back.
 */
public record LineupConfirmed(LineupId lineupId, MatchId matchId, TeamId teamId, MatchFormat format,
                              LineupComposition composition, PlayerId confirmedBy, Instant confirmedAt, UUID scheduleId) {
}
