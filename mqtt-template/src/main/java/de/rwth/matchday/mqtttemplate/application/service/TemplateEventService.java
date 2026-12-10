package de.rwth.matchday.mqtttemplate.application.service;

import de.rwth.matchday.mqtttemplate.domain.ExampleEvent;
import de.rwth.matchday.mqtttemplate.port.in.HandleIncomingEventUseCase;
import de.rwth.matchday.mqtttemplate.port.in.TriggerEventUseCase;
import de.rwth.matchday.mqtttemplate.port.out.PublishEventPort;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TemplateEventService implements TriggerEventUseCase, HandleIncomingEventUseCase {

    private static final Logger log = LoggerFactory.getLogger(TemplateEventService.class);

    private final PublishEventPort publisher;
    private final List<ExampleEvent> received = new CopyOnWriteArrayList<>();

    public TemplateEventService(PublishEventPort publisher) {
        this.publisher = publisher;
    }

    @Override
    public ExampleEvent trigger(UUID aggregateId, String eventType, String payload) {
        // 1. Execute domain logic & persist aggregate state first.
        ExampleEvent event = new ExampleEvent(
                UUID.randomUUID(), aggregateId, eventType, payload, Instant.now());

        // 2. Emit integration event only after state change succeeded.
        publisher.publish(event);
        return event;
    }

    @Override
    public void handle(ExampleEvent event) {
        log.info("Application core handled incoming event: id={}, type={}, aggregateId={}",
                event.eventId(), event.eventType(), event.aggregateId());
        received.add(event);
    }

    @Override
    public List<ExampleEvent> receivedEvents() {
        return List.copyOf(received);
    }
}