package de.rwth.matchday.availability.adapter.out.rest;

import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.out.SendLineupProposalPort;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lineup.client.provider", havingValue = "none", matchIfMissing = true)
public class NoOpLineupClient implements SendLineupProposalPort {

    private static final Logger log = LoggerFactory.getLogger(NoOpLineupClient.class);

    @Override
    public void sendProposal(MatchId matchId, TeamId teamId, List<PlayerId> availablePlayers) {
        log.debug("[NoOp] Would POST /lineups match={} team={} players={}",
                matchId.value(), teamId.value(), availablePlayers.size());
    }
}