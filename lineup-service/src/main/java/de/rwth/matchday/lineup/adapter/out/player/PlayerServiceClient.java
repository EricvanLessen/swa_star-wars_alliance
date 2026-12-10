package de.rwth.matchday.lineup.adapter.out.player;

import de.rwth.matchday.lineup.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.lineup.application.exception.TeamWithoutMatchFormatException;
import de.rwth.matchday.lineup.common.RestClients;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.domain.model.team.Squad;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.out.LoadPlayerNamesPort;
import de.rwth.matchday.lineup.port.out.LoadSquadPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.*;

/**
 * (outgoing) Rest Adapter for player-service.
 * Anti-corruption layer: the player-service team is translated into the lineup's {@link Squad}.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "lineup.squad.source", havingValue = "player-service", matchIfMissing = true)
public class PlayerServiceClient implements LoadSquadPort, LoadPlayerNamesPort {
    private final RestClient client;

    // JSON of player-service (GET /teams/{id}, GET /players/{id}) - only the fields we need
    record TeamResponse(UUID id, String name, String matchFormat, List<Member> members) {
    }

    record Member(UUID playerId) {
    }

    record PlayerResponse(UUID id, String name) {
    }

    public PlayerServiceClient(@Value("${player.service.url}") String url,
                               @Value("${http.client.connect-timeout:2s}") Duration connectTimeout,
                               @Value("${http.client.read-timeout:10s}") Duration readTimeout) {
        this.client = RestClients.create(url, connectTimeout, readTimeout);
    }

    @Override
    public Squad loadSquad(TeamId teamId) {
        TeamResponse team;
        try {
            team = client.get().uri("/teams/{id}", teamId.teamId()).retrieve().body(TeamResponse.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RestClientException e) {
            throw new ExternalServiceUnavailableException("player-service", e);
        }
        if (team == null) {
            return null;
        }
        if (team.matchFormat() == null) {
            throw new TeamWithoutMatchFormatException(teamId);
        }
        List<PlayerId> members = team.members() == null ? List.of() : team.members().stream()
                .filter(Objects::nonNull)
                .map(member -> new PlayerId(member.playerId()))
                .toList();
        return new Squad(teamId, MatchFormat.valueOf(team.matchFormat()), members);
    }

    @Override
    public Map<PlayerId, String> loadPlayerNames(Collection<PlayerId> playerIds) {
        Map<PlayerId, String> names = new HashMap<>();
        for (PlayerId playerId : playerIds) {
            try {
                PlayerResponse player = client.get().uri("/players/{id}", playerId.playerId()).retrieve().body(PlayerResponse.class);
                if (player != null && player.name() != null) {
                    names.put(playerId, player.name());
                }
            } catch (RestClientException e) {
                log.warn("Could not load name of player {}: {}", playerId, e.getMessage());
            }
        }
        return names;
    }



}
