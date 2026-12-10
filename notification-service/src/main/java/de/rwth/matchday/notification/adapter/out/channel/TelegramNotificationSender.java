package de.rwth.matchday.notification.adapter.out.channel;

import de.rwth.matchday.notification.domain.ContactChannel;
import de.rwth.matchday.notification.domain.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Placeholder strategy for Telegram Bot API integration.
 * To implement: inject bot token via @Value("${notification.telegram.bot-token}") and POST to
 * https://api.telegram.org/bot<token>/sendMessage using Spring RestClient.
 */
@Component
public class TelegramNotificationSender implements NotificationChannelSender {

    private static final Logger log = LoggerFactory.getLogger(TelegramNotificationSender.class);

    @Override
    public ContactChannel supportedChannel() {
        return ContactChannel.TELEGRAM;
    }

    @Override
    public void send(NotificationMessage message) {
        String target = message.contactInfo().phoneNumber();
        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("Phone number / Telegram chat ID missing for player " + message.playerId().value());
        }
        // TODO: Integrate Telegram Bot API (RestClient POST /sendMessage)
        log.info("[TELEGRAM - Not yet implemented] Target: {} ({}) | Subject: {}",
                target, message.recipientName(), message.subject());
    }
}