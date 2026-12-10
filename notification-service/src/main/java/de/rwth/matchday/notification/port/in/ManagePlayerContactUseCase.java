package de.rwth.matchday.notification.port.in;

import de.rwth.matchday.notification.domain.ContactChannel;
import de.rwth.matchday.notification.domain.ContactInfo;
import de.rwth.matchday.notification.domain.PlayerContact;
import de.rwth.matchday.notification.domain.PlayerId;
import java.util.List;

public interface ManagePlayerContactUseCase {
    PlayerContact upsertContact(UpsertContactCommand command);
    PlayerContact getContact(PlayerId playerId);
    List<PlayerContact> listContacts();

    record UpsertContactCommand(
            PlayerId playerId,
            String playerName,
            ContactInfo contactInfo,
            ContactChannel preferredChannel) {}
}