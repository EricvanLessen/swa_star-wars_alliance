package de.rwth.matchday.mqtttemplate.adapter.out.messaging;

import de.rwth.matchday.mqtttemplate.domain.ExampleEvent;
import de.rwth.matchday.mqtttemplate.port.out.PublishEventPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "messaging.provider", havingValue = "none", matchIfMissing = true)
public class NoOpEventPublisher implements PublishEventPort {

    private static final Logger log = LoggerFactory.getLogger(NoOpEventPublisher.class);

    @Override
    public void publish(ExampleEvent event) {
        log.debug("Messaging disabled (provider=none); skipping publish of {}", event.eventId());
    }
}