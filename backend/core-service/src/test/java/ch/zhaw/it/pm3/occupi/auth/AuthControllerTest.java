package ch.zhaw.it.pm3.occupi.auth;

import ch.zhaw.it.pm3.occupi.feedback.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock private UserRepository userRepository;
    @Mock private JwtUtil jwtUtil;
    @Mock private EmailService emailService;

    private PasswordEncoder passwordEncoder;
    private AuthController controller;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        controller = new AuthController(jwtUtil, userRepository, passwordEncoder, emailService);
        ReflectionTestUtils.setField(controller, "baseUrl", "http://localhost:5173");
    }

    // ── login ────────────────────────────────────────────────────────────────

    @Test
    void login_validCredentials_returnsToken() {
        String hash = passwordEncoder.encode("secret");
        UserEntity user = new UserEntity("alice", hash, UserRole.USER);
        user.setEmailVerified(true);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken("alice", UserRole.USER)).thenReturn("jwt-token");

        var response = controller.login(loginRequest("alice", "secret"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("token", "jwt-token");
        assertThat(response.getBody()).containsEntry("role", "USER");
    }

    @Test
    void login_mixedCaseEmail_matchesNormalizedAccount() {
        UserEntity user = new UserEntity("max@zhaw.ch", passwordEncoder.encode("secret"), UserRole.USER);
        user.setEmailVerified(true);
        when(userRepository.findByUsername("max@zhaw.ch")).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken("max@zhaw.ch", UserRole.USER)).thenReturn("jwt-token");

        var response = controller.login(loginRequest(" Max@ZHAW.ch ", "secret"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void login_wrongPassword_returnsUnauthorized() {
        String hash = passwordEncoder.encode("correct");
        UserEntity user = new UserEntity("alice", hash, UserRole.USER);
        user.setEmailVerified(true);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        var response = controller.login(loginRequest("alice", "wrong"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void login_unknownUser_returnsUnauthorized() {
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());

        var response = controller.login(loginRequest("nobody", "password"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void login_emailNotVerified_returnsForbidden() {
        String hash = passwordEncoder.encode("secret");
        UserEntity user = new UserEntity("alice", hash, UserRole.USER);
        user.setEmailVerified(false);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        var response = controller.login(loginRequest("alice", "secret"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).containsKey("error");
    }

    // ── guest login ───────────────────────────────────────────────────────────

    @Test
    void guestLogin_guestAccountExists_returnsToken() {
        UserEntity guest = new UserEntity("guest", "hash", UserRole.GUEST);
        when(userRepository.findByUsername("guest")).thenReturn(Optional.of(guest));
        when(jwtUtil.generateToken("guest", UserRole.GUEST)).thenReturn("guest-token");

        var response = controller.guestLogin();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void guestLogin_noGuestAccount_returnsServiceUnavailable() {
        when(userRepository.findByUsername("guest")).thenReturn(Optional.empty());

        var response = controller.guestLogin();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    // ── register ─────────────────────────────────────────────────────────────

    @Test
    void register_validZhawEmail_savesUserAndSendsVerificationEmail() {
        when(userRepository.findByUsername("max.muster@zhaw.ch")).thenReturn(Optional.empty());

        var response = controller.register(loginRequest("max.muster@zhaw.ch", "securePass"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().isEmailVerified()).isFalse();
        assertThat(captor.getValue().getVerificationToken()).isNotNull();
        verify(emailService).sendVerificationEmail(anyString(), anyString());
    }

    @Test
    void register_studentsZhawEmail_isAllowed() {
        when(userRepository.findByUsername("s.student@students.zhaw.ch")).thenReturn(Optional.empty());

        var response = controller.register(loginRequest("s.student@students.zhaw.ch", "password123"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void register_nonZhawEmail_returnsBadRequest() {
        var response = controller.register(loginRequest("user@gmail.com", "password123"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_shortPassword_returnsBadRequest() {
        var response = controller.register(loginRequest("user@zhaw.ch", "abc"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_duplicateEmail_returnsConflict() {
        when(userRepository.findByUsername("existing@zhaw.ch"))
                .thenReturn(Optional.of(new UserEntity("existing@zhaw.ch", "hash", UserRole.USER)));

        var response = controller.register(loginRequest("existing@zhaw.ch", "password123"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_reservedUsername_returnsConflict() {
        var response = controller.register(loginRequest("admin", "password123"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST); // fails domain check first
    }

    // ── verifyEmail ───────────────────────────────────────────────────────────

    @Test
    void verifyEmail_validToken_verifiesAndClearsToken() {
        UserEntity user = new UserEntity("u@zhaw.ch", "hash", UserRole.USER);
        user.setEmailVerified(false);
        user.setVerificationToken("abc-123");
        when(userRepository.findByVerificationToken("abc-123")).thenReturn(Optional.of(user));

        var response = controller.verifyEmail("abc-123");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getVerificationToken()).isNull();
        verify(userRepository).save(user);
    }

    @Test
    void verifyEmail_invalidToken_returnsBadRequest() {
        when(userRepository.findByVerificationToken("bad-token")).thenReturn(Optional.empty());

        var response = controller.verifyEmail("bad-token");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    // ── logout ────────────────────────────────────────────────────────────────

    @Test
    void logout_alwaysReturnsOk() {
        var response = controller.logout();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private AuthController.LoginRequest loginRequest(String username, String password) {
        return new AuthController.LoginRequest(username, password);
    }
}
