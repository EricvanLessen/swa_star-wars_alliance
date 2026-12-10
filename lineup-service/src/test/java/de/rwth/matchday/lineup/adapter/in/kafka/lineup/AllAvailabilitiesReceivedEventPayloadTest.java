package de.rwth.matchday.lineup.adapter.in.kafka.lineup;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.common.messages.kafka.Message;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AllAvailabilitiesReceivedEventPayloadTest {
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    @Test
    void readsAllAvailabilitiesSubmittedOfAvailabilityService() throws Exception {
        UUID matchId = UUID.randomUUID(), teamId = UUID.randomUUID(), available = UUID.randomUUID(), maybe = UUID.randomUUID();
        // field names as in availability-service AllAvailabilitiesSubmittedPayload / AvailabilitySubmittedPayload
        String json = objectMapper.writeValueAsString(Map.of(
                "type", "All_Availabilities_Submitted", "id", UUID.randomUUID(), "source", "availability",
                "specversion", "1.0", "correlationid", matchId,
                "data", Map.of("id", UUID.randomUUID(), "availabilitySubmitted", List.of(Map.of(
                        "id", matchId, "teamId", teamId,
                        "availablePlayers", List.of(available), "notSurePlayers", List.of(maybe))))));

        Message<AllAvailabilitiesReceivedEventPayload> message = objectMapper.readValue(json, new TypeReference<>() {});

        assertThat(message.getData().availablePlayers()).singleElement().satisfies(team -> {
            assertThat(team.id()).isEqualTo(matchId);
            assertThat(team.teamId()).isEqualTo(teamId);
            assertThat(team.availablePlayers()).containsExactly(available);
            assertThat(team.notSurePlayers()).containsExactly(maybe);
        });
    }
}
