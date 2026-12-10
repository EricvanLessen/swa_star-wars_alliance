package de.rwth.matchday.notification.application.service;

import de.rwth.matchday.notification.domain.NotificationDeliveryRecord;
import de.rwth.matchday.notification.domain.NotificationDeliveryRecord.DeliveryStatus;
import de.rwth.matchday.notification.domain.NotificationMessage;
import de.rwth.matchday.notification.domain.PlayerContact;
import de.rwth.matchday.notification.domain.PlayerId;
import de.rwth.matchday.notification.port.in.GetNotificationHistoryUseCase;
import de.rwth.matchday.notification.port.in.ManagePlayerContactUseCase;
import de.rwth.matchday.notification.port.in.ProcessNotificationEventUseCase;
import de.rwth.matchday.notification.port.out.LoadPlayerContactPort;
import de.rwth.matchday.notification.port.out.LoadTeamPlayersPort;
import de.rwth.matchday.notification.port.out.NotificationHistoryPort;
import de.rwth.matchday.notification.port.out.SavePlayerContactPort;
import de.rwth.matchday.notification.port.out.SendNotificationPort;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService
        implements ProcessNotificationEventUseCase, ManagePlayerContactUseCase, GetNotificationHistoryUseCase {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final ZoneId CLUB_ZONE = ZoneId.of("Europe/Berlin");
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("EEE, dd.MM.yyyy", Locale.ENGLISH).withZone(CLUB_ZONE);
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(CLUB_ZONE);
    private static final String SIGN_OFF = "\n\nBest regards,\nMatchday Club System";

    private final LoadPlayerContactPort loadContactPort;
    private final SavePlayerContactPort saveContactPort;
    private final LoadTeamPlayersPort teamPlayersPort;
    private final SendNotificationPort sendNotificationPort;
    private final NotificationHistoryPort historyPort;

    public NotificationService(
            LoadPlayerContactPort loadContactPort,
            SavePlayerContactPort saveContactPort,
            LoadTeamPlayersPort teamPlayersPort,
            SendNotificationPort sendNotificationPort,
            NotificationHistoryPort historyPort) {
        this.loadContactPort = loadContactPort;
        this.saveContactPort = saveContactPort;
        this.teamPlayersPort = teamPlayersPort;
        this.sendNotificationPort = sendNotificationPort;
        this.historyPort = historyPort;
    }

    @Override
    public void process(NotificationEventCommand command) {
        Set<PlayerId> recipients = resolveRecipients(command);

        for (PlayerId playerId : recipients) {
            var contactOpt = loadContactPort.loadByPlayerId(playerId);
            if (contactOpt.isEmpty()) {
                log.warn("No stored contact info for player {}; skipping notification {}",
                        playerId.value(), command.eventType());
                historyPort.record(new NotificationDeliveryRecord(
                        UUID.randomUUID(), command.matchId(), playerId, null, command.eventType(),
                        "", DeliveryStatus.SKIPPED, "No contact record stored", Instant.now()));
                continue;
            }

            PlayerContact contact = contactOpt.get();
            NotificationMessage message = composeMessage(command, contact);

            try {
                sendNotificationPort.send(message);
                historyPort.record(new NotificationDeliveryRecord(
                        message.notificationId(), message.matchId(), playerId, message.channel(),
                        message.eventType(), message.subject(), DeliveryStatus.SENT,
                        "Dispatched via " + message.channel(), Instant.now()));
            } catch (Exception e) {
                log.error("Failed to notify player {} via {}: {}",
                        playerId.value(), message.channel(), e.getMessage());
                historyPort.record(new NotificationDeliveryRecord(
                        message.notificationId(), message.matchId(), playerId, message.channel(),
                        message.eventType(), message.subject(), DeliveryStatus.FAILED,
                        e.getMessage(), Instant.now()));
            }
        }
    }

    private Set<PlayerId> resolveRecipients(NotificationEventCommand command) {
        if (!command.playerIds().isEmpty()) {
            return command.playerIds();
        }
        return teamPlayersPort.loadPlayersForTeams(command.teamIds());
    }

    private NotificationMessage composeMessage(NotificationEventCommand cmd, PlayerContact contact) {
        String title = matchTitle(cmd);
        String shortDate = cmd.kickoffAt() != null ? DATE_FMT.format(cmd.kickoffAt()) : null;
        String detailsBlock = buildMatchDetailsBlock(cmd, title);

        String subject;
        String body;
        switch (cmd.eventType()) {
            case SCHEDULE_IMPORTED -> {
                String seasonLabel = hasText(cmd.season()) ? " " + cmd.season() : "";
                int count = cmd.scheduledMatches().size();
                subject = "League Schedule" + seasonLabel + " (" + count + (count == 1 ? " Match" : " Matches") + ")";
                body = buildScheduleOverviewBody(contact.getPlayerName(), cmd);
            }
            case MATCH_SCHEDULED -> {
                subject = appendDate("New Match Scheduled: " + title, shortDate);
                body = "Hi " + contact.getPlayerName() + ",\n\n"
                        + "A new league match has been added to your schedule:\n\n"
                        + detailsBlock
                        + SIGN_OFF;
            }
            case MATCH_RESCHEDULED -> {
                subject = appendDate("Match Rescheduled: " + title, shortDate);
                body = "Hi " + contact.getPlayerName() + ",\n\n"
                        + "The schedule for your upcoming match has been updated:\n\n"
                        + detailsBlock
                        + "\n\nPlease review the new date/location and update your availability if needed."
                        + SIGN_OFF;
            }
            case AVAILABILITY_REQUESTED -> {
                subject = appendDate("Availability Needed: " + title, shortDate);
                String note = hasText(cmd.extraDetails()) ? "\n\nNote: " + cmd.extraDetails() : "";
                body = "Hi " + contact.getPlayerName() + ",\n\n"
                        + "Please submit your availability (Available, Maybe, or Unavailable) for the upcoming match:\n\n"
                        + detailsBlock
                        + note
                        + SIGN_OFF;
            }
            case MATCH_REMINDER -> {
                subject = appendDate("Reminder (3 Days): " + title, shortDate);
                body = "Hi " + contact.getPlayerName() + ",\n\n"
                        + "Just a quick reminder that your match takes place in 3 days:\n\n"
                        + detailsBlock
                        + "\n\nGood luck at the table!"
                        + SIGN_OFF;
            }
            case LINEUP_PUBLISHED -> {
                subject = appendDate("Lineup Confirmed: " + title, shortDate);
                StringBuilder sb = new StringBuilder();
                sb.append("Hi ").append(contact.getPlayerName()).append(",\n\n")
                        .append("The official lineup for your upcoming match has been confirmed.");
                if (!detailsBlock.isEmpty()) {
                    sb.append("\n\n").append(detailsBlock);
                }
                sb.append("\n\nCheck the club portal for the full singles and doubles order.")
                        .append(SIGN_OFF);
                body = sb.toString();
            }
            case LINEUP_UPDATED -> {
                subject = appendDate("Lineup Change Suggested: " + title, shortDate);
                StringBuilder sb = new StringBuilder();
                sb.append("Hi ").append(contact.getPlayerName()).append(",\n\n")
                        .append("A lineup change has been suggested for your upcoming match.");
                if (!detailsBlock.isEmpty()) {
                    sb.append("\n\n").append(detailsBlock);
                }
                if (hasText(cmd.extraDetails())) {
                    sb.append("\n\nReason: ").append(cmd.extraDetails());
                }
                sb.append("\n\nPlease review the suggested lineup in the club portal.")
                        .append(SIGN_OFF);
                body = sb.toString();
            }
            default -> throw new IllegalStateException("Unhandled event type: " + cmd.eventType());
        }

        return new NotificationMessage(
                UUID.randomUUID(),
                cmd.matchId(),
                contact.getPlayerId(),
                contact.getPlayerName(),
                contact.getContactInfo(),
                contact.getPreferredChannel(),
                cmd.eventType(),
                subject,
                body,
                Instant.now());
    }

    private String buildScheduleOverviewBody(String playerName, NotificationEventCommand cmd) {
        String seasonLabel = hasText(cmd.season()) ? " for season " + cmd.season() : "";
        StringBuilder sb = new StringBuilder();
        sb.append("Hi ").append(playerName).append(",\n\n")
                .append("The league schedule").append(seasonLabel)
                .append(" has been uploaded. Here is an overview of all matches:\n\n");

        int index = 1;
        for (MatchSummary m : cmd.scheduledMatches()) {
            String dateStr = m.startTimestamp() != null ? DATE_FMT.format(m.startTimestamp()) : "TBD";
            String timeStr = formatTimeRange(m.startTimestamp(), m.endTimestamp());
            String teams = (hasText(m.homeTeam()) && hasText(m.guestTeam()))
                    ? m.homeTeam() + " vs. " + m.guestTeam()
                    : "Match";
            String location = hasText(m.matchLocation()) ? m.matchLocation() : "TBD";
            String matchDayPrefix = m.matchDay() > 0 ? "Matchday " + m.matchDay() + " | " : "";

            sb.append(index++).append(". ").append(matchDayPrefix)
                    .append(dateStr).append(", ").append(timeStr).append("\n")
                    .append("   ").append(teams).append("\n")
                    .append("   Location: ").append(location).append("\n\n");
        }

        sb.append("You will receive separate requests to submit your availability for each match.")
                .append(SIGN_OFF);
        return sb.toString();
    }

    private String buildMatchDetailsBlock(NotificationEventCommand cmd, String title) {
        StringBuilder sb = new StringBuilder();
        if (hasText(cmd.homeTeam()) && hasText(cmd.guestTeam())) {
            sb.append("Match:    ").append(title);
            if (cmd.matchDay() != null && cmd.matchDay() > 0) {
                sb.append(" (Matchday ").append(cmd.matchDay()).append(")");
            }
        }
        if (cmd.kickoffAt() != null) {
            if (!sb.isEmpty()) sb.append("\n");
            sb.append("Date:     ").append(DATE_FMT.format(cmd.kickoffAt())).append("\n");
            sb.append("Time:     ").append(TIME_FMT.format(cmd.kickoffAt())).append(" (Europe/Berlin)");
        }
        if (hasText(cmd.matchLocation())) {
            if (!sb.isEmpty()) sb.append("\n");
            sb.append("Location: ").append(cmd.matchLocation());
        }
        return sb.toString();
    }

    private String matchTitle(NotificationEventCommand cmd) {
        if (hasText(cmd.homeTeam()) && hasText(cmd.guestTeam())) {
            return cmd.homeTeam() + " vs. " + cmd.guestTeam();
        }
        return "Upcoming Match";
    }

    private String formatTimeRange(Instant start, Instant end) {
        if (start == null) return "TBD";
        if (end != null) {
            return TIME_FMT.format(start) + " - " + TIME_FMT.format(end) + " (Europe/Berlin)";
        }
        return TIME_FMT.format(start) + " (Europe/Berlin)";
    }

    private static String appendDate(String base, String shortDate) {
        return shortDate == null ? base : base + " (" + shortDate + ")";
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Override
    public PlayerContact upsertContact(UpsertContactCommand command) {
        PlayerContact contact = loadContactPort.loadByPlayerId(command.playerId())
                .map(existing -> {
                    existing.update(command.playerName(), command.contactInfo(), command.preferredChannel());
                    return existing;
                })
                .orElseGet(() -> new PlayerContact(
                        command.playerId(), command.playerName(), command.contactInfo(), command.preferredChannel()));
        saveContactPort.save(contact);
        return contact;
    }

    @Override
    public PlayerContact getContact(PlayerId playerId) {
        return loadContactPort.loadByPlayerId(playerId)
                .orElseThrow(() -> new NoSuchElementException("Contact not found for player: " + playerId.value()));
    }

    @Override
    public List<PlayerContact> listContacts() {
        return loadContactPort.loadAll();
    }

    @Override
    public List<NotificationDeliveryRecord> listHistory() {
        return historyPort.loadAll();
    }
}