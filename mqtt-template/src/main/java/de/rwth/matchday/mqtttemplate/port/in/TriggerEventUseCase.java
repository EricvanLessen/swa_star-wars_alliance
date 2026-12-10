package de.rwth.matchday.mqtttemplate.port.in;

import de.rwth.matchday.mqtttemplate.domain.ExampleEvent;
import java.util.UUID;

public interface TriggerEventUseCase {
    ExampleEvent trigger(UUID aggregateId, String eventType, String payload);
}