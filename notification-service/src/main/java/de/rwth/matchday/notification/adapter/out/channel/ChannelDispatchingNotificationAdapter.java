package de.rwth.matchday.notification.adapter.out.channel;

import de.rwth.matchday.notification.domain.NotificationMessage;
import de.rwth.matchday.notification.port.out.SendNotificationPort;
import org.springframework.stereotype.Component;

@Component
public class ChannelDispatchingNotificationAdapter implements SendNotificationPort {

    private final NotificationChannelFactory factory;

    public ChannelDispatchingNotificationAdapter(NotificationChannelFactory factory) {
        this.factory = factory;
    }

    @Override
    public void send(NotificationMessage message) {
        factory.getSender(message.channel()).send(message);
    }
}