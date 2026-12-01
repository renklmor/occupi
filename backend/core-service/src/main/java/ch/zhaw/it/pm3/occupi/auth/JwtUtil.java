package ch.zhaw.it.pm3.occupi.auth;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Utility component for creating and validating HMAC-signed JWT tokens.
 * The secret and expiration are injected from application properties
 * ({@code jwt.secret} and {@code jwt.expiration-ms}).
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    /**
     * Builds the HMAC secret key from the configured secret string.
     *
     * @return the {@link SecretKey} used for signing and verification
     */
    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Generates a signed JWT for the given user.
     *
     * @param username the subject claim (username)
     * @param role     the user's role, stored as a custom {@code role} claim
     * @return compact serialized JWT string
     */
    public String generateToken(String username, UserRole role) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role.name())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(key())
                .compact();
    }

    /**
     * Parses and verifies a JWT, returning its claims payload.
     *
     * @param token the compact JWT string to parse
     * @return the verified {@link Claims}
     * @throws io.jsonwebtoken.JwtException if the token is invalid or expired
     */
    public Claims extractClaims(String token) {
        return Jwts.parser().verifyWith(key()).build()
                .parseSignedClaims(token).getPayload();
    }

    /**
     * Checks whether the given token is syntactically and cryptographically valid.
     *
     * @param token the compact JWT string to validate
     * @return {@code true} if the token is valid and not expired; {@code false} otherwise
     */
    public boolean isValid(String token) {
        try { extractClaims(token); return true; }
        catch (Exception e) { return false; }
    }
}