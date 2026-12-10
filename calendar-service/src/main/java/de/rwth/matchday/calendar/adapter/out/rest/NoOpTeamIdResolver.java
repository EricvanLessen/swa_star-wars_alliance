package de.rwth.matchday.calendar.adapter.out.rest;

import de.rwth.matchday.calendar.domain.TeamId;
import de.rwth.matchday.calendar.port.out.ResolveTeamIdsPort;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "team.resolver.provider", havingValue = "none", matchIfMissing = true)
public class NoOpTeamIdResolver implements ResolveTeamIdsPort {

    private static final Logger log = LoggerFactory.getLogger(NoOpTeamIdResolver.class);

    @Override
    public Set<TeamId> resolveTeamIds(String homeTeamName, String guestTeamName) {
        log.debug("[NoOp] Skipping team ID resolution for '{}' vs '{}'", homeTeamName, guestTeamName);
        return Set.of();
    }
}