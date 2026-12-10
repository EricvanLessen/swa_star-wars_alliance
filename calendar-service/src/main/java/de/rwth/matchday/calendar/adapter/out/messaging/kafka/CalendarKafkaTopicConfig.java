package de.rwth.matchday.calendar.adapter.out.messaging.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

@Configuration
@ConditionalOnExpression("'${messaging.provider:none}' == 'kafka' || '${messaging.provider:none}' == 'hybrid'")
public class CalendarKafkaTopicConfig {

    @Bean
    public NewTopic calendarEventsTopic(@Value("${messaging.topic.calendar-events}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}