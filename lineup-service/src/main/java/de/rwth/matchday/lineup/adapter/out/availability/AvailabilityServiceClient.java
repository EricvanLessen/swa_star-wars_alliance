package de.rwth.matchday.lineup.adapter.out.availability;

import de.rwth.matchday.lineup.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.lineup.common.RestClients;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.port.out.LoadAvailabilityPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * (outgoing) Rest Adapter for the availability-service (branch availability_calender_service):
 * GET /availabilities/matches/{matchId} -> {"matchId": ..., "playerIds": [...]}
 */
@Component
@ConditionalOnProperty(name = "lineup.availability.source", havingValue = "availability-service")
public class AvailabilityServiceClient implements LoadAvailabilityPort {
    private final RestClient client;

    record AvailablePlayersResponse(UUID matchId, List<UUID> playerIds) {
    }

    public AvailabilityServiceClient(@Value("${availability.service.url}") String url,
                                     @Value("${http.client.connect-timeout:2s}") Duration connectTimeout,
                                     @Value("${http.client.read-timeout:10s}") Duration readTimeout) {
        this.client = RestClients.create(url, connectTimeout, readTimeout);
    }

    @Override
    public Availability loadAvailability(MatchId matchId) {
        try {
            AvailablePlayersResponse response = client.get().uri("/availabilities/matches/{id}", matchId.matchId())
                    .retrieve().body(AvailablePlayersResponse.class);
            List<UUID> playerIds = response == null || response.playerIds() == null ? List.of() : response.playerIds();
            return Availability.of(playerIds.stream().map(PlayerId::new).collect(Collectors.toSet()));
        } catch (RestClientException e) {
            throw new ExternalServiceUnavailableException("availability-service", e);
        }
    }
}
