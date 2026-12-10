package de.rwth.matchday.ranking.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PlayerRatingHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void fullTtrLifecycleAndIdempotencyOverHttp() throws Exception {
        UUID playerId = UUID.randomUUID();
        UUID matchId = UUID.randomUUID();

        // 1. Initialize rating (default K=16)
        mockMvc.perform(put("/rankings/players/{playerId}/ttr", playerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"initialTtr": 1500}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.playerId").value(playerId.toString()))
            .andExpect(jsonPath("$.currentTtr").value(1500))
            .andExpect(jsonPath("$.kFactor").value(16))
            .andExpect(jsonPath("$.matchesPlayed").value(0));

        // 2. Record singles win against equal opponent -> +8
        mockMvc.perform(put("/rankings/players/{playerId}/ttr/matches/{matchId}", playerId, matchId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"opponentTtr": 1500, "won": true}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.previousTtr").value(1500))
            .andExpect(jsonPath("$.newTtr").value(1508))
            .andExpect(jsonPath("$.delta").value(8))
            .andExpect(jsonPath("$.matchesPlayed").value(1));

        // 3. Replay exact same match -> idempotent, still 1508
        mockMvc.perform(put("/rankings/players/{playerId}/ttr/matches/{matchId}", playerId, matchId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"opponentTtr": 1500, "won": true}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.newTtr").value(1508))
            .andExpect(jsonPath("$.matchesPlayed").value(1));

        // 4. Conflicting replay for same matchId -> 400 Bad Request
        mockMvc.perform(put("/rankings/players/{playerId}/ttr/matches/{matchId}", playerId, matchId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"opponentTtr": 1500, "won": false}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").exists())
            .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));

        // 5. Fetch current rating
        mockMvc.perform(get("/rankings/players/{playerId}/ttr", playerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currentTtr").value(1508))
            .andExpect(jsonPath("$.matchesPlayed").value(1));
    }

    @Test
    void returnsBadRequestForUnknownPlayerOrNegativeTtr() throws Exception {
        UUID unknownId = UUID.randomUUID();

        mockMvc.perform(get("/rankings/players/{playerId}/ttr", unknownId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").exists())
            .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));

        mockMvc.perform(put("/rankings/players/{playerId}/ttr", unknownId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"initialTtr": -50}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").exists())
            .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
    }
}