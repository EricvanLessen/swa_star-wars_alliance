package de.rwth.matchday.calendar.adapter.out.rest;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import de.rwth.matchday.calendar.domain.TeamId;
import de.rwth.matchday.calendar.port.out.ResolveTeamIdsPort;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "team.resolver.provider", havingValue = "rest")
public class PlayerServiceTeamResolver implements ResolveTeamIdsPort {

    private static final Logger log = LoggerFactory.getLogger(PlayerServiceTeamResolver.class);
    private final RestClient restClient;

    public PlayerServiceTeamResolver(@Value("${player.service.url:http://localhost:8081}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RemoteTeamDto(UUID id, String name) {}

    @Override
    public Set<TeamId> resolveTeamIds(String homeTeamName, String guestTeamName) {
        List<RemoteTeamDto> teams = restClient.get()
                .uri("/teams")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        if (teams == null || teams.isEmpty()) {
            return Set.of();
        }

        String homeNorm = normalize(homeTeamName);
        String guestNorm = normalize(guestTeamName);
        Set<TeamId> matched = new LinkedHashSet<>();

        for (RemoteTeamDto team : teams) {
            if (team.id() == null || team.name() == null) continue;
            String candidate = normalize(team.name());
            if (candidate.equals(homeNorm) || candidate.equals(guestNorm)) {
                matched.add(new TeamId(team.id()));
            }
        }

        if (matched.isEmpty()) {
            log.warn("No registered teams matched '{}' or '{}'", homeTeamName, guestTeamName);
        }
        return Set.copyOf(matched);
    }

    private String normalize(String value) {
        return value == null ? "" : value.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}