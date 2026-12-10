package de.rwth.matchday.lineup.adapter.out.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRankingEntry;
import de.rwth.matchday.lineup.domain.model.recommendation.RecommendationId;
import de.rwth.matchday.lineup.domain.model.team.MatchFormat;
import de.rwth.matchday.lineup.domain.model.team.PlayerId;
import de.rwth.matchday.lineup.port.out.LineupAdvisorPort;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LlmAdviceMessagesTest {

    @Test
    void idsThatAreNoUuidsAreDropped() {
        UUID id = UUID.randomUUID();
        var response = new LlmAdviceMessages.AdviceResponseBody(Arrays.asList("Spieler 1", id.toString(), null), "x");
        assertThat(response.toAdvice().ranking()).containsExactly(new PlayerId(id));
        assertThat(new LlmAdviceMessages.AdviceResponseBody(null, null).toAdvice().ranking()).isEmpty();
    }

    @Test
    void rankingAndPlannedSinglesAreOnlySentIfKnown() {
        ObjectMapper objectMapper = new ObjectMapper();
        PlayerId ranked = new PlayerId();
        PlayerId unranked = new PlayerId();
        var candidates = List.of(new LineupAdvisorPort.Candidate(ranked, "A", new PlayerRankingEntry(1, ranked, 3, 1, 0, 2)),
                new LineupAdvisorPort.Candidate(unranked, "B", null));

        JsonNode check = objectMapper.valueToTree(LlmAdviceMessages.AdviceRequestBody.from(
                new LineupAdvisorPort.AdviceRequest(new RecommendationId(), MatchFormat.SIX_PLAYER, candidates, List.of(unranked, ranked))));
        assertThat(check.get("plannedSingles").get(0).asText()).isEqualTo(unranked.toString());
        assertThat(check.get("candidates").get(0).get("singlesWins").asInt()).isEqualTo(3);
        assertThat(check.get("candidates").get(0).get("doublesLosses").asInt()).isEqualTo(2);
        assertThat(check.get("candidates").get(1).has("rank")).isFalse();

        JsonNode recommendation = objectMapper.valueToTree(LlmAdviceMessages.AdviceRequestBody.from(
                new LineupAdvisorPort.AdviceRequest(new RecommendationId(), MatchFormat.SIX_PLAYER, candidates, null)));
        assertThat(recommendation.has("plannedSingles")).isFalse();
    }
}
