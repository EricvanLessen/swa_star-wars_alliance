package de.rwth.matchday.notification.adapter.out.channel;

import de.rwth.matchday.notification.domain.ContactChannel;
import de.rwth.matchday.notification.domain.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailNotificationSender implements NotificationChannelSender {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationSender.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean smtpEnabled;
    private final String fromAddress;

    public EmailNotificationSender(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${notification.email.smtp-enabled:false}") boolean smtpEnabled,
            @Value("${notification.email.from:noreply@matchday.local}") String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.smtpEnabled = smtpEnabled;
        this.fromAddress = fromAddress;
    }

    @Override
    public ContactChannel supportedChannel() {
        return ContactChannel.EMAIL;
    }

    @Override
    public void send(NotificationMessage message) {
        String recipientEmail = message.contactInfo().email();
        if (recipientEmail == null || recipientEmail.isBlank()) {
            throw new IllegalArgumentException("Recipient email is missing for player " + message.playerId().value());
        }

        if (!smtpEnabled) {
            log.info("[EMAIL - Simulated] To: {} <{}> | Subject: {} | Body: {}",
                    message.recipientName(), recipientEmail, message.subject(), message.body());
            return;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            throw new IllegalStateException("SMTP is enabled, but no JavaMailSender bean is configured");
        }

        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(fromAddress);
        mail.setTo(recipientEmail);
        mail.setSubject(message.subject());
        mail.setText(message.body());

        mailSender.send(mail);
        log.info("[EMAIL - Sent] To: {} | Subject: {}", recipientEmail, message.subject());
    }
}