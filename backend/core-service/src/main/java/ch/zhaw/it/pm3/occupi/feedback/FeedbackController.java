package ch.zhaw.it.pm3.occupi.feedback;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

/**
 * REST controller for submitting user feedback.
 * <p>
 * Accepts a subject and message from the client and forwards them as an email
 * via {@link EmailService}.
 */
@RestController
@RequestMapping({"/api/feedback", "/api/v1/feedback"})
public class FeedbackController {

    private static final int MAX_SUBJECT = 200;
    private static final int MAX_MESSAGE = 5000;

    private final EmailService emailService;

    /**
     * @param emailService service used to dispatch feedback emails
     */
    public FeedbackController(EmailService emailService) {
        this.emailService = emailService;
    }

    /**
     * Accepts a feedback submission and sends it as an email.
     *
     * @param req the feedback payload containing subject and message
     * @return {@code 200 OK} on success; {@code 500 Internal Server Error} if the email could not be sent
     */
    @PostMapping
    public ResponseEntity<Map<String, String>> submitFeedback(@RequestBody FeedbackRequest req) {
        if (req == null || isBlank(req.subject()) || isBlank(req.message())
                || req.subject().length() > MAX_SUBJECT || req.message().length() > MAX_MESSAGE) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Subject and message are required (max "
                            + MAX_SUBJECT + " / " + MAX_MESSAGE + " characters)"));
        }
        try {
            emailService.sendFeedback(req.subject(), req.message());
            return ResponseEntity.ok(Map.of("message", "Feedback sent"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Failed to send feedback"));
        }
    }

    /**
     * @param subject the subject line of the feedback
     * @param message the body text of the feedback
     */
    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    record FeedbackRequest(String subject, String message) {}
}
