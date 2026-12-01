package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.health.ReadinessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthControllerTest {

    @Mock
    private ReadinessService readinessService;

    private HealthController healthController;

    @BeforeEach
    void setUp() {
        healthController = new HealthController(readinessService);
    }

    @Test
    void healthReturnsSimpleUpPayload() {
        assertEquals(Map.of("status", "UP"), healthController.health());
    }

    @Test
    void readinessReturnsOkWhenReportIsUp() {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("status", "UP");

        when(readinessService.buildReadinessReport()).thenReturn(report);

        ResponseEntity<Map<String, Object>> response = healthController.readiness();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(report, response.getBody());
    }

    @Test
    void readinessReturnsServiceUnavailableWhenReportIsDown() {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("status", "DOWN");

        when(readinessService.buildReadinessReport()).thenReturn(report);

        ResponseEntity<Map<String, Object>> response = healthController.readiness();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertSame(report, response.getBody());
    }
}
