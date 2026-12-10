package de.rwth.matchday.notification.adapter.out.persistence.jpa;

import de.rwth.matchday.notification.domain.ContactInfo;
import de.rwth.matchday.notification.domain.PlayerContact;
import de.rwth.matchday.notification.domain.PlayerId;
import de.rwth.matchday.notification.port.out.LoadPlayerContactPort;
import de.rwth.matchday.notification.port.out.SavePlayerContactPort;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("mysql")
public class JpaPlayerContactAdapter implements LoadPlayerContactPort, SavePlayerContactPort {

    private final SpringDataPlayerContactRepository repository;

    public JpaPlayerContactAdapter(SpringDataPlayerContactRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<PlayerContact> loadByPlayerId(PlayerId playerId) {
        return repository.findById(playerId.value()).map(JpaPlayerContactAdapter::toDomain);
    }

    @Override
    public List<PlayerContact> loadAll() {
        return repository.findAll().stream()
                .map(JpaPlayerContactAdapter::toDomain)
                .sorted(Comparator.comparing(PlayerContact::getPlayerName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public void save(PlayerContact contact) {
        repository.save(new PlayerContactJpaEntity(
                contact.getPlayerId().value(),
                contact.getPlayerName(),
                contact.getContactInfo().email(),
                contact.getContactInfo().phoneNumber(),
                contact.getPreferredChannel()));
    }

    private static PlayerContact toDomain(PlayerContactJpaEntity entity) {
        return new PlayerContact(
                new PlayerId(entity.getPlayerId()),
                entity.getPlayerName(),
                new ContactInfo(entity.getEmail(), entity.getPhoneNumber()),
                entity.getPreferredChannel());
    }
}