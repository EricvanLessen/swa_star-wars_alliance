package de.rwth.matchday.notification.adapter.out.persistence;

import de.rwth.matchday.notification.domain.PlayerContact;
import de.rwth.matchday.notification.domain.PlayerId;
import de.rwth.matchday.notification.port.out.LoadPlayerContactPort;
import de.rwth.matchday.notification.port.out.SavePlayerContactPort;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("!mysql")
public class InMemoryPlayerContactRepository implements LoadPlayerContactPort, SavePlayerContactPort {

    private final ConcurrentMap<PlayerId, PlayerContact> contacts = new ConcurrentHashMap<>();

    @Override
    public Optional<PlayerContact> loadByPlayerId(PlayerId playerId) {
        return Optional.ofNullable(contacts.get(playerId));
    }

    @Override
    public List<PlayerContact> loadAll() {
        return contacts.values().stream()
                .sorted(Comparator.comparing(PlayerContact::getPlayerName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public void save(PlayerContact contact) {
        contacts.put(contact.getPlayerId(), contact);
    }
}