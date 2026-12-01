package ch.zhaw.it.pm3.occupi.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.lang.NonNull;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Filter that intercepts HTTP requests to validate JWT tokens.
 * <p>
 * When possible, the current user role and enabled state are resolved from the
 * database instead of trusting the JWT role claim. This lets role changes and
 * disabled accounts take effect on the next request. SUPER_ADMIN receives both
 * ROLE_SUPER_ADMIN and ROLE_ADMIN so it can access existing admin endpoints.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    /**
     * @param jwtUtil utility used to validate tokens and extract claims
     * @param userRepository repository used to resolve current role and enabled state
     */
    @Autowired
    public JwtAuthFilter(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    /**
     * Compatibility constructor used when no repository is supplied, such as in
     * lightweight tests. In that case the role claim in the JWT is used.
     *
     * @param jwtUtil utility used to validate tokens and extract claims
     */
    public JwtAuthFilter(JwtUtil jwtUtil) {
        this(jwtUtil, null);
    }

    /**
     * Reads the {@code Authorization: Bearer <token>} header, validates the JWT, and
     * populates the {@link org.springframework.security.core.context.SecurityContext}
     * with the authenticated user's principal and authorities.
     * Requests without a valid token pass through unauthenticated.
     *
     * @param req   the incoming HTTP request
     * @param res   the HTTP response
     * @param chain the filter chain to continue processing
     * @throws ServletException if an underlying servlet error occurs
     * @throws IOException      if an I/O error occurs during filtering
     */
    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest req,
                                    @NonNull HttpServletResponse res,
                                    @NonNull FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            if (jwtUtil.isValid(token)) {
                var claims = jwtUtil.extractClaims(token);
                String username = claims.getSubject();
                UserRole role = resolveCurrentRole(username, claims.get("role", String.class));
                if (role != null) {
                    var auth = new UsernamePasswordAuthenticationToken(
                            username, null,
                            authoritiesFor(role)
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        chain.doFilter(req, res);
    }

    private UserRole resolveCurrentRole(String username, String tokenRole) {
        if (userRepository != null) {
            return userRepository.findByUsername(username)
                    .filter(UserEntity::isEnabled)
                    .map(UserEntity::getRole)
                    .orElse(null);
        }
        if (tokenRole == null) {
            return null;
        }
        try {
            return UserRole.valueOf(tokenRole);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private List<SimpleGrantedAuthority> authoritiesFor(UserRole role) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
        if (role.hasAdminPrivileges() && role != UserRole.ADMIN) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        return authorities;
    }
}
