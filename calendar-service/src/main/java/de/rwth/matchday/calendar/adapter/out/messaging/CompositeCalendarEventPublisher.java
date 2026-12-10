package de.rwth.matchday.calendar.adapter.out.messaging;

import de.rwth.matchday.calendar.adapter.out.messaging.kafka.KafkaCalendarEventPublisher;
import de.rwth.matchday.calendar.adapter.out.mqtt.MqttCalendarEventPublisher;
import de.rwth.matchday.calendar.domain.ScheduledMatch;
import de.rwth.matchday.calendar.port.out.PublishCalendarEventPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
@Primary
@ConditionalOnProperty(name = "messaging.provider", havingValue = "hybrid")
public class CompositeCalendarEventPublisher implements PublishCalendarEventPort {

    private final KafkaCalendarEventPublisher kafkaPublisher;
    private final MqttCalendarEventPublisher mqttPublisher;

    public CompositeCalendarEventPublisher(
            KafkaCalendarEventPublisher kafkaPublisher,
            MqttCalendarEventPublisher mqttPublisher) {
        this.kafkaPublisher = kafkaPublisher;
        this.mqttPublisher = mqttPublisher;
    }

    @Override
    public void publishMatchScheduled(ScheduledMatch match) {
        kafkaPublisher.publishMatchScheduled(match);
        mqttPublisher.publishMatchScheduled(match);
    }

    @Override
    public void publishMatchRescheduled(ScheduledMatch match) {
        kafkaPublisher.publishMatchRescheduled(match);
        mqttPublisher.publishMatchRescheduled(match);
    }

    @Override
    public void publishMatchReminder(ScheduledMatch match) {
        kafkaPublisher.publishMatchReminder(match);
        mqttPublisher.publishMatchReminder(match);
    }

    @Override
    public void publishScheduleImported(List<ScheduledMatch> matches) {
        kafkaPublisher.publishScheduleImported(matches);
        mqttPublisher.publishScheduleImported(matches);
    }
}