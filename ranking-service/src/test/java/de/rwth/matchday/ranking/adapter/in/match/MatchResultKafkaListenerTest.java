package de.rwth.matchday.ranking.adapter.in.match;

import de.rwth.matchday.ranking.domain.model.exception.InvalidSetScoreException;
import de.rwth.matchday.ranking.domain.model.match.MatchId;
import de.rwth.matchday.ranking.domain.model.ranking.GameType;
import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import de.rwth.matchday.ranking.domain.model.standing.MatchOutcome;
import de.rwth.matchday.ranking.domain.model.team.PlayerId;
import de.rwth.matchday.ranking.domain.model.team.TeamId;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase;
import de.rwth.matchday.ranking.port.in.RecordMatchResultUseCase.RecordMatchResultCommand;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MatchResultKafkaListenerTest {
    private static final String MATCH = "33333333-3333-3333-3333-000000000001";
    private static final String TEAM = "11111111-1111-1111-1111-000000000001";
    private static final String P1 = "22222222-2222-2222-0001-000000000001";
    private static final String P2 = "22222222-2222-2222-0001-000000000002";
    private static final String MESSAGE = """
            {"type":"MatchResultConfirmedEvent","id":"9b2f0f5e-3c1a-4a52-9a8e-2f1d7f5c0a11","source":"match-service",
             "time":"2026-11-28T18:30:00Z","datacontenttype":"application/json","specversion":"1.0","correlationid":"%s",
             "data":{"matchId":"%s","teamId":"%s","season":"2026/27","opponent":"TTC Würselen","date":"2026-11-28","format":"SIX_PLAYER","result":"OWN_WIN",
               "individualMatches":[{"slot":1,"type":"DOUBLE","ownPlayers":["%s","%s"],"opponentPlayers":["A","B"],"setScores":["11:8","9:11","11:7","11:5"]},
                                    {"slot":4,"type":"SINGLE","ownPlayers":["%s"],"opponentPlayers":["C"],"setScores":["11:3","11:4","11:9"]}]}}
            """.formatted(MATCH, MATCH, TEAM, P1, P2, P2);

    // same defaults as the ObjectMapper of Spring Boot (unknown fields ignored, java.time)
    private final ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json().build();
    private final RecordMatchResultUseCase useCase = mock(RecordMatchResultUseCase.class);
    private final MatchResultKafkaListener listener = new MatchResultKafkaListener(useCase, objectMapper);

    @Test
    void confirmedResultIsRecorded() {
        when(useCase.recordMatchResult(any())).thenReturn(TeamPlayerRanking.empty(new TeamId(TEAM)));

        listener.messageReceived(MESSAGE, "MatchResultConfirmedEvent");

        ArgumentCaptor<RecordMatchResultCommand> command = ArgumentCaptor.forClass(RecordMatchResultCommand.class);
        verify(useCase).recordMatchResult(command.capture());
        assertThat(command.getValue().matchId()).isEqualTo(new MatchId(MATCH));
        assertThat(command.getValue().teamId()).isEqualTo(new TeamId(TEAM));
        assertThat(command.getValue().season()).isEqualTo("2026/27");
        assertThat(command.getValue().result()).isEqualTo(MatchOutcome.OWN_WIN);
        assertThat(command.getValue().games()).hasSize(2);
        var doubles = command.getValue().games().get(0);
        assertThat(doubles.slot()).isEqualTo(1);
        assertThat(doubles.type()).isEqualTo(GameType.DOUBLE);
        assertThat(doubles.ownPlayers()).containsExactly(new PlayerId(P1), new PlayerId(P2));
        assertThat(doubles.setScores()).containsExactly("11:8", "9:11", "11:7", "11:5");
    }

    @Test
    void brokenOrInvalidMessageIsSkipped() {
        assertThatCode(() -> listener.messageReceived("{not json", "MatchResultConfirmedEvent")).doesNotThrowAnyException();
        assertThatCode(() -> listener.messageReceived("{\"type\":\"MatchResultConfirmedEvent\"}", "MatchResultConfirmedEvent"))
                .doesNotThrowAnyException();
        verifyNoInteractions(useCase);

        when(useCase.recordMatchResult(any())).thenThrow(new InvalidSetScoreException("11:11"));
        assertThatCode(() -> listener.messageReceived(MESSAGE, "MatchResultConfirmedEvent")).doesNotThrowAnyException();
    }

    @Test
    void otherMessageTypesAreIgnored() {
        listener.messageReceived(MESSAGE, "MatchCreatedEvent");
        listener.messageReceived(MESSAGE, null);

        verifyNoInteractions(useCase);
    }
}
