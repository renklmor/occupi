package ch.zhaw.it.pm3.occupi.config;

import ch.zhaw.it.pm3.occupi.auth.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configures Spring Security for the Occupi application.
 * <p>
 * Sets up a stateless JWT-based security filter chain: public health and auth
 * endpoints are permit-all, admin endpoints require the ADMIN role, all other
 * {@code /api/**} routes require authentication, and everything else (static
 * frontend assets) is permit-all.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    /**
     * @param jwtAuthFilter the JWT filter to add before the default username/password filter
     */
    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    /**
     * Builds the security filter chain with CSRF disabled, stateless sessions,
     * request-level authorization rules, and the JWT filter.
     *
     * @param http the {@link HttpSecurity} to configure
     * @return the configured {@link SecurityFilterChain}
     * @throws Exception if the configuration fails
     */
    @Bean
    @SuppressWarnings("java:S4502")
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // CSRF protection is intentionally disabled: this is a stateless REST API
        // authenticated via Bearer JWTs (see JwtAuthFilter). No browser session or
        // cookie auth is in use, so CSRF tokens are not applicable.
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/**",
                                "/api/v1/auth/**",
                                "/api/health",
                                "/api/health/**",
                                "/api/v1/health",
                                "/api/v1/health/**",
                                "/api/v1/system-status",
                                "/actuator/health/**",
                                "/actuator/prometheus"
                        ).permitAll()
                        .requestMatchers("/api/admin/**", "/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        .requestMatchers("/api/feedback", "/api/v1/feedback").authenticated()
                        // The guest account needs no password, so it must not change shared data.
                        .requestMatchers("/api/**").hasAnyRole("USER", "ADMIN")
                        .anyRequest().permitAll()
                )
                .addFilterBefore(jwtAuthFilter,
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
