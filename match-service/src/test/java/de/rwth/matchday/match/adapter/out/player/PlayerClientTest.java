/**package de.rwth.matchday.match.adapter.out.player;

import com.sun.net.httpserver.HttpServer;
import de.rwth.matchday.match.domain.model.match.Team;
import de.rwth.matchday.match.port.out.PlayerPort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerClientTest {
    private HttpServer playerService;

    @AfterEach
    void stopPlayerService() {
        playerService.stop(0);
    }

    @Test
    void teamMembersOfPlayerServiceAreMappedToTheirIds() throws IOException {
        UUID teamId = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        // response of player-service GET /teams/{id}
        String team = "{\"id\":\"" + teamId + "\",\"name\":\"Herren 1\",\"matchFormat\":\"SIX_PLAYER\",\"members\":[{\"playerId\":\"" + first + "\"},{\"playerId\":\"" + second + "\"}]}";
        startPlayerService("/teams/" + teamId, team);

        PlayerPort.Team result = new PlayerClient("http://127.0.0.1:" + playerService.getAddress().getPort()).getTeam(new Team(teamId));

        assertEquals(teamId, result.id());
        assertEquals("SIX_PLAYER", result.matchFormat());
        assertEquals(List.of(first, second), result.members());
    }

    private void startPlayerService(String path, String json) throws IOException {
        playerService = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        playerService.createContext(path, exchange -> {
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        playerService.start();
    }
}
*/