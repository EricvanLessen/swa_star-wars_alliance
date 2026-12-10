/**package de.rwth.matchday.match.adapter.out.kafka;

import de.rwth.matchday.match.domain.model.individualmatch.IndividualMatch;
import de.rwth.matchday.match.domain.model.individualmatch.MatchType;
import de.rwth.matchday.match.domain.model.individualmatch.OpponentPlayer;
import de.rwth.matchday.match.domain.model.individualmatch.Player;
import de.rwth.matchday.match.domain.model.individualmatch.SetScore;
import de.rwth.matchday.match.domain.model.match.Match;
import de.rwth.matchday.match.domain.model.match.MatchFormat;
import de.rwth.matchday.match.domain.model.match.MatchResult;
import de.rwth.matchday.match.domain.model.match.OpponentTeam;
import de.rwth.matchday.match.domain.model.match.Team;
import de.rwth.matchday.match.domain.model.match.Venue;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MessageSenderTest {
    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<UUID, String> kafkaTemplate = mock(KafkaTemplate.class);
    private MessageSender sender;

    @BeforeEach
    void setUp() {
        sender = new MessageSender(kafkaTemplate, objectMapper);
        sender.lineupTopicName = "lineup";
        sender.rankingTopicName = "match";
        sender.groupId = "match-service";
        sender.source = "match-prime";
    }

    @Test
    void confirmedResultIsPublishedOnTheMatchTopic() {
        Player player = new Player();
        Match match = newMatch(LocalDate.of(2026, 9, 12));
        match.addMatch(game(MatchType.DOUBLE));
        match.addMatch(game(MatchType.DOUBLE));
        match.addMatch(new IndividualMatch(MatchType.SINGLE, List.of(player), List.of(new OpponentPlayer("Gegner C")), sets("11:9", "5:11", "8:11", "11:6", "12:10")));
        for (int i = 0; i < 3; i++) {
            match.addMatch(game(MatchType.SINGLE));
        }
        match.confirmResult();

        sender.publishMatchResultConfirmed(match);

        ProducerRecord<UUID, String> record = sentRecord();
        assertEquals("match", record.topic());
        assertEquals(match.getId().matchId(), record.key());
        assertEquals("MatchResultConfirmedEvent", new String(record.headers().lastHeader("type").value()));
        JsonNode message = objectMapper.readTree(record.value());
        assertEquals("match-prime", message.get("source").asString());
        JsonNode data = message.get("data");
        assertEquals(match.getTeam().teamId().toString(), data.get("teamId").asString());
        assertEquals("2026/27", data.get("season").asString());
        assertEquals("2026-09-12", data.get("date").asString());
        assertEquals("OWN_WIN", data.get("result").asString());
        assertEquals(6, data.get("individualMatches").size());
        JsonNode single = data.get("individualMatches").get(2);
        assertEquals(3, single.get("slot").asInt());
        assertEquals("SINGLE", single.get("type").asString());
        assertEquals(player.playerId().toString(), single.get("ownPlayers").get(0).asString());
        assertEquals("Gegner C", single.get("opponentPlayers").get(0).asString());
        assertEquals(List.of("11:9", "5:11", "8:11", "11:6", "12:10"), single.get("setScores").valueStream().map(JsonNode::asString).toList());
    }

    @Test
    void walkoverIsPublishedWithoutIndividualMatches() {
        Match match = newMatch(LocalDate.of(2027, 3, 6));
        match.triggerWalkover(MatchResult.OWN_WIN);

        sender.publishMatchResultConfirmed(match);

        JsonNode data = objectMapper.readTree(sentRecord().value()).get("data");
        assertEquals("OWN_WIN", data.get("result").asString());
        assertEquals("2026/27", data.get("season").asString());
        assertTrue(data.get("individualMatches").isEmpty());
    }


    @SuppressWarnings("unchecked")
    private ProducerRecord<UUID, String> sentRecord() {
        ArgumentCaptor<ProducerRecord<UUID, String>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());
        return captor.getValue();
    }

    private static Match newMatch(LocalDate date) {
        return new Match(date, new OpponentTeam("TTC Gegner"), new Team(UUID.randomUUID()), MatchFormat.FOUR_PLAYER, Venue.AWAY);
    }

    private static IndividualMatch game(MatchType type) {
        List<Player> own = type == MatchType.DOUBLE ? List.of(new Player(), new Player()) : List.of(new Player());
        List<OpponentPlayer> opponents = type == MatchType.DOUBLE ? List.of(new OpponentPlayer("Gegner A"), new OpponentPlayer("Gegner B")) : List.of(new OpponentPlayer("Gegner A"));
        return new IndividualMatch(type, own, opponents, sets("11:5", "11:7", "11:9"));
    }

    private static List<SetScore> sets(String... scores) {
        return Arrays.stream(scores).map(SetScore::parse).toList();
    }
}
*/