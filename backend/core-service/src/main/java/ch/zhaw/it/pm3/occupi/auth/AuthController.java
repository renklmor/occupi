package ch.zhaw.it.pm3.occupi.auth;

import ch.zhaw.it.pm3.occupi.feedback.EmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * REST controller for authentication.
 * <p>
 * Provides login, logout, registration, and email verification endpoints
 * backed by the {@code users} database table.
 * Registered users must use a {@code @zhaw.ch} email address and confirm it
 * before they can log in.
 */
@RestController
@RequestMapping({"/api/auth", "/api/v1/auth"})
public class AuthController {

    private static final String ERROR_KEY = "error";
    private static final String MESSAGE_KEY = "message";

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.base-url:http://localhost:5173}")
    private String baseUrl;

    public AuthController(JwtUtil jwtUtil,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          EmailService emailService) {
        this.jwtUtil          = jwtUtil;
        this.userRepository   = userRepository;
        this.passwordEncoder  = passwordEncoder;
        this.emailService     = emailService;
    }

    /**
     * Authenticates a user and returns a JWT token on success.
     * Registered (non-system) users must have verified their email first.
     * Disabled users remain in the database for traceability but cannot receive
     * a new token.
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody LoginRequest req) {
        if (req.username() == null || req.password() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(ERROR_KEY, "Invalid credentials"));
        }
        return userRepository.findByUsername(req.username().toLowerCase().trim())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .<ResponseEntity<Map<String, String>>>map(u -> {
                    if (!u.isEnabled()) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body(Map.of(ERROR_KEY, "Account is disabled"));
                    }
                    if (!u.isEmailVerified()) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body(Map.of(ERROR_KEY, "Please verify your email address before logging in"));
                    }
                    return ResponseEntity.ok(Map.of(
                            "token",    jwtUtil.generateToken(u.getUsername(), u.getRole()),
                            "username", u.getUsername(),
                            "role",     u.getRole().name()
                    ));
                })
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of(ERROR_KEY, "Invalid credentials")));
    }

    /**
     * Logs in as the guest account without requiring a password.
     * The built-in guest account can also be disabled through administration.
     */
    @PostMapping("/guest")
    public ResponseEntity<Map<String, String>> guestLogin() {
        return userRepository.findByUsername("guest")
                .map(u -> {
                    if (!u.isEnabled()) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body(Map.of(ERROR_KEY, "Guest account is disabled"));
                    }
                    return ResponseEntity.ok(Map.of(
                            "token",    jwtUtil.generateToken(u.getUsername(), u.getRole()),
                            "username", u.getUsername(),
                            "role",     u.getRole().name()
                    ));
                })
                .orElse(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body(Map.of(ERROR_KEY, "Guest account not available")));
    }

    /**
     * Registers a new user account. The username must be a {@code @zhaw.ch} email address.
     * A verification email is sent; the account cannot be used until the email is confirmed.
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@RequestBody LoginRequest req) {
        if (req.username() == null || req.username().isBlank()
                || req.password() == null || req.password().length() < 6) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR_KEY, "Email required and password must be at least 6 characters"));
        }

        String email = req.username().toLowerCase().trim();

        int at = email.indexOf('@');
        String domain = at > 0 ? email.substring(at + 1) : "";
        if (!domain.equals("zhaw.ch") && !domain.equals("students.zhaw.ch")) {
            return ResponseEntity.badRequest()
                    .body(Map.of(ERROR_KEY, "Only ZHAW email addresses (e.g. @zhaw.ch or @students.zhaw.ch) are allowed"));
        }

        if (Set.of("guest", "user", "admin").contains(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(ERROR_KEY, "Username is not available"));
        }

        if (userRepository.findByUsername(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(ERROR_KEY, "An account with this email already exists"));
        }

        String token = UUID.randomUUID().toString();

        UserEntity newUser = new UserEntity(email, passwordEncoder.encode(req.password()), UserRole.USER);
        newUser.setEmailVerified(false);
        newUser.setVerificationToken(token);
        userRepository.save(newUser);

        String verificationLink = baseUrl + "/verify?token=" + token;
        emailService.sendVerificationEmail(email, verificationLink);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(MESSAGE_KEY, "Registration successful. Please check your email to verify your account."));
    }

    /**
     * Verifies a user's email address via the token sent in the registration email.
     */
    @GetMapping("/verify")
    public ResponseEntity<Map<String, String>> verifyEmail(@RequestParam String token) {
        return userRepository.findByVerificationToken(token)
                .map(u -> {
                    u.setEmailVerified(true);
                    u.setVerificationToken(null);
                    userRepository.save(u);
                    return ResponseEntity.ok(Map.of(MESSAGE_KEY, "Email verified successfully"));
                })
                .orElse(ResponseEntity.badRequest()
                        .body(Map.of(ERROR_KEY, "Invalid or expired verification token")));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        return ResponseEntity.ok(Map.of(MESSAGE_KEY, "Logged out"));
    }

    record LoginRequest(String username, String password) {}
}
