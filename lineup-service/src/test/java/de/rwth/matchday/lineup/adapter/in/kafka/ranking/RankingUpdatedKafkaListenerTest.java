package de.rwth.matchday.lineup.adapter.in.kafka.ranking;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.ranking.PlayerRankingEntry;
import de.rwth.matchday.lineup.port.in.CheckLineupsAfterRankingUpdateUseCase;
import de.rwth.matchday.lineup.port.in.CheckLineupsAfterRankingUpdateUseCase.RankingUpdatedCommand;
import org.junit.jupiter.api.Test;
import org.operaton.bpm.engine.RuntimeService;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static de.rwth.matchday.lineup.TestData.P;
import static de.rwth.matchday.lineup.TestData.TEAM;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RankingUpdatedKafkaListenerTest {
    // like the Spring Boot ObjectMapper: unknown fields of other services are ignored
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    private final CheckLineupsAfterRankingUpdateUseCase useCase = mock(CheckLineupsAfterRankingUpdateUseCase.class);
    private final RankingUpdatedKafkaListener listener = new RankingUpdatedKafkaListener(useCase, objectMapper,
            new StaticListableBeanFactory().getBeanProvider(RuntimeService.class)); // workflow engine disabled

    // message as published by ranking-service (envelope with source "ranking", fields lineup-service does not need)
    private String rankingUpdated(UUID messageId, MatchId playedMatch) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "type", "PlayerRankingUpdatedEvent", "id", messageId, "source", "ranking", "time", "2026-05-01T18:00:00Z",
                "specversion", "1.0", "correlationid", playedMatch.toString(),
                "data", Map.of("teamId", TEAM.toString(), "matchId", playedMatch.toString(), "updatedAt", "2026-05-01T18:00:00Z",
                        "ranking", List.of(Map.of("rank", 1, "previousRank", 2, "playerId", P.get(1).toString(),
                                "singlesWins", 2, "singlesLosses", 0, "doublesWins", 1, "doublesLosses", 0)))));
    }

    @Test
    void rankingUpdateStartsTheChecksOnce() throws Exception {
        MatchId playedMatch = new MatchId();
        String message = rankingUpdated(UUID.randomUUID(), playedMatch);
        when(useCase.checkOpenLineups(any())).thenReturn(List.of());

        listener.messageReceived(message, "PlayerRankingUpdatedEvent");
        listener.messageReceived(message, "PlayerRankingUpdatedEvent"); // redelivery

        ArgumentCaptor<RankingUpdatedCommand> command = ArgumentCaptor.forClass(RankingUpdatedCommand.class);
        verify(useCase, times(1)).checkOpenLineups(command.capture());
        assertThat(command.getValue().teamId()).isEqualTo(TEAM);
        assertThat(command.getValue().playedMatchId()).isEqualTo(playedMatch);
        assertThat(command.getValue().ranking().entries()).containsExactly(new PlayerRankingEntry(1, P.get(1), 2, 0, 1, 0));
    }

    @Test
    void otherTypesAndBrokenMessagesAreSkipped() throws Exception {
        listener.messageReceived(rankingUpdated(UUID.randomUUID(), new MatchId()), "TeamStandingsUpdatedEvent");
        listener.messageReceived("{\"data\": ", "PlayerRankingUpdatedEvent");
        verifyNoInteractions(useCase);

        // a failed check is not remembered, the redelivered message is processed again
        String message = rankingUpdated(UUID.randomUUID(), new MatchId());
        when(useCase.checkOpenLineups(any())).thenThrow(new IllegalStateException("kaputt")).thenReturn(List.of());
        listener.messageReceived(message, "PlayerRankingUpdatedEvent");
        listener.messageReceived(message, "PlayerRankingUpdatedEvent");
        verify(useCase, times(2)).checkOpenLineups(any());
    }
}
