package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.model.SystemStatusResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SystemStatusControllerTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void getSystemStatus_fileMissing_returnsDefaultResponse(@TempDir Path tempDir) {
        SystemStatusController controller = new SystemStatusController(mapper,
                tempDir.resolve("does-not-exist.json").toString(),
                tempDir.resolve("scheduled.json").toString());

        SystemStatusResponse response = controller.getSystemStatus();

        assertThat(response.isMaintenanceEnabled()).isFalse();
        assertThat(response.getMessage()).isEmpty();
        assertThat(response.getSeverity()).isEqualTo("INFO");
        assertThat(response.getEventVisibleMonths()).isEqualTo(3);
    }

    @Test
    void getSystemStatus_readsExistingFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("maintenance.json");
        Files.writeString(file, """
                {"maintenanceEnabled":true,"message":"Down","severity":"WARNING"}""");
        SystemStatusController controller = new SystemStatusController(mapper, file.toString(),
                tempDir.resolve("scheduled.json").toString());

        SystemStatusResponse response = controller.getSystemStatus();

        assertThat(response.isMaintenanceEnabled()).isTrue();
        assertThat(response.getMessage()).isEqualTo("Down");
        assertThat(response.getSeverity()).isEqualTo("WARNING");
        assertThat(response.getEventVisibleMonths()).isEqualTo(3);
    }

    @Test
    void getSystemStatus_readsVisibleMonthsFromExistingFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("maintenance.json");
        Files.writeString(file, """
                {"maintenanceEnabled":true,"message":"Down","severity":"WARNING","eventVisibleMonths":6}""");
        SystemStatusController controller = new SystemStatusController(mapper, file.toString(),
                tempDir.resolve("scheduled.json").toString());

        SystemStatusResponse response = controller.getSystemStatus();

        assertThat(response.getEventVisibleMonths()).isEqualTo(6);
    }

    @Test
    void getSystemStatus_invalidContent_returnsDefaultResponse(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("maintenance.json");
        Files.writeString(file, "this is not json");
        SystemStatusController controller = new SystemStatusController(mapper, file.toString(),
                tempDir.resolve("scheduled.json").toString());

        SystemStatusResponse response = controller.getSystemStatus();

        assertThat(response.isMaintenanceEnabled()).isFalse();
        assertThat(response.getSeverity()).isEqualTo("INFO");
        assertThat(response.getEventVisibleMonths()).isEqualTo(3);
    }

    @Test
    void updateSystemStatus_writesFileAndReturnsRequest(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("nested").resolve("maintenance.json");
        SystemStatusController controller = new SystemStatusController(mapper, file.toString(),
                tempDir.resolve("scheduled.json").toString());
        SystemStatusResponse request = new SystemStatusResponse(true, "Outage", "ERROR");

        SystemStatusResponse response = controller.updateSystemStatus(request);

        assertThat(response).isSameAs(request);
        assertThat(Files.exists(file)).isTrue();
        SystemStatusResponse roundTrip = mapper.readValue(Files.readString(file), SystemStatusResponse.class);
        assertThat(roundTrip.isMaintenanceEnabled()).isTrue();
        assertThat(roundTrip.getMessage()).isEqualTo("Outage");
        assertThat(roundTrip.getSeverity()).isEqualTo("ERROR");
        assertThat(roundTrip.getEventVisibleMonths()).isEqualTo(3);
    }

    @Test
    void updateSystemStatus_rejectsVisibleMonthsBelowRange(@TempDir Path tempDir) {
        SystemStatusController controller = new SystemStatusController(mapper,
                tempDir.resolve("maintenance.json").toString(),
                tempDir.resolve("scheduled.json").toString());
        SystemStatusResponse request = new SystemStatusResponse(true, "Outage", "ERROR", 0);

        assertThatThrownBy(() -> controller.updateSystemStatus(request))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void updateSystemStatus_rejectsVisibleMonthsAboveRange(@TempDir Path tempDir) {
        SystemStatusController controller = new SystemStatusController(mapper,
                tempDir.resolve("maintenance.json").toString(),
                tempDir.resolve("scheduled.json").toString());
        SystemStatusResponse request = new SystemStatusResponse(true, "Outage", "ERROR", 13);

        assertThatThrownBy(() -> controller.updateSystemStatus(request))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
