package de.rwth.matchday.notification.adapter.out.channel;

import de.rwth.matchday.notification.domain.ContactChannel;
import de.rwth.matchday.notification.domain.NotificationMessage;

public interface NotificationChannelSender {
    ContactChannel supportedChannel();
    void send(NotificationMessage message);
}