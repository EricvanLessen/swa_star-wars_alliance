package de.rwth.matchday.notification.adapter.out.channel;

import de.rwth.matchday.notification.domain.ContactChannel;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class NotificationChannelFactory {

    private final Map<ContactChannel, NotificationChannelSender> senders;

    public NotificationChannelFactory(List<NotificationChannelSender> availableSenders) {
        this.senders = availableSenders.stream()
                .collect(Collectors.toUnmodifiableMap(
                        NotificationChannelSender::supportedChannel,
                        Function.identity()));
    }

    public NotificationChannelSender getSender(ContactChannel channel) {
        NotificationChannelSender sender = senders.get(channel);
        if (sender == null) {
            throw new IllegalArgumentException("No sender registered for channel: " + channel);
        }
        return sender;
    }
}