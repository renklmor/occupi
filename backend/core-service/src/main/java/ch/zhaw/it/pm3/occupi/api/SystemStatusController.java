package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.model.ScheduledMaintenance;
import ch.zhaw.it.pm3.occupi.model.SystemStatusResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

/**
 * REST Controller for managing system status and maintenance information.
 *
 * Provides public access to system status (for displaying maintenance banners)
 * and admin-only access to update system status.
 *
 * The maintenance configuration is persisted to a JSON file on the server.
 */
@RestController
public class SystemStatusController {

    private static final Logger log = LoggerFactory.getLogger(SystemStatusController.class);

    private final ObjectMapper objectMapper;
    private final Path filePath;
    private final Path scheduledFilePath;

    public SystemStatusController(
            ObjectMapper objectMapper,
            @Value("${app.maintenance.config-path}") String configPath,
            @Value("${app.maintenance.scheduled-path}") String scheduledPath
    ) {
        this.objectMapper = objectMapper;
        this.filePath = Paths.get(configPath);
        this.scheduledFilePath = Paths.get(scheduledPath);
    }

    /**
     * GET /api/v1/system-status
     *
     * Returns the current system status. Manual maintenance takes precedence.
     * If no manual maintenance is enabled, checks for an active scheduled window.
     */
    @GetMapping("/api/v1/system-status")
    public SystemStatusResponse getSystemStatus() {
        SystemStatusResponse manual = readManualStatus();
        if (manual.isMaintenanceEnabled()) {
            return manual;
        }

        Optional<ScheduledMaintenance> active = readActiveScheduled();
        if (active.isPresent()) {
            ScheduledMaintenance scheduled = active.get();
            SystemStatusResponse response = new SystemStatusResponse(
                    true,
                    scheduled.getMessage(),
                    scheduled.getSeverity(),
                    manual.getEventVisibleMonths()
            );
            response.setScheduledId(scheduled.getId());
            return response;
        }
        return manual;
    }

    /**
     * PUT /api/v1/admin/system-status
     *
     * Updates the manual system status. Restricted to ADMIN role.
     */
    @PutMapping("/api/v1/admin/system-status")
    @PreAuthorize("hasRole('ADMIN')")
    public SystemStatusResponse updateSystemStatus(@RequestBody SystemStatusResponse request) throws Exception {
        validate(request);

        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(filePath.toFile(), request);
        return request;
    }

    // Package-private helpers used by ScheduledMaintenanceController

    Path getScheduledFilePath() {
        return scheduledFilePath;
    }

    ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    private SystemStatusResponse readManualStatus() {
        try {
            if (!Files.exists(filePath)) {
                return defaultStatus();
            }
            String content = Files.readString(filePath);
            return normalize(objectMapper.readValue(content, SystemStatusResponse.class));
        } catch (IOException e) {
            log.error("Error reading system status", e);
            return defaultStatus();
        }
    }

    private Optional<ScheduledMaintenance> readActiveScheduled() {
        try {
            if (!Files.exists(scheduledFilePath)) {
                return Optional.empty();
            }
            String content = Files.readString(scheduledFilePath);
            List<ScheduledMaintenance> list = objectMapper.readValue(content,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, ScheduledMaintenance.class));
            return list.stream().filter(ScheduledMaintenance::isActive).findFirst();
        } catch (IOException e) {
            log.error("Error reading scheduled maintenance", e);
            return Optional.empty();
        }
    }

    private SystemStatusResponse defaultStatus() {
        return new SystemStatusResponse();
    }

    private SystemStatusResponse normalize(SystemStatusResponse response) {
        if (response == null) {
            return defaultStatus();
        }
        if (response.getEventVisibleMonths() < 1) {
            response.setEventVisibleMonths(SystemStatusResponse.DEFAULT_EVENT_VISIBLE_MONTHS);
        }
        return response;
    }

    private void validate(SystemStatusResponse request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "System status payload is required");
        }
        int visibleMonths = request.getEventVisibleMonths();
        if (visibleMonths < 1 || visibleMonths > 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event visible months must be between 1 and 12");
        }
    }
}
