package de.rwth.matchday.mqtttemplate.port.out;

import de.rwth.matchday.mqtttemplate.domain.ExampleEvent;

/** Technology-agnostic outbound port: implemented by MQTT now and Kafka later. */
public interface PublishEventPort {
    void publish(ExampleEvent event);
}