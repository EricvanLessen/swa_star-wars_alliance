package de.rwth.matchday.availability.adapter.out.rest;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.domain.TeamId;
import de.rwth.matchday.availability.port.out.LoadTeamPlayersPort;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PlayerServiceRestClient implements LoadTeamPlayersPort {

    private final RestClient restClient;

    public PlayerServiceRestClient(@Value("${player.service.url:http://localhost:8081}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RemoteTeamDto(UUID id, String name, List<JsonNode> members) {}

    @Override
    public Map<TeamId, Set<PlayerId>> loadPlayersForTeams(Set<TeamId> teamIds) {
        Map<TeamId, Set<PlayerId>> result = new LinkedHashMap<>();
        for (TeamId teamId : teamIds) {
            RemoteTeamDto team = restClient.get()
                    .uri("/teams/{teamId}", teamId.value())
                    .retrieve()
                    .body(RemoteTeamDto.class);
            Set<PlayerId> members = new LinkedHashSet<>();
            if (team != null && team.members() != null) {
                team.members().stream()
                        .map(PlayerServiceRestClient::extractPlayerId)
                        .forEach(members::add);
            }
            result.put(teamId, Set.copyOf(members));
        }
        return Collections.unmodifiableMap(result);
    }

    private static PlayerId extractPlayerId(JsonNode node) {
        if (node.isTextual()) return new PlayerId(UUID.fromString(node.asText()));
        if (node.hasNonNull("playerId")) return new PlayerId(UUID.fromString(node.get("playerId").asText()));
        if (node.hasNonNull("id")) return new PlayerId(UUID.fromString(node.get("id").asText()));
        throw new IllegalArgumentException("Unsupported team member format from player-service: " + node);
    }
}