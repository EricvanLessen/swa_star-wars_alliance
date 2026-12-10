package de.rwth.matchday.lineup.adapter.in.web;

import de.rwth.matchday.lineup.adapter.out.player.DummyPlayerDataAdapter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Whole service with dummy player data; llm-service is not running, so the fallback is used.
 */
@SpringBootTest(properties = {"lineup.squad.source=dummy", "llm.service.url=http://localhost:1"})
@AutoConfigureMockMvc
class LineupHttpIntegrationTest {
    private static final String TEAM = DummyPlayerDataAdapter.HERREN_1.toString();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    private static String player(int position) {
        return String.format("22222222-2222-2222-0001-%012d", position);
    }

    private ResultActions post(String url, Object body) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    @Test
    void recommendProposeReviewConfirm() throws Exception {
        String matchId = UUID.randomUUID().toString();
        String scheduleId = UUID.randomUUID().toString();

        String recommendation = post("/lineup-recommendations", Map.of("matchId", matchId, "scheduleId", scheduleId, "teamId", TEAM))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("http://localhost/lineup-recommendations/")))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.source").value("FALLBACK"))
                .andExpect(jsonPath("$.matchId").value(matchId))
                .andExpect(jsonPath("$.singles", hasSize(6)))
                .andReturn().getResponse().getContentAsString();
        JsonNode suggestion = objectMapper.readTree(recommendation);

        // the suggestion can be proposed as it is
        String lineup = post("/lineups", Map.of("matchId", matchId, "scheduleId", scheduleId, "teamId", TEAM, "proposedBy", player(1),
                "singles", suggestion.get("singles"), "doubles", suggestion.get("doubles")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PROPOSED"))
                .andReturn().getResponse().getContentAsString();
        String lineupId = objectMapper.readTree(lineup).get("id").asText();

        post("/lineups", Map.of("matchId", matchId, "teamId", TEAM, "proposedBy", player(1),
                "singles", suggestion.get("singles"), "doubles", suggestion.get("doubles")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LINEUP_ALREADY_EXISTS_FOR_MATCH_EXCEPTION"));

        post("/lineups/" + lineupId + "/review", Map.of("reviewedBy", player(1)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REVIEWER_MUST_DIFFER_FROM_PROPOSER_EXCEPTION"));
        post("/lineups/" + lineupId + "/confirmation", Map.of("confirmedBy", player(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ILLEGAL_LINEUP_TRANSITION_EXCEPTION"));
        post("/lineups/" + lineupId + "/review", Map.of("reviewedBy", player(7)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVIEWED"));
        post("/lineups/" + lineupId + "/confirmation", Map.of("confirmedBy", player(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.scheduleId").value(scheduleId))
                .andExpect(jsonPath("$.confirmedBy").value(player(1)));

        mockMvc.perform(get("/lineups").param("matchId", matchId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void checkPlannedLineup() throws Exception {
        String matchId = UUID.randomUUID().toString();
        java.util.List<String> singles = java.util.List.of(player(1), player(2), player(3), player(4), player(5), player(6));
        java.util.List<java.util.List<String>> doubles = java.util.List.of(java.util.List.of(player(1), player(2)),
                java.util.List.of(player(3), player(4)), java.util.List.of(player(5), player(6)));
        String lineup = post("/lineups", Map.of("matchId", matchId, "teamId", TEAM, "proposedBy", player(1),
                "singles", singles, "doubles", doubles))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String lineupId = objectMapper.readTree(lineup).get("id").asText();

        // llm-service is not running: the fallback keeps the planned lineup
        post("/lineups/" + lineupId + "/checks", Map.of("requestedBy", player(2)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("http://localhost/lineup-recommendations/")))
                .andExpect(jsonPath("$.trigger").value("CHECK_REQUESTED"))
                .andExpect(jsonPath("$.lineupId").value(lineupId))
                .andExpect(jsonPath("$.requestedBy").value(player(2)))
                .andExpect(jsonPath("$.plannedSingles", hasSize(6)))
                .andExpect(jsonPath("$.source").value("FALLBACK"))
                .andExpect(jsonPath("$.verdict").value("KEEP_PLANNED"))
                .andExpect(jsonPath("$.changes", hasSize(0)));
        mockMvc.perform(get("/lineups/" + lineupId + "/checks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        post("/lineups/" + lineupId + "/checks", Map.of("requestedBy", UUID.randomUUID().toString()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOT_A_TEAM_MEMBER_EXCEPTION"));
        post("/lineups/" + lineupId + "/review", Map.of("reviewedBy", player(7))).andExpect(status().isOk());
        post("/lineups/" + lineupId + "/confirmation", Map.of("confirmedBy", player(1))).andExpect(status().isOk());
        post("/lineups/" + lineupId + "/checks", Map.of("requestedBy", player(2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LINEUP_NOT_OPEN_EXCEPTION"));
    }

    @Test
    void errors() throws Exception {
        String matchId = UUID.randomUUID().toString();
        mockMvc.perform(get("/lineups/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("LINEUP_NOT_FOUND_EXCEPTION"));
        mockMvc.perform(get("/lineups/not-a-uuid"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/lineups")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"matchId\": "))
                .andExpect(status().isBadRequest());
        // syntactically fine, but proposedBy and doubles are missing (command validation)
        post("/lineups", Map.of("matchId", matchId, "teamId", TEAM, "singles", java.util.List.of(player(1))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION_EXCEPTION"))
                .andExpect(jsonPath("$.errors", hasSize(2)));
        post("/lineups", Map.of("matchId", matchId, "teamId", TEAM, "proposedBy", player(1),
                "singles", java.util.List.of(player(1), player(2)), "doubles", java.util.List.of(java.util.List.of(player(1), player(2)))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("WRONG_NUMBER_OF_PLAYERS_EXCEPTION"));
        post("/lineup-recommendations", Map.of("matchId", matchId, "teamId", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEAM_NOT_FOUND_EXCEPTION"));
    }
}
