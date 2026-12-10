package de.rwth.matchday.lineup.adapter.in.kafka.ranking;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.rwth.matchday.common.messages.kafka.Message;
import de.rwth.matchday.lineup.adapter.in.flow.FlowVariables;
import de.rwth.matchday.lineup.adapter.out.ranking.RankingMessages;
import de.rwth.matchday.lineup.domain.model.match.MatchId;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupRecommendation;
import de.rwth.matchday.lineup.domain.model.team.TeamId;
import de.rwth.matchday.lineup.port.in.CheckLineupsAfterRankingUpdateUseCase;
import de.rwth.matchday.lineup.port.in.CheckLineupsAfterRankingUpdateUseCase.RankingUpdatedCommand;
import lombok.extern.slf4j.Slf4j;
import org.operaton.bpm.engine.RuntimeService;
import org.operaton.spin.plugin.variable.SpinValues;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * (incoming) Kafka adapter - use case 1: reacts to PlayerRankingUpdatedEvent of the ranking context (choreography,
 * nobody tells lineup-service what to do). The event carries the new ranking, so no call back to ranking-service.
 * With the workflow engine enabled the event starts LineupCheckAfterRankingProcess (message start event), which adds
 * the captain's decision on suggested changes; without it the use case is called directly.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "messaging.ranking-updates.enabled", havingValue = "true")
public class RankingUpdatedKafkaListener {
    static final String EVENT_TYPE = "PlayerRankingUpdatedEvent";
    private static final int REMEMBERED_MESSAGES = 1000;
    private final CheckLineupsAfterRankingUpdateUseCase checkLineupsAfterRankingUpdateUseCase;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<RuntimeService> runtimeServiceProvider;
    // idempotent receiver: Kafka delivers at least once, a redelivered event must not start the checks again
    private final Map<UUID, Boolean> processedMessageIds = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Boolean> eldest) {
            return size() > REMEMBERED_MESSAGES;
        }
    };

    public RankingUpdatedKafkaListener(CheckLineupsAfterRankingUpdateUseCase checkLineupsAfterRankingUpdateUseCase,
                                       ObjectMapper objectMapper, ObjectProvider<RuntimeService> runtimeServiceProvider) {
        this.checkLineupsAfterRankingUpdateUseCase = checkLineupsAfterRankingUpdateUseCase;
        this.objectMapper = objectMapper;
        this.runtimeServiceProvider = runtimeServiceProvider;
    }

    @KafkaListener(id = "lineup-ranking-updates", topics = "${messaging.topic.ranking-events}")
    public synchronized void messageReceived(String messageJson, @Header(name = "type", required = false) String messageType) {
        if (!EVENT_TYPE.equals(messageType)) {
            return;
        }
        try {
            Message<RankingMessages.PlayerRankingBody> message = objectMapper.readValue(messageJson, new TypeReference<>() {
            });
            if (processedMessageIds.containsKey(message.getId())) {
                log.info("Ignoring redelivered {} {}", EVENT_TYPE, message.getId());
                return;
            }
            RankingMessages.PlayerRankingBody data = message.getData();
            TeamId teamId = new TeamId(data.teamId());
            RuntimeService runtimeService = runtimeServiceProvider.getIfAvailable();
            if (runtimeService != null) {
                startWorkflow(runtimeService, message.getId(), teamId, data);
                processedMessageIds.put(message.getId(), Boolean.TRUE);
                return;
            }
            List<LineupRecommendation> checks = checkLineupsAfterRankingUpdateUseCase.checkOpenLineups(
                    new RankingUpdatedCommand(teamId, new MatchId(data.matchId()), data.toRanking(teamId)));
            processedMessageIds.put(message.getId(), Boolean.TRUE);
            log.info("Ranking of team {} updated by match {}: {} planned lineup(s) checked", teamId, data.matchId(), checks.size());
        } catch (Exception e) {
            // a broken message must not block the partition - log and skip
            log.error("Could not process {} message: {}", messageType, e.getMessage());
        }
    }

    private void startWorkflow(RuntimeService runtimeService, UUID messageId, TeamId teamId,
                               RankingMessages.PlayerRankingBody data) throws Exception {
        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put(FlowVariables.TEAM_ID, teamId.teamId().toString());
        variables.put(FlowVariables.PLAYED_MATCH_ID, data.matchId().toString());
        variables.put(FlowVariables.RANKING, SpinValues.jsonValue(objectMapper.writeValueAsString(data.toRanking(teamId))).create());
        String processInstanceId = runtimeService
                .startProcessInstanceByMessage(EVENT_TYPE, messageId.toString(), variables)
                .getId();
        log.info("Ranking of team {} updated by match {}: started lineup check workflow {}", teamId, data.matchId(), processInstanceId);
    }
}
