package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.health.ReadinessService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller that exposes liveness and readiness health endpoints.
 */
@RestController
public class HealthController {
    private final ReadinessService readinessService;

    /**
     * @param readinessService service that builds the detailed readiness report
     */
    public HealthController(ReadinessService readinessService) {
        this.readinessService = readinessService;
    }

    /**
     * Simple liveness check that always returns {@code {"status":"UP"}} when the
     * application is running.
     *
     * @return a map with a single {@code status} key set to {@code "UP"}
     */
    @GetMapping({"/api/health", "/api/v1/health"})
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    /**
     * Readiness check that verifies all subsystems (building storage, reservation API,
     * sensor API, update loop, and database).
     *
     * @return {@code 200 OK} when all checks pass; {@code 503 Service Unavailable} otherwise,
     *         with the full report as the response body
     */
    @GetMapping({"/api/health/ready", "/api/v1/health/ready"})
    public ResponseEntity<Map<String, Object>> readiness() {
        Map<String, Object> report = readinessService.buildReadinessReport();
        String status = String.valueOf(report.getOrDefault("status", "DOWN"));
        HttpStatus httpStatus = "UP".equals(status) ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(httpStatus).body(report);
    }
}

