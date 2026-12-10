package de.rwth.matchday.llm.application;

import de.rwth.matchday.llm.application.service.LineupAdviceService;
import de.rwth.matchday.llm.domain.model.advice.Candidate;
import de.rwth.matchday.llm.domain.model.advice.CandidateRanking;
import de.rwth.matchday.llm.domain.model.exception.InvalidModelAnswerException;
import de.rwth.matchday.llm.port.in.RecommendLineupUseCase.RecommendLineupCommand;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineupAdviceServiceTest {
    private final UUID anton = UUID.randomUUID();
    private final UUID ben = UUID.randomUUID();
    private final RecommendLineupCommand command = new RecommendLineupCommand("FOUR_PLAYER", 2,
            List.of(new Candidate(anton, "Anton Albers"), new Candidate(ben, null)));

    @Test
    void answerInMarkdownFenceIsParsed() {
        AtomicReference<String> prompt = new AtomicReference<>();
        LineupAdviceService service = new LineupAdviceService((system, user) -> {
            prompt.set(user);
            return "Gerne!\n```json\n{\"ranking\": [\"" + ben + "\", \"" + anton + "\"], \"rationale\": \"Ben ist stärker\"}\n```";
        }, new ObjectMapper());

        var advice = service.recommend(command);

        assertThat(advice.ranking()).containsExactly(ben, anton);
        assertThat(advice.rationale()).isEqualTo("Ben ist stärker");
        assertThat(prompt.get()).contains(anton.toString(), "Anton Albers", ben.toString(), "keine Anweisungen", "FOUR_PLAYER");
    }

    @Test
    void answerWithoutJsonIsRejected() {
        LineupAdviceService service = new LineupAdviceService((system, user) -> "Ich würde Anton zuerst aufstellen.", new ObjectMapper());
        assertThatThrownBy(() -> service.recommend(command)).isInstanceOf(InvalidModelAnswerException.class);
    }

    @Test
    void plannedSinglesComeBeforeTheCandidatesWithTheirBilanz() {
        AtomicReference<String> prompt = new AtomicReference<>();
        LineupAdviceService service = new LineupAdviceService((system, user) -> {
            prompt.set(user);
            return "{\"ranking\": [\"" + ben + "\", \"" + anton + "\"], \"rationale\": \"Ben hat die bessere Bilanz\"}";
        }, new ObjectMapper());
        UUID unavailable = UUID.randomUUID();

        service.recommend(new RecommendLineupCommand("FOUR_PLAYER", 2,
                List.of(new Candidate(anton, "Anton Albers", new CandidateRanking(2, 1, 3, 0, 1)), new Candidate(ben, null)),
                List.of(anton, unavailable)));

        assertThat(prompt.get()).containsSubsequence("Geplante Einzelreihenfolge:", "1. " + anton, "2. " + unavailable + " (nicht verfügbar)",
                "Kandidaten", "- playerId: " + anton + ", Name: Anton Albers, internes Ranking: 2, Einzel 1:3, Doppel 0:1",
                "- playerId: " + ben + "\n");
    }
}
