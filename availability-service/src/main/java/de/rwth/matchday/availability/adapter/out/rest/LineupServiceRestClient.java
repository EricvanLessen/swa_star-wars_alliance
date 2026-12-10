package de.rwth.matchday.availability.adapter.out.rest;

import de.rwth.matchday.availability.domain.MatchId;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.out.SendLineupProposalPort;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "lineup.client.provider", havingValue = "rest")
public class LineupServiceRestClient implements SendLineupProposalPort {

    private static final Logger log = LoggerFactory.getLogger(LineupServiceRestClient.class);
    private final RestClient restClient;

    public LineupServiceRestClient(@Value("${lineup.service.url:http://localhost:8083}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    record ProposalRequestDto(UUID matchId, UUID teamId, List<UUID> playerIds) {}

    @Override
    public void sendProposal(MatchId matchId, TeamId teamId, List<PlayerId> availablePlayers) {
        var payload = new ProposalRequestDto(
                matchId.value(),
                teamId.value(),
                availablePlayers.stream().map(PlayerId::value).toList());

        restClient.post()
                .uri("/lineups")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity();

        log.info("Sent lineup proposal to lineup-service for match={} team={} ({} available players)",
                matchId.value(), teamId.value(), availablePlayers.size());
    }
}