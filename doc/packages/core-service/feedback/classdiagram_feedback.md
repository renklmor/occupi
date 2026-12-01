```mermaid
classDiagram
direction BT

class FeedbackController {
    - EmailService emailService
    + submitFeedback(FeedbackRequest) ResponseEntity~?~
}

class FeedbackRequest {
    <<Record>>
    + subject: String
    + message: String
}

class EmailService {
    - JavaMailSender mailSender
    - String mailAddress
    + sendFeedback(String, String) void
    + sendVerificationEmail(String, String) void
}

FeedbackController --> EmailService
FeedbackController ..> FeedbackRequest
```
