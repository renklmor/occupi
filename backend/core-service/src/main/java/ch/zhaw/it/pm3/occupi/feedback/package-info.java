/**
 * User feedback feature for the Occupi application.
 * <p>
 * Exposes a REST endpoint that accepts free-text feedback and forwards it
 * to the configured support address via SMTP.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.feedback.FeedbackController} – {@code POST /api/feedback}
 *       endpoint; accepts a subject and message body</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.feedback.EmailService} – sends outbound email via
 *       Spring's {@code JavaMailSender}, configured through {@code spring.mail.*} properties</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.feedback;
