package ch.zhaw.it.pm3.occupi.auth;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static final String SECRET =
            "test-secret-key-that-is-long-enough-for-hmac-sha256-requirement";

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3_600_000L); // 1 hour
    }

    @Test
    void generateToken_containsCorrectSubject() {
        String token = jwtUtil.generateToken("alice", UserRole.USER);
        Claims claims = jwtUtil.extractClaims(token);
        assertThat(claims.getSubject()).isEqualTo("alice");
    }

    @Test
    void generateToken_containsRole() {
        String token = jwtUtil.generateToken("alice", UserRole.ADMIN);
        Claims claims = jwtUtil.extractClaims(token);
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
    }

    @Test
    void isValid_freshToken_returnsTrue() {
        String token = jwtUtil.generateToken("bob", UserRole.USER);
        assertThat(jwtUtil.isValid(token)).isTrue();
    }

    @Test
    void isValid_tamperedToken_returnsFalse() {
        String token = jwtUtil.generateToken("bob", UserRole.USER);
        String tampered = token.substring(0, token.length() - 4) + "xxxx";
        assertThat(jwtUtil.isValid(tampered)).isFalse();
    }

    @Test
    void isValid_expiredToken_returnsFalse() {
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", -1000L); // already expired
        String token = jwtUtil.generateToken("bob", UserRole.USER);
        assertThat(jwtUtil.isValid(token)).isFalse();
    }

    @Test
    void isValid_randomString_returnsFalse() {
        assertThat(jwtUtil.isValid("not.a.jwt")).isFalse();
    }

    @Test
    void extractClaims_invalidToken_throwsException() {
        assertThatThrownBy(() -> jwtUtil.extractClaims("garbage"))
                .isInstanceOf(Exception.class);
    }

    @Test
    void generateToken_guestRole_encodedCorrectly() {
        String token = jwtUtil.generateToken("guest", UserRole.GUEST);
        Claims claims = jwtUtil.extractClaims(token);
        assertThat(claims.get("role", String.class)).isEqualTo("GUEST");
        assertThat(claims.getSubject()).isEqualTo("guest");
    }
}
