package ch.zhaw.it.pm3.occupi.feedback;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Service responsible for sending feedback emails via the configured SMTP mail sender.
 */
@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String mailAddress;

    /**
     * @param mailSender the Spring mail sender to use for dispatching emails
     */
    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Sends a feedback email to the application's configured mail address.
     *
     * @param subject the subject line provided by the user
     * @param message the body text provided by the user
     */
    public void sendFeedback(String subject, String message) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(mailAddress);
        mail.setTo(mailAddress);
        mail.setSubject("[Occupi Feedback] " + subject);
        mail.setText(message);
        mailSender.send(mail);
    }

    public void sendVerificationEmail(String to, String verificationLink) {
        if (mailAddress == null || mailAddress.isBlank()) {
            logger.warn("Mail not configured — verification link for {}: {}", to, verificationLink);
            return;
        }
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(mailAddress);
        mail.setTo(to);
        mail.setSubject("[Occupi] Bitte bestätige deine E-Mail-Adresse");
        mail.setText("Hallo,\n\nbitte klicke auf den folgenden Link, um deine E-Mail-Adresse zu bestätigen:\n\n"
                + verificationLink
                + "\n\nDanach kannst du dich in Occupi einloggen.\n\nDiesen Link hast du nicht angefordert? Ignoriere diese E-Mail.");
        mailSender.send(mail);
    }
}
