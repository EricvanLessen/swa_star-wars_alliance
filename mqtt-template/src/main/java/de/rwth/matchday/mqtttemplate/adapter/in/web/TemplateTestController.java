package de.rwth.matchday.mqtttemplate.adapter.in.web;

import de.rwth.matchday.mqtttemplate.domain.ExampleEvent;
import de.rwth.matchday.mqtttemplate.port.in.HandleIncomingEventUseCase;
import de.rwth.matchday.mqtttemplate.port.in.TriggerEventUseCase;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/template")
public class TemplateTestController {

    private final TriggerEventUseCase triggerUseCase;
    private final HandleIncomingEventUseCase incomingUseCase;

    public TemplateTestController(TriggerEventUseCase triggerUseCase,
                                  HandleIncomingEventUseCase incomingUseCase) {
        this.triggerUseCase = triggerUseCase;
        this.incomingUseCase = incomingUseCase;
    }

    public record PublishRequest(UUID aggregateId, String eventType, String payload) {}

    @PostMapping("/publish")
    public ExampleEvent publish(@RequestBody PublishRequest req) {
        UUID aggId = req.aggregateId() != null ? req.aggregateId() : UUID.randomUUID();
        return triggerUseCase.trigger(aggId, req.eventType(), req.payload());
    }

    @GetMapping("/received")
    public List<ExampleEvent> received() {
        return incomingUseCase.receivedEvents();
    }
}