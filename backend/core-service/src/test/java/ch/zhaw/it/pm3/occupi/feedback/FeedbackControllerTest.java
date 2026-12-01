package ch.zhaw.it.pm3.occupi.feedback;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FeedbackControllerTest {

    @Mock private EmailService emailService;

    private FeedbackController controller;

    @BeforeEach
    void setUp() {
        controller = new FeedbackController(emailService);
    }

    @Test
    void submitFeedback_emailSentSuccessfully_returns200() {
        var response = controller.submitFeedback(new FeedbackController.FeedbackRequest("Subject", "Body"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("message", "Feedback sent");
        verify(emailService).sendFeedback("Subject", "Body");
    }

    @Test
    void submitFeedback_emailServiceThrows_returns500() {
        doThrow(new RuntimeException("SMTP error")).when(emailService).sendFeedback(anyString(), anyString());

        var response = controller.submitFeedback(new FeedbackController.FeedbackRequest("Subject", "Body"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsKey("error");
    }

    @Test
    void submitFeedback_forwardsSubjectAndMessageToEmailService() {
        controller.submitFeedback(new FeedbackController.FeedbackRequest("Hello", "World"));

        verify(emailService).sendFeedback("Hello", "World");
    }

    @Test
    void submitFeedback_blankOrTooLong_returns400WithoutSending() {
        assertThat(controller.submitFeedback(new FeedbackController.FeedbackRequest(" ", "Body"))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(controller.submitFeedback(new FeedbackController.FeedbackRequest("S", null))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(controller.submitFeedback(new FeedbackController.FeedbackRequest("S", "x".repeat(5001)))
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(emailService, never()).sendFeedback(any(), any());
    }
}
