package de.rwth.matchday.lineup.adapter.out.llm;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(name = "lineup.advisor.mode", havingValue = "kafka")
public class LlmKafkaTopicConfig {

    @Bean
    public NewTopic adviceRequestsTopic(@Value("${messaging.topic.advice-requests}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic adviceRepliesTopic(@Value("${messaging.topic.advice-replies}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}
