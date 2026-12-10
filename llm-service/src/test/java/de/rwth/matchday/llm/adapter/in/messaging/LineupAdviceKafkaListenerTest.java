package de.rwth.matchday.llm.adapter.in.messaging;

import de.rwth.matchday.llm.adapter.out.llm.MockLanguageModelAdapter;
import de.rwth.matchday.llm.application.service.LineupAdviceService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LineupAdviceKafkaListenerTest {
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<UUID, String> kafkaTemplate = mock(KafkaTemplate.class);
    private final LineupAdviceKafkaListener listener = new LineupAdviceKafkaListener(
            new LineupAdviceService(new MockLanguageModelAdapter(0), objectMapper), kafkaTemplate, objectMapper, "lineup-advice-replies");
    private final UUID recommendationId = UUID.randomUUID();

    private String command(int candidates) {
        StringBuilder list = new StringBuilder();
        for (int i = 0; i < candidates; i++) {
            list.append(i == 0 ? "" : ",").append("{\"playerId\":\"").append(UUID.randomUUID()).append("\",\"name\":null}");
        }
        return """
                {"type":"RecommendLineupCommand","id":"%s","source":"lineup","specversion":"1.0","correlationid":"%s",
                 "traceid":"trace-1","data":{"matchFormat":"FOUR_PLAYER","playersNeeded":4,"candidates":[%s]}}
                """.formatted(UUID.randomUUID(), recommendationId, list);
    }

    @SuppressWarnings("unchecked")
    private ProducerRecord<UUID, String> sentReply() {
        ArgumentCaptor<ProducerRecord<UUID, String>> record = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(record.capture());
        return record.getValue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void answerIsCorrelatedWithTheCommand() throws Exception {
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(new CompletableFuture<>());

        listener.messageReceived(command(5), "RecommendLineupCommand");

        ProducerRecord<UUID, String> reply = sentReply();
        assertThat(reply.topic()).isEqualTo("lineup-advice-replies");
        assertThat(reply.key()).isEqualTo(recommendationId);
        assertThat(new String(reply.headers().lastHeader("type").value(), StandardCharsets.UTF_8)).isEqualTo("LineupRecommendedEvent");
        JsonNode message = objectMapper.readTree(reply.value());
        assertThat(message.get("correlationid").asText()).isEqualTo(recommendationId.toString());
        assertThat(message.get("traceid").asText()).isEqualTo("trace-1");
        assertThat(message.get("source").asText()).isEqualTo("llm");
        assertThat(message.get("data").get("ranking")).hasSize(5);
    }

    @Test
    @SuppressWarnings("unchecked")
    void failureIsAnsweredToo() throws Exception {
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(new CompletableFuture<>());

        listener.messageReceived(command(3), "RecommendLineupCommand");

        ProducerRecord<UUID, String> reply = sentReply();
        assertThat(new String(reply.headers().lastHeader("type").value(), StandardCharsets.UTF_8)).isEqualTo("LineupRecommendationFailedEvent");
        assertThat(objectMapper.readTree(reply.value()).get("data").get("error").asText()).contains("Benötigt werden 4");
    }

    @Test
    void brokenAndForeignMessagesAreSkipped() {
        listener.messageReceived("{kaputt", "RecommendLineupCommand");
        listener.messageReceived(command(5), "SomethingElse");
        verifyNoInteractions(kafkaTemplate);
    }
}
