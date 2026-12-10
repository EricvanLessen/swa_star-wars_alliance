package de.rwth.matchday.availability.adapter.out.messaging;

import de.rwth.matchday.availability.adapter.out.messaging.kafka.KafkaAvailabilityEventPublisher;
import de.rwth.matchday.availability.adapter.out.messaging.mqtt.MqttAvailabilityEventPublisher;
import de.rwth.matchday.availability.domain.AvailabilityStatus;
import de.rwth.matchday.availability.domain.MatchAvailability;
import de.rwth.matchday.availability.domain.PlayerId;
import de.rwth.matchday.availability.port.out.PublishAvailabilityEventPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
@ConditionalOnProperty(name = "messaging.provider", havingValue = "hybrid")
public class CompositeAvailabilityEventPublisher implements PublishAvailabilityEventPort {

    private final KafkaAvailabilityEventPublisher kafkaPublisher;
    private final MqttAvailabilityEventPublisher mqttPublisher;

    public CompositeAvailabilityEventPublisher(
            KafkaAvailabilityEventPublisher kafkaPublisher,
            MqttAvailabilityEventPublisher mqttPublisher) {
        this.kafkaPublisher = kafkaPublisher;
        this.mqttPublisher = mqttPublisher;
    }

    @Override
    public void publishAvailabilityRequested(MatchAvailability availability, boolean rescheduled) {
        kafkaPublisher.publishAvailabilityRequested(availability, rescheduled);
        mqttPublisher.publishAvailabilityRequested(availability, rescheduled);
    }

    @Override
    public void publishAllAvailabilitiesCollected(MatchAvailability availability) {
        kafkaPublisher.publishAllAvailabilitiesCollected(availability);
        mqttPublisher.publishAllAvailabilitiesCollected(availability);
    }

    @Override
    public void publishAvailabilityChanged(
            MatchAvailability availability, PlayerId changedPlayer, AvailabilityStatus newStatus) {
        kafkaPublisher.publishAvailabilityChanged(availability, changedPlayer, newStatus);
        mqttPublisher.publishAvailabilityChanged(availability, changedPlayer, newStatus);
    }
}