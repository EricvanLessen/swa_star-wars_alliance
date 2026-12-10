package de.rwth.matchday.match.adapter.out.player;

import de.rwth.matchday.match.port.out.PlayerPort;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * (outgoing) Rest Adapter for player Service
 */
@Component
@RequiredArgsConstructor
public class PlayerClient implements PlayerPort {
    private final RestClient client;

    /**
     * default constructor
     * @param url url of player service (defined in application properties)
     */
    @Autowired
    public PlayerClient(@Value("${player.service.url}") String url) {
        client = RestClient.builder().baseUrl(url).build();
    }
    public Team getTeam(de.rwth.matchday.match.domain.model.match.Team team) {
        try {
            return client.get().uri(uri -> uri.path("/teams/{id}").build(team)).retrieve().body(Team.class);
        }catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Player Service unavailable", e);
        }
    }
    public Player getPlayer(de.rwth.matchday.match.domain.model.individualmatch.Player player) {
        try {
            return client.get().uri(uri -> uri.path("/players/{id}").build(player)).retrieve().body(Player.class);
        }catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Player Service unavailable", e);
        }
    }
}
