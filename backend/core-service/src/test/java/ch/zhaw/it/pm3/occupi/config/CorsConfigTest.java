package ch.zhaw.it.pm3.occupi.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import static org.assertj.core.api.Assertions.assertThat;

class CorsConfigTest {

    @Test
    void corsConfigurationSource_appliesAllowedOriginsAndCredentialsForApiPaths() {
        CorsConfig config = new CorsConfig();
        ReflectionTestUtils.setField(config, "allowedOrigins",
                " http://localhost:5173, https://occupi.example.com , ");

        UrlBasedCorsConfigurationSource source =
                (UrlBasedCorsConfigurationSource) config.corsConfigurationSource();
        CorsConfiguration apiConfig = source.getCorsConfigurations().get("/api/**");

        assertThat(apiConfig).isNotNull();
        assertThat(apiConfig.getAllowedOrigins())
                .containsExactly("http://localhost:5173", "https://occupi.example.com");
        assertThat(apiConfig.getAllowedMethods())
                .containsExactlyInAnyOrder("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
        assertThat(apiConfig.getAllowedHeaders()).containsExactly("*");
        assertThat(apiConfig.getAllowCredentials()).isTrue();
    }

    @Test
    void corsConfigurationSource_blankAllowedOriginsFallsBackToLocalAndProductionDomains() {
        CorsConfig config = new CorsConfig();
        ReflectionTestUtils.setField(config, "allowedOrigins", " , ");

        UrlBasedCorsConfigurationSource source =
                (UrlBasedCorsConfigurationSource) config.corsConfigurationSource();
        CorsConfiguration apiConfig = source.getCorsConfigurations().get("/api/**");

        assertThat(apiConfig.getAllowedOrigins())
                .containsExactly("http://localhost:5173", "https://occupi.example.com");
    }
}
