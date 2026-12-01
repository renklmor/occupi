package ch.zhaw.it.pm3.occupi.config;

import ch.zhaw.it.pm3.occupi.auth.TokenAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configures Spring Security for the sensor-backend.
 * <p>
 * When {@code sensor.api.token} is set (prod), every request to {@code /api/**}
 * must carry the header {@code Authorization: Bearer <token>}.
 * When the token is blank (simulation / local), all requests are permitted.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${sensor.api.token:}")
    private String apiToken;

    /**
     * Builds the security filter chain.
     *
     * @param http the {@link HttpSecurity} to configure
     * @return the configured {@link SecurityFilterChain}
     * @throws Exception if the configuration fails
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (apiToken.isBlank()) {
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        } else {
            http
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers("/api/**").authenticated()
                            .anyRequest().permitAll()
                    )
                    .addFilterBefore(new TokenAuthFilter(apiToken),
                            UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }
}
