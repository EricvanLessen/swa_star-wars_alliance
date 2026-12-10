package de.rwth.matchday.lineup.adapter.out.messaging;

import de.rwth.matchday.lineup.adapter.out.messaging.kafka.KafkaLineupEventPublisher;
import de.rwth.matchday.lineup.adapter.out.messaging.mqtt.MqttLineupEventPublisher;
import de.rwth.matchday.lineup.domain.model.lineup.LineupConfirmed;
import de.rwth.matchday.lineup.domain.model.recommendation.LineupChangeSuggested;
import de.rwth.matchday.lineup.port.out.PublishLineupEventPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
@ConditionalOnProperty(name = "messaging.provider", havingValue = "hybrid")
public class CompositeLineupEventPublisher implements PublishLineupEventPort {

    private final KafkaLineupEventPublisher kafkaPublisher;
    private final MqttLineupEventPublisher mqttPublisher;

    public CompositeLineupEventPublisher(
            KafkaLineupEventPublisher kafkaPublisher,
            MqttLineupEventPublisher mqttPublisher) {
        this.kafkaPublisher = kafkaPublisher;
        this.mqttPublisher = mqttPublisher;
    }

    @Override
    public void publishLineupConfirmed(LineupConfirmed event) {
        kafkaPublisher.publishLineupConfirmed(event);
        mqttPublisher.publishLineupConfirmed(event);
    }

    @Override
    public void publishLineupChangeSuggested(LineupChangeSuggested event) {
        kafkaPublisher.publishLineupChangeSuggested(event);
        mqttPublisher.publishLineupChangeSuggested(event);
    }
}