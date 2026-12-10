package de.rwth.matchday.notification.adapter.in.web;

import de.rwth.matchday.notification.domain.ContactChannel;
import de.rwth.matchday.notification.domain.ContactInfo;
import de.rwth.matchday.notification.domain.NotificationDeliveryRecord;
import de.rwth.matchday.notification.domain.PlayerContact;
import de.rwth.matchday.notification.domain.PlayerId;
import de.rwth.matchday.notification.port.in.GetNotificationHistoryUseCase;
import de.rwth.matchday.notification.port.in.ManagePlayerContactUseCase;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final ManagePlayerContactUseCase contactUseCase;
    private final GetNotificationHistoryUseCase historyUseCase;

    public NotificationController(
            ManagePlayerContactUseCase contactUseCase,
            GetNotificationHistoryUseCase historyUseCase) {
        this.contactUseCase = contactUseCase;
        this.historyUseCase = historyUseCase;
    }

    public record UpsertContactRequest(
            String playerName,
            String email,
            String phoneNumber,
            ContactChannel preferredChannel) {}

    public record ContactResponse(
            UUID playerId,
            String playerName,
            String email,
            String phoneNumber,
            ContactChannel preferredChannel) {
        static ContactResponse from(PlayerContact c) {
            return new ContactResponse(
                    c.getPlayerId().value(),
                    c.getPlayerName(),
                    c.getContactInfo().email(),
                    c.getContactInfo().phoneNumber(),
                    c.getPreferredChannel());
        }
    }

    public record DeliveryHistoryResponse(
            UUID notificationId,
            UUID matchId,
            UUID playerId,
            ContactChannel channel,
            String eventType,
            String subject,
            String status,
            String detail,
            Instant recordedAt) {
        static DeliveryHistoryResponse from(NotificationDeliveryRecord r) {
            return new DeliveryHistoryResponse(
                    r.notificationId(),
                    r.matchId() == null ? null : r.matchId().value(),
                    r.playerId().value(),
                    r.channel(),
                    r.eventType().name(),
                    r.subject(),
                    r.status().name(),
                    r.detail(),
                    r.recordedAt());
        }
    }

    @PutMapping("/contacts/{playerId}")
    public ContactResponse upsertContact(
            @PathVariable UUID playerId,
            @RequestBody UpsertContactRequest body) {
        if (body == null) throw new IllegalArgumentException("Request body is required");
        var command = new ManagePlayerContactUseCase.UpsertContactCommand(
                new PlayerId(playerId),
                body.playerName(),
                new ContactInfo(body.email(), body.phoneNumber()),
                body.preferredChannel());
        return ContactResponse.from(contactUseCase.upsertContact(command));
    }

    @GetMapping("/contacts")
    public List<ContactResponse> listContacts() {
        return contactUseCase.listContacts().stream().map(ContactResponse::from).toList();
    }

    @GetMapping("/contacts/{playerId}")
    public ContactResponse getContact(@PathVariable UUID playerId) {
        return ContactResponse.from(contactUseCase.getContact(new PlayerId(playerId)));
    }

    @GetMapping("/history")
    public List<DeliveryHistoryResponse> listHistory() {
        return historyUseCase.listHistory().stream().map(DeliveryHistoryResponse::from).toList();
    }
}