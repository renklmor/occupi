package ch.zhaw.it.pm3.occupi.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Validates a static bearer token on every request.
 * <p>
 * Expects the header: {@code Authorization: Bearer <token>}.
 * If the token matches, the request is authenticated. Otherwise the request
 * is left unauthenticated and Spring Security will return 401.
 */
public class TokenAuthFilter extends OncePerRequestFilter {

    private final String expectedToken;

    /**
     * @param expectedToken the static bearer token that grants access
     */
    public TokenAuthFilter(String expectedToken) {
        this.expectedToken = expectedToken;
    }

    /**
     * Checks the {@code Authorization} header and authenticates the request if the token matches.
     * Unauthenticated requests are passed through; Spring Security will reject them at the
     * authorization layer.
     *
     * @param request  the incoming HTTP request
     * @param response the HTTP response
     * @param chain    the remaining filter chain
     * @throws ServletException if a servlet error occurs
     * @throws IOException      if an I/O error occurs
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.equals("Bearer " + expectedToken)) {
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken("sensor-client", null, List.of());
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        chain.doFilter(request, response);
    }
}
