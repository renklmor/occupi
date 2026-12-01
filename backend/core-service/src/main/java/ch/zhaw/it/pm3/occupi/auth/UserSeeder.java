package ch.zhaw.it.pm3.occupi.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the built-in user accounts (guest, user, admin) into the database on every
 * startup. Accounts are created if they do not exist yet; existing accounts have their
 * password hash, role, or enabled state updated whenever the configured values have changed.
 * This means rotating a password on the VM takes effect on the next restart.
 * <p>
 * The built-in admin account is promoted to SUPER_ADMIN so the deployment always
 * has at least one active super admin after seeding.
 */
@Component
public class UserSeeder implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(UserSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${GUEST_PASSWORD}")
    private String guestPassword;

    @Value("${USER_PASSWORD}")
    private String userPassword;

    @Value("${ADMIN_PASSWORD}")
    private String adminPassword;

    /**
     * @param userRepository  repository used to persist user accounts
     * @param passwordEncoder BCrypt encoder used to hash passwords before storage
     */
    public UserSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedUser("guest", guestPassword, UserRole.GUEST);
        seedUser("user",  userPassword,  UserRole.USER);
        seedUser("admin", adminPassword, UserRole.SUPER_ADMIN);
    }

    /**
     * Creates the user if they do not exist, or updates their password hash and role
     * if the stored values no longer match the configured account. Built-in accounts
     * are re-enabled on startup to keep the seed identities available.
     */
    private void seedUser(String username, String rawPassword, UserRole role) {
        userRepository.findByUsername(username).ifPresentOrElse(existing -> {
            boolean passwordChanged = !passwordEncoder.matches(rawPassword, existing.getPasswordHash());
            boolean roleChanged = existing.getRole() != role;
            boolean enabledChanged = !existing.isEnabled();
            if (passwordChanged) {
                existing.setPasswordHash(passwordEncoder.encode(rawPassword));
            }
            if (roleChanged) {
                existing.setRole(role);
            }
            if (enabledChanged) {
                existing.setEnabled(true);
            }
            if (passwordChanged || roleChanged || enabledChanged) {
                userRepository.save(existing);
                logger.info("Updated built-in user '{}'", username);
            }
        }, () -> {
            userRepository.save(new UserEntity(username, passwordEncoder.encode(rawPassword), role));
            logger.info("Created user '{}'", username);
        });
    }
}
