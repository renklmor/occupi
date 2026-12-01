package ch.zhaw.it.pm3.occupi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Spring Boot entry point for the Sensor Backend service.
 * Receives sensor data from Raspberry Pi, persists it, and exposes a REST API.
 */
@SpringBootApplication
@EnableScheduling
public class SensorBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(SensorBackendApplication.class, args);
    }
}
