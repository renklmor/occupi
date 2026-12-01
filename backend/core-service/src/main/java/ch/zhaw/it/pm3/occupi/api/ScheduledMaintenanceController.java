package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.model.ScheduledMaintenance;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * REST controller for managing scheduled maintenance windows.
 * All endpoints require ADMIN role.
 *
 * Scheduled windows are persisted to a JSON file (same storage strategy
 * as the manual maintenance status). Expired windows are pruned on each
 * listing so the file stays tidy.
 */
@RestController
@RequestMapping("/api/v1/admin/system-status/scheduled")
@PreAuthorize("hasRole('ADMIN')")
public class ScheduledMaintenanceController {

    private final ObjectMapper objectMapper;
    private final Path filePath;

    public ScheduledMaintenanceController(SystemStatusController systemStatusController) {
        this.objectMapper = systemStatusController.getObjectMapper();
        this.filePath = systemStatusController.getScheduledFilePath();
    }

    /** Returns all non-expired scheduled windows (also prunes the file). */
    @GetMapping
    public List<ScheduledMaintenance> getScheduled() throws Exception {
        List<ScheduledMaintenance> list = readAll();
        List<ScheduledMaintenance> current = list.stream()
                .filter(s -> !s.isExpired())
                .toList();
        if (current.size() < list.size()) {
            // Persist pruned list
            writeAll(current);
        }
        return current;
    }

    /** Creates a new scheduled window. */
    @PostMapping
    public ResponseEntity<ScheduledMaintenance> createScheduled(
            @RequestBody ScheduledMaintenance request) throws Exception {
        // Always assign a fresh UUID on creation
        ScheduledMaintenance entry = new ScheduledMaintenance(
                request.getMessage(),
                request.getSeverity(),
                request.getStartTime(),
                request.getEndTime()
        );
        List<ScheduledMaintenance> list = new ArrayList<>(readAll());
        list.add(entry);
        writeAll(list);
        return ResponseEntity.ok(entry);
    }

    /** Deletes a scheduled window by ID. Returns 404 if not found. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteScheduled(@PathVariable String id) throws Exception {
        List<ScheduledMaintenance> list = readAll();
        boolean removed = list.removeIf(s -> id.equals(s.getId()));
        if (!removed) {
            return ResponseEntity.notFound().build();
        }
        writeAll(list);
        return ResponseEntity.noContent().build();
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private List<ScheduledMaintenance> readAll() {
        try {
            if (!Files.exists(filePath)) {
                return new ArrayList<>();
            }
            String content = Files.readString(filePath);
            return new ArrayList<>(objectMapper.readValue(content,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, ScheduledMaintenance.class)));
        } catch (Exception e) {
            System.err.println("Error reading scheduled maintenance: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    private void writeAll(List<ScheduledMaintenance> list) throws Exception {
        Files.createDirectories(filePath.getParent());
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(filePath.toFile(), list);
    }
}
