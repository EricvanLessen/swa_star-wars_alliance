package de.rwth.matchday.lineup.adapter.in.kafka.lineup;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * Topic beans are already declared by KafkaTopicConfig (lineup) and RankingKafkaTopicConfig (ranking).
 */
@Configuration
@ConditionalOnProperty(name = "messaging.provider", havingValue = "kafka")
public class LineupKafkaTopicConfig {
}