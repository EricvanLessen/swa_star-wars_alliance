package de.rwth.matchday.notification.port.out;

import de.rwth.matchday.notification.domain.PlayerContact;

public interface SavePlayerContactPort {
    void save(PlayerContact contact);
}