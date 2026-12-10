package de.rwth.matchday.llm.domain;

import de.rwth.matchday.llm.domain.model.advice.Candidate;
import de.rwth.matchday.llm.domain.model.advice.LineupAdviceRequest;
import de.rwth.matchday.llm.domain.model.exception.DuplicateCandidateException;
import de.rwth.matchday.llm.domain.model.exception.InvalidCandidateException;
import de.rwth.matchday.llm.domain.model.exception.InvalidModelAnswerException;
import de.rwth.matchday.llm.domain.model.exception.NotEnoughCandidatesException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineupAdviceRequestTest {
    private final List<UUID> ids = IntStream.range(0, 5).mapToObj(i -> UUID.randomUUID()).toList();
    private final List<Candidate> candidates = ids.stream().map(id -> new Candidate(id, null)).toList();

    @Test
    void invalidRequests() {
        assertThatThrownBy(() -> new LineupAdviceRequest("FOUR_PLAYER", 4, List.of(candidates.get(0), candidates.get(0), candidates.get(1), candidates.get(2))))
                .isInstanceOf(DuplicateCandidateException.class);
        assertThatThrownBy(() -> new LineupAdviceRequest("FOUR_PLAYER", 4, candidates.subList(0, 3)))
                .isInstanceOf(NotEnoughCandidatesException.class);
        assertThatThrownBy(() -> new LineupAdviceRequest("FOUR_PLAYER", 1, List.of(new Candidate(null, "Anton"))))
                .isInstanceOf(InvalidCandidateException.class);
    }

    @Test
    void answerOfTheModelIsCheckedAgainstTheCandidates() {
        LineupAdviceRequest request = new LineupAdviceRequest("FOUR_PLAYER", 4, candidates);
        List<String> answer = List.of(ids.get(4).toString(), "Spieler 1", UUID.randomUUID().toString(), ids.get(4).toString(),
                " " + ids.get(2) + " ", ids.get(1).toString(), ids.get(0).toString());

        // invented ids, names and repetitions are dropped, the model's order is kept
        assertThat(request.adviceFrom(answer, "weil").ranking()).containsExactly(ids.get(4), ids.get(2), ids.get(1), ids.get(0));
        assertThatThrownBy(() -> request.adviceFrom(answer.subList(0, 5), "zu wenige"))
                .isInstanceOf(InvalidModelAnswerException.class);
    }
}
