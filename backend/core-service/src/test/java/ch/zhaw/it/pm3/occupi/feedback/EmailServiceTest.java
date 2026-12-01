package ch.zhaw.it.pm3.occupi.feedback;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock private JavaMailSender mailSender;

    private EmailService service;

    @BeforeEach
    void setUp() {
        service = new EmailService(mailSender);
        ReflectionTestUtils.setField(service, "mailAddress", "noreply@occupi.test");
    }

    @Test
    void sendFeedback_buildsMessageWithPrefixedSubjectAndSends() {
        service.sendFeedback("Bug report", "Something broke");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getFrom()).isEqualTo("noreply@occupi.test");
        assertThat(sent.getTo()).containsExactly("noreply@occupi.test");
        assertThat(sent.getSubject()).isEqualTo("[Occupi Feedback] Bug report");
        assertThat(sent.getText()).isEqualTo("Something broke");
    }

    @Test
    void sendVerificationEmail_buildsLocalizedMessageWithLink() {
        service.sendVerificationEmail("user@zhaw.ch", "https://occupi/verify?token=abc");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getTo()).containsExactly("user@zhaw.ch");
        assertThat(sent.getFrom()).isEqualTo("noreply@occupi.test");
        assertThat(sent.getSubject()).contains("Occupi").contains("E-Mail-Adresse");
        assertThat(sent.getText()).contains("https://occupi/verify?token=abc");
    }

    @Test
    void sendVerificationEmail_blankConfiguredMail_skipsSending() {
        ReflectionTestUtils.setField(service, "mailAddress", "  ");

        service.sendVerificationEmail("user@zhaw.ch", "https://occupi/verify?token=abc");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendVerificationEmail_nullConfiguredMail_skipsSending() {
        ReflectionTestUtils.setField(service, "mailAddress", null);

        service.sendVerificationEmail("user@zhaw.ch", "https://occupi/verify?token=abc");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
