package de.rwth.matchday.mqtttemplate.port.in;

import de.rwth.matchday.mqtttemplate.domain.ExampleEvent;
import java.util.List;

/** In Service B, this is replaced by your existing domain Use Case (e.g., RecordConfirmedResultUseCase). */
public interface HandleIncomingEventUseCase {
    void handle(ExampleEvent event);
    List<ExampleEvent> receivedEvents();
}