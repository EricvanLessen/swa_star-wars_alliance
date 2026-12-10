package de.rwth.matchday.lineup.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"lineup.squad.source=player-service", "player.service.url=http://localhost:1"})
@AutoConfigureMockMvc
class PlayerServiceUnavailableHttpTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void downstreamUnavailableIs503() throws Exception {
        mockMvc.perform(post("/lineup-recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matchId\":\"" + UUID.randomUUID() + "\",\"teamId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("EXTERNAL_SERVICE_UNAVAILABLE_EXCEPTION"));
    }
}
