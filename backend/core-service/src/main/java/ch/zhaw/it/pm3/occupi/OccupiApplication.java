package ch.zhaw.it.pm3.occupi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Spring Boot entry point for the Occupi application.
 * Bootstraps the application context and enables scheduled tasks.
 * Enables method-level security for @PreAuthorize annotations.
 */
@SpringBootApplication
@EnableScheduling
@EnableMethodSecurity
public class OccupiApplication {
    public static void main(String[] args) {
        SpringApplication.run(OccupiApplication.class, args);
    }
}