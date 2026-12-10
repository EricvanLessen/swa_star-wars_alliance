package de.rwth.matchday.ranking.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Whole service, messaging.provider=none (events are only logged).
 */
@SpringBootTest
@AutoConfigureMockMvc
class RankingHttpIntegrationTest {
    @Autowired
    private MockMvc mvc;

    private final String team = UUID.randomUUID().toString();
    private final String p1 = UUID.randomUUID().toString();
    private final String p2 = UUID.randomUUID().toString();

    private ResultActions put(String url, String json) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // same JSON as the data of a MatchResultConfirmedEvent (incl. fields ranking ignores)
    private String matchResult(String matchId, String season, String doublesSets, String singleSets) {
        return """
                {"matchId":"%s","teamId":"%s","season":"%s","opponent":"TTC Würselen","date":"2026-11-28","format":"SIX_PLAYER","result":"OWN_WIN",
                 "individualMatches":[
                   {"slot":1,"type":"DOUBLE","ownPlayers":["%s","%s"],"opponentPlayers":["A","B"],"setScores":[%s]},
                   {"slot":4,"type":"SINGLE","ownPlayers":["%s"],"opponentPlayers":["C"],"setScores":[%s]}]}
                """.formatted(matchId, team, season, p1, p2, doublesSets, p2, singleSets);
    }

    @Test
    void recordedResultUpdatesThePlayerRankingAndTheStandings() throws Exception {
        String matchId = UUID.randomUUID().toString();
        String season = "2026/27-" + team;
        String url = "/rankings/teams/" + team + "/results/" + matchId;
        String body = matchResult(matchId, season, "\"11:8\",\"9:11\",\"11:7\",\"11:5\"", "\"11:3\",\"11:4\",\"11:9\"");

        put(url, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamId").value(team))
                .andExpect(jsonPath("$.matchesCounted").value(1))
                .andExpect(jsonPath("$.ranking", hasSize(2)))
                .andExpect(jsonPath("$.ranking[0].rank").value(1))
                .andExpect(jsonPath("$.ranking[0].previousRank").value(nullValue()))
                .andExpect(jsonPath("$.ranking[0].playerId").value(p2))
                .andExpect(jsonPath("$.ranking[0].singlesWins").value(1))
                .andExpect(jsonPath("$.ranking[0].singlesLosses").value(0))
                .andExpect(jsonPath("$.ranking[0].doublesWins").value(1))
                .andExpect(jsonPath("$.ranking[0].doublesLosses").value(0))
                .andExpect(jsonPath("$.ranking[1].playerId").value(p1));
        // idempotent
        put(url, body).andExpect(status().isOk()).andExpect(jsonPath("$.matchesCounted").value(1));

        mvc.perform(get("/rankings/teams/" + team + "/players"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchesCounted").value(1))
                .andExpect(jsonPath("$.ranking[0].playerId").value(p2))
                .andExpect(jsonPath("$.ranking[0].singlesWins").value(1));

        mvc.perform(get("/rankings").param("season", season))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.standings", hasSize(1)))
                .andExpect(jsonPath("$.standings[0].teamId").value(team))
                .andExpect(jsonPath("$.standings[0].points").value(2));
    }

    @Test
    void invalidResultIsRejectedWith400() throws Exception {
        String matchId = UUID.randomUUID().toString();
        String url = "/rankings/teams/" + team + "/results/" + matchId;

        put(url, matchResult(matchId, "2026/27", "\"11:8\",\"11:11\",\"11:7\"", "\"11:3\",\"11:4\",\"11:9\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SET_SCORE_EXCEPTION"));
        put(url, matchResult(matchId, "2026/27", "\"11:8\",\"8:11\"", "\"11:3\",\"11:4\",\"11:9\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNDECIDED_GAME_EXCEPTION"));
        put("/rankings/teams/" + team + "/results/" + UUID.randomUUID(), matchResult(matchId, "2026/27", "\"11:8\",\"11:6\",\"11:7\"", "\"11:3\",\"11:4\",\"11:9\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ID_MISMATCH_EXCEPTION"));
        put(url, "{\"season\":\"2026/27\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_EXCEPTION"));

        // nothing was counted - an unknown team has an empty ranking, not an error
        mvc.perform(get("/rankings/teams/" + team + "/players"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchesCounted").value(0))
                .andExpect(jsonPath("$.ranking", hasSize(0)));
    }

    // --- club-team standings (draft endpoints) ---

    @Test
    void confirmedResultUpdatesStandingsAndCanBeCorrected() throws Exception {
        String matchId = UUID.randomUUID().toString();
        String season = "2026-27-" + team;
        String url = "/rankings/results/" + matchId;

        put(url, standingPayload(season, team, "OWN_WIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchId").value(matchId))
                .andExpect(jsonPath("$.result").value("OWN_WIN"));

        mvc.perform(get("/rankings").param("season", season))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scoringRule").value("DEMO_WIN_2_DRAW_1_LOSS_0"))
                .andExpect(jsonPath("$.standings[0].teamId").value(team))
                .andExpect(jsonPath("$.standings[0].played").value(1))
                .andExpect(jsonPath("$.standings[0].points").value(2));

        put(url, standingPayload(season, team, "OPPONENT_WIN")).andExpect(status().isOk());
        mvc.perform(get("/rankings").param("season", season))
                .andExpect(jsonPath("$.standings[0].played").value(1))
                .andExpect(jsonPath("$.standings[0].losses").value(1))
                .andExpect(jsonPath("$.standings[0].points").value(0));
    }

    @Test
    void rejectsPendingResultAndBadPayload() throws Exception {
        String url = "/rankings/results/" + UUID.randomUUID();
        put(url, standingPayload("2026-27", team, "PENDING"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESULT_EXCEPTION"));
        put(url, standingPayload("2026-27", team, "INVALID"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/rankings").param("season", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SEASON_EXCEPTION"));
    }

    private static String standingPayload(String season, String teamId, String result) {
        return """
                {"season":"%s","teamId":"%s","result":"%s"}
                """.formatted(season, teamId, result);
    }
}
