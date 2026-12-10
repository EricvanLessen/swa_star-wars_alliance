package de.rwth.matchday.llm.adapter.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Whole service offline with the mock model (llm.provider=mock is the default).
 */
@SpringBootTest(properties = "match.service.url=http://localhost:1")
@AutoConfigureMockMvc
class LlmHttpIntegrationTest {
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    private ResultActions postJson(String url, Object body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    private Map<String, Object> adviceRequest(List<UUID> ids) {
        return Map.of("matchFormat", "FOUR_PLAYER", "playersNeeded", 2,
                "candidates", ids.stream().map(id -> Map.of("playerId", id, "name", "Spieler")).toList());
    }

    @Test
    void matchReportWorksOffline() throws Exception {
        postJson("/llm/match-reports", Map.of("team", "Herren 1", "opponent", "TTC", "date", "2026-11-12",
                "ownGames", 9, "opponentGames", 4, "highlights", List.of()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text", startsWith("[MOCK – KEINE KI-ANTWORT]")));
        postJson("/llm/match-reports", Map.of("team", "Herren 1", "opponent", "TTC", "date", "2026-11-12", "ownGames", 0, "opponentGames", 0))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_REPORT_INPUT_EXCEPTION"));
        postJson("/llm/match-reports", Map.of("team", "Herren 1", "opponent", "TTC", "ownGames", 9, "opponentGames", 4))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_MATCH_REPORT_INPUT_EXCEPTION"));
        // match-service is not running
        mockMvc.perform(post("/llm/match-reports/from-match/" + UUID.randomUUID()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("EXTERNAL_SERVICE_UNAVAILABLE_EXCEPTION"));
    }

    @Test
    void synchronousLineupRecommendation() throws Exception {
        postJson("/llm/lineup-recommendations", adviceRequest(List.of(first, second)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ranking", contains(first.toString(), second.toString())))
                .andExpect(jsonPath("$.rationale", startsWith("[MOCK")));
        postJson("/llm/lineup-recommendations", Map.of("matchFormat", "FOUR_PLAYER", "playersNeeded", 2, "candidates", List.of()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION_EXCEPTION"));
        postJson("/llm/lineup-recommendations", adviceRequest(List.of(first, first)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CANDIDATE_EXCEPTION"));
    }

    @Test
    void mockChecksPlannedSinglesByBilanz() throws Exception {
        UUID third = UUID.randomUUID();
        List<Map<String, Object>> candidates = List.of(
                Map.of("playerId", first, "name", "A", "rank", 3, "singlesWins", 0, "singlesLosses", 2, "doublesWins", 0, "doublesLosses", 1),
                Map.of("playerId", second, "name", "B", "rank", 1, "singlesWins", 2, "singlesLosses", 0, "doublesWins", 1, "doublesLosses", 0),
                Map.of("playerId", third, "name", "C"));

        // planned 1. A, 2. B - B has the better Bilanz, reserve C stays behind the planned players
        postJson("/llm/lineup-recommendations", Map.of("matchFormat", "FOUR_PLAYER", "playersNeeded", 2,
                "candidates", candidates, "plannedSingles", List.of(first, second)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ranking", contains(second.toString(), first.toString(), third.toString())))
                .andExpect(jsonPath("$.rationale", startsWith("[MOCK")));
        // without Bilanz the planned order is kept
        postJson("/llm/lineup-recommendations", Map.of("matchFormat", "FOUR_PLAYER", "playersNeeded", 2,
                "candidates", List.of(Map.of("playerId", third), Map.of("playerId", second), Map.of("playerId", first)),
                "plannedSingles", List.of(first, second)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ranking", contains(first.toString(), second.toString(), third.toString())))
                .andExpect(jsonPath("$.rationale").value("[MOCK – KEINE KI-ANTWORT] Geplante Einzelreihenfolge beibehalten."));
    }

    @Test
    void lineupRecommendationJob() throws Exception {
        String location = postJson("/llm/lineup-recommendation-jobs", adviceRequest(List.of(first, second)))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", startsWith("http://localhost/llm/lineup-recommendation-jobs/")))
                .andExpect(jsonPath("$.status").value(anyOf(is("PENDING"), is("DONE"))))
                .andReturn().getResponse().getHeader("Location");
        assertThat(location).isNotNull();
        String path = location.substring("http://localhost".length());

        String status = "PENDING";
        for (int i = 0; i < 50 && status.equals("PENDING"); i++) {
            Thread.sleep(20);
            status = objectMapper.readTree(mockMvc.perform(get(path)).andReturn().getResponse().getContentAsString()).get("status").asText();
        }
        mockMvc.perform(get(path))
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.result.ranking", hasSize(2)))
                .andExpect(jsonPath("$.error").value(nullValue()));
        mockMvc.perform(get("/llm/lineup-recommendation-jobs/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ADVICE_JOB_NOT_FOUND_EXCEPTION"));
        // invalid requests are rejected at once instead of creating a failing job
        postJson("/llm/lineup-recommendation-jobs", Map.of("matchFormat", "SIX_PLAYER", "playersNeeded", 6,
                "candidates", List.of(Map.of("playerId", first))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOT_ENOUGH_CANDIDATES_EXCEPTION"));
    }
}
