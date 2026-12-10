package de.rwth.matchday.notification.port.out;

import de.rwth.matchday.notification.domain.PlayerContact;
import de.rwth.matchday.notification.domain.PlayerId;
import java.util.List;
import java.util.Optional;

public interface LoadPlayerContactPort {
    Optional<PlayerContact> loadByPlayerId(PlayerId playerId);
    List<PlayerContact> loadAll();
}