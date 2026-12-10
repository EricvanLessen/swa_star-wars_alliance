package de.rwth.matchday.lineup.adapter.out.messaging;

import de.rwth.matchday.lineup.adapter.out.messaging.kafka.KafkaLineupEventPublisher;
import de.rwth.matchday.lineup.adapter.out.messaging.mqtt.MqttLineupEventPublisher;
import de.rwth.matchday.lineup.domain.model.availability.Availability;
import de.rwth.matchday.lineup.domain.model.lineup.Lineup;
import de.rwth.matchday.lineup.domain.model.lineup.LineupConfirmed;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupAdvice;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupChangeSuggested;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.KafkaException;
import org.eclipse.paho.client.mqttv3.IMqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static de.rwth.matchday.lineup.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class LineupEventPublisherTest {
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private LineupConfirmed confirmedLineup() {
        Lineup lineup = Lineup.propose(new MatchId(), UUID.randomUUID(), SIX_PLAYER_SQUAD, Availability.unknown(),
                validSixPlayerComposition(), P.get(0));
        lineup.review(P.get(1));
        return lineup.confirm(P.get(0));
    }

    private void assertEnvelope(JsonNode message, LineupConfirmed event) {
        assertThat(message.get("type").asText()).isEqualTo("LineupConfirmedEvent");
        assertThat(message.get("source").asText()).isEqualTo("lineup");
        assertThat(message.get("specversion").asText()).isEqualTo("1.0");
        assertThat(message.get("correlationid").asText()).isEqualTo(event.lineupId().toString());
        JsonNode data = message.get("data");
        assertThat(data.get("matchId").asText()).isEqualTo(event.matchId().toString());
        assertThat(data.get("scheduleId").asText()).isEqualTo(event.scheduleId().toString());
        assertThat(data.get("format").asText()).isEqualTo("SIX_PLAYER");
        assertThat(data.get("singles")).hasSize(6);
        assertThat(data.get("singles").get(0).get("position").asInt()).isEqualTo(1);
        assertThat(data.get("singles").get(0).get("playerId").asText()).isEqualTo(P.get(0).toString());
        assertThat(data.get("doubles").get(2).get("playerIds").get(1).asText()).isEqualTo(P.get(5).toString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void kafkaKeyIsMatchIdAndTypeHeaderIsSet() throws Exception {
        KafkaTemplate<UUID, String> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(new CompletableFuture<>());
        LineupConfirmed event = confirmedLineup();

        new KafkaLineupEventPublisher(kafkaTemplate, objectMapper, "lineup").publishLineupConfirmed(event);

        ArgumentCaptor<ProducerRecord<UUID, String>> record = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(record.capture());
        assertThat(record.getValue().topic()).isEqualTo("lineup");
        assertThat(record.getValue().key()).isEqualTo(event.matchId().matchId());
        assertThat(new String(record.getValue().headers().lastHeader("type").value(), StandardCharsets.UTF_8)).isEqualTo("LineupConfirmedEvent");
        assertEnvelope(objectMapper.readTree(record.getValue().value()), event);
    }

    @Test
    @SuppressWarnings("unchecked")
    void kafkaFailureDuringSendDoesNotFailTheConfirmation() {
        KafkaTemplate<UUID, String> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenThrow(new KafkaException("Failed to construct kafka producer"));

        assertThatCode(() -> new KafkaLineupEventPublisher(kafkaTemplate, objectMapper, "lineup").publishLineupConfirmed(confirmedLineup()))
                .doesNotThrowAnyException();
    }

    @Test
    void mqttTopicContainsMatchId() throws Exception {
        IMqttClient mqttClient = mock(IMqttClient.class);
        when(mqttClient.isConnected()).thenReturn(false);
        LineupConfirmed event = confirmedLineup();

        new MqttLineupEventPublisher(mqttClient, new MqttConnectOptions(), objectMapper, "matchday/lineup", 1).publishLineupConfirmed(event);

        verify(mqttClient).connect(any(MqttConnectOptions.class));
        ArgumentCaptor<MqttMessage> message = ArgumentCaptor.forClass(MqttMessage.class);
        verify(mqttClient).publish(eq("matchday/lineup/" + event.matchId() + "/events/lineup-confirmed"), message.capture());
        assertThat(message.getValue().getQos()).isEqualTo(1);
        assertThat(message.getValue().isRetained()).isFalse();
        assertEnvelope(objectMapper.readTree(message.getValue().getPayload()), event);
    }

    private LineupChangeSuggested changeSuggested() {
        Lineup lineup = Lineup.propose(new MatchId(), SIX_PLAYER_SQUAD, Availability.unknown(), validSixPlayerComposition(), P.get(0));
        LineupRecommendation check = LineupRecommendation.checkAfterRankingUpdate(lineup, SIX_PLAYER_SQUAD, Availability.unknown(), new MatchId());
        return check.completeWithAdvice(new LineupAdvice(List.of(P.get(1), P.get(0), P.get(2), P.get(3), P.get(4), P.get(5)), "Bilanz"))
                .orElseThrow();
    }

    @Test
    @SuppressWarnings("unchecked")
    void kafkaChangeSuggestedCarriesTheChangedPositions() throws Exception {
        KafkaTemplate<UUID, String> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(new CompletableFuture<>());
        LineupChangeSuggested event = changeSuggested();

        new KafkaLineupEventPublisher(kafkaTemplate, objectMapper, "lineup").publishLineupChangeSuggested(event);

        ArgumentCaptor<ProducerRecord<UUID, String>> record = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(record.capture());
        assertThat(record.getValue().key()).isEqualTo(event.matchId().matchId());
        assertThat(new String(record.getValue().headers().lastHeader("type").value(), StandardCharsets.UTF_8))
                .isEqualTo("LineupChangeSuggestedEvent");
        JsonNode message = objectMapper.readTree(record.getValue().value());
        assertThat(message.get("correlationid").asText()).isEqualTo(event.recommendationId().toString());
        JsonNode data = message.get("data");
        assertThat(data.get("lineupId").asText()).isEqualTo(event.lineupId().toString());
        assertThat(data.get("trigger").asText()).isEqualTo("RANKING_UPDATED");
        assertThat(data.get("triggeredByMatchId").asText()).isEqualTo(event.triggeringMatchId().toString());
        assertThat(data.get("changes")).hasSize(2);
        assertThat(data.get("changes").get(0).get("position").asInt()).isEqualTo(1);
        assertThat(data.get("changes").get(0).get("suggestedPlayerId").asText()).isEqualTo(P.get(1).toString());
        assertThat(data.get("suggestedSingles")).hasSize(6);
    }

    @Test
    void mqttChangeSuggestedTopic() throws Exception {
        IMqttClient mqttClient = mock(IMqttClient.class);
        when(mqttClient.isConnected()).thenReturn(true);
        LineupChangeSuggested event = changeSuggested();

        new MqttLineupEventPublisher(mqttClient, new MqttConnectOptions(), objectMapper, "matchday/lineup", 1).publishLineupChangeSuggested(event);

        verify(mqttClient).publish(eq("matchday/lineup/" + event.matchId() + "/events/lineup-change-suggested"), any(MqttMessage.class));
    }
}
