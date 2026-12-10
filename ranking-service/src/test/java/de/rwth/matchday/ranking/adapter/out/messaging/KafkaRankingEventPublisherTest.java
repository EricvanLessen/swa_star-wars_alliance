package de.rwth.matchday.ranking.adapter.out.messaging;

import de.rwth.matchday.ranking.adapter.out.messaging.kafka.KafkaRankingEventPublisher;
import de.rwth.matchday.ranking.domain.model.ranking.PlayerRankingUpdated;
import de.rwth.matchday.ranking.domain.model.ranking.TeamPlayerRanking;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.KafkaException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static de.rwth.matchday.ranking.TestData.*;
import static de.rwth.matchday.ranking.domain.model.ranking.GameOutcome.LOST;
import static de.rwth.matchday.ranking.domain.model.ranking.GameOutcome.WON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class KafkaRankingEventPublisherTest {
    // like the ObjectMapper of Spring Boot: java.time as ISO-8601 strings
    private final ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json()
            .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();

    private PlayerRankingUpdated rankingUpdated() {
        TeamPlayerRanking ranking = TeamPlayerRanking.empty(TEAM);
        ranking.recordMatch(match(1), List.of(single(1, WON), doubles(1, 2, LOST)));
        return new PlayerRankingUpdated(TEAM, match(1), ranking.getRanking(), ranking.getUpdatedAt());
    }

    @Test
    @SuppressWarnings("unchecked")
    void keyIsTeamIdAndTypeHeaderIsSet() throws Exception {
        KafkaTemplate<UUID, String> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(new CompletableFuture<>());
        PlayerRankingUpdated event = rankingUpdated();

        new KafkaRankingEventPublisher(kafkaTemplate, objectMapper, "ranking").publishPlayerRankingUpdated(event);

        ArgumentCaptor<ProducerRecord<UUID, String>> record = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(record.capture());
        assertThat(record.getValue().topic()).isEqualTo("ranking");
        assertThat(record.getValue().key()).isEqualTo(TEAM.teamId());
        assertThat(new String(record.getValue().headers().lastHeader("type").value(), StandardCharsets.UTF_8))
                .isEqualTo("PlayerRankingUpdatedEvent");

        JsonNode message = objectMapper.readTree(record.getValue().value());
        assertThat(message.get("type").asText()).isEqualTo("PlayerRankingUpdatedEvent");
        assertThat(message.get("source").asText()).isEqualTo("ranking");
        assertThat(message.get("correlationid").asText()).isEqualTo(match(1).toString());
        JsonNode data = message.get("data");
        assertThat(data.get("teamId").asText()).isEqualTo(TEAM.toString());
        assertThat(data.get("matchId").asText()).isEqualTo(match(1).toString());
        assertThat(data.get("updatedAt").asText()).isEqualTo(event.updatedAt().toString());
        JsonNode first = data.get("ranking").get(0);
        assertThat(first.get("rank").asInt()).isEqualTo(1);
        assertThat(first.get("previousRank").isNull()).isTrue();
        assertThat(first.get("playerId").asText()).isEqualTo(player(1).toString());
        assertThat(first.get("singlesWins").asInt()).isEqualTo(1);
        assertThat(first.get("singlesLosses").asInt()).isZero();
        assertThat(first.get("doublesWins").asInt()).isZero();
        assertThat(first.get("doublesLosses").asInt()).isEqualTo(1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void failureDuringSendDoesNotFailTheRankingUpdate() {
        KafkaTemplate<UUID, String> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenThrow(new KafkaException("Failed to construct kafka producer"));

        assertThatCode(() -> new KafkaRankingEventPublisher(kafkaTemplate, objectMapper, "ranking").publishPlayerRankingUpdated(rankingUpdated()))
                .doesNotThrowAnyException();
    }
}
