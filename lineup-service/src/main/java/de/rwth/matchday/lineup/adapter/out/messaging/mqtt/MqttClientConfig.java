package de.rwth.matchday.lineup.adapter.out.messaging.mqtt;

import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.IMqttClient;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

/**
 * MQTT client for publishing lineup events (Eclipse Paho, MQTT 3.1.1).
 */
@Slf4j
@Configuration
@ConditionalOnExpression("'${messaging.provider:none}' == 'mqtt' || '${messaging.provider:none}' == 'hybrid'")
public class MqttClientConfig {

    @Bean(destroyMethod = "close")
    public IMqttClient mqttClient(@Value("${mqtt.broker.url}") String brokerUrl,
                                  @Value("${mqtt.client.id}") String clientId) throws MqttException {
        return new MqttClient(brokerUrl, clientId, new MemoryPersistence());
    }

    @Bean
    public MqttConnectOptions mqttConnectOptions() {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(5);
        return options;
    }
}
