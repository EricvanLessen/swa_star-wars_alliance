package de.rwth.matchday.notification.port.out;

import de.rwth.matchday.notification.domain.NotificationMessage;

public interface SendNotificationPort {
    void send(NotificationMessage message);
}