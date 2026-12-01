package ch.zhaw.it.pm3.occupi.health;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.model.BuildingInfo;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.model.RoomEquipment;
import ch.zhaw.it.pm3.occupi.model.RoomState;
import ch.zhaw.it.pm3.occupi.model.RoomType;
import ch.zhaw.it.pm3.occupi.persistence.DatabaseConnectionProbe;
import ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadinessServiceMoreTest {

    @Mock private BuildingStorageAPI buildingStorageAPI;
    @Mock private ReservationAPI reservationAPI;
    @Mock private SensorAPI sensorAPI;
    @Mock private BuildingController buildingController;
    @Mock private DatabaseConnectionProbe databaseConnectionProbe;

    private ReadinessService service;

    @BeforeEach
    void setUp() {
        service = new ReadinessService(buildingStorageAPI, reservationAPI, sensorAPI,
                buildingController, databaseConnectionProbe);
    }

    @Test
    void buildingStorageNull_marksDown() {
        when(buildingStorageAPI.getBuildings()).thenReturn(null);
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(databaseConnectionProbe.status()).thenReturn(databaseStatus("UP"));
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> report = service.buildReadinessReport();

        assertThat(check(report, "buildingStorage").get("status")).isEqualTo("DOWN");
        assertThat(report.get("status")).isEqualTo("DOWN");
    }

    @Test
    void buildingStorageEmpty_marksDown() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of());
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(databaseConnectionProbe.status()).thenReturn(databaseStatus("UP"));
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> report = service.buildReadinessReport();

        assertThat(check(report, "buildingStorage").get("status")).isEqualTo("DOWN");
        Map<String, Object> sensorCheck = check(report, "sensorApi");
        assertThat(sensorCheck.get("status")).isEqualTo("DOWN");
    }

    @Test
    void buildingStorageThrows_marksDown() {
        when(buildingStorageAPI.getBuildings()).thenThrow(new RuntimeException("boom"));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(databaseConnectionProbe.status()).thenReturn(databaseStatus("UP"));
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> report = service.buildReadinessReport();

        Map<String, Object> buildingStorage = check(report, "buildingStorage");
        assertThat(buildingStorage.get("status")).isEqualTo("DOWN");
        assertThat(String.valueOf(buildingStorage.get("message"))).contains("boom");
    }

    @Test
    void reservationApiReturnsNull_marksDown() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenReturn(null);
        when(databaseConnectionProbe.status()).thenReturn(databaseStatus("UP"));
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> report = service.buildReadinessReport();

        assertThat(check(report, "reservationApi").get("status")).isEqualTo("DOWN");
    }

    @Test
    void reservationApiThrows_marksDown() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenThrow(new IllegalStateException("offline"));
        when(databaseConnectionProbe.status()).thenReturn(databaseStatus("UP"));
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> report = service.buildReadinessReport();

        Map<String, Object> reservation = check(report, "reservationApi");
        assertThat(reservation.get("status")).isEqualTo("DOWN");
        assertThat(String.valueOf(reservation.get("message"))).contains("offline");
    }

    @Test
    void sensorApiThrows_marksDown() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenThrow(new RuntimeException("sensor down"));
        when(databaseConnectionProbe.status()).thenReturn(databaseStatus("UP"));
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> report = service.buildReadinessReport();

        Map<String, Object> sensor = check(report, "sensorApi");
        assertThat(sensor.get("status")).isEqualTo("DOWN");
        assertThat(String.valueOf(sensor.get("message"))).contains("sensor down");
    }

    @Test
    void updateLoopStartedButNotCompleted_marksUp() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenReturn(java.util.Optional.empty());
        when(buildingController.getLastUpdateStartedAt()).thenReturn(java.time.Instant.now());
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(null);
        when(buildingController.getLastUpdateError()).thenReturn(null);
        when(databaseConnectionProbe.status()).thenReturn(databaseStatus("UP"));

        Map<String, Object> report = service.buildReadinessReport();

        Map<String, Object> updateLoop = check(report, "updateLoop");
        assertThat(updateLoop.get("status")).isEqualTo("UP");
        assertThat(String.valueOf(updateLoop.get("message"))).contains("running");
        assertThat(report.get("status")).isEqualTo("UP");
    }

    @Test
    void updateLoopNeverStarted_marksDown() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenReturn(java.util.Optional.empty());
        when(buildingController.getLastUpdateStartedAt()).thenReturn(null);
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(null);
        when(buildingController.getLastUpdateError()).thenReturn(null);
        when(databaseConnectionProbe.status()).thenReturn(databaseStatus("UP"));

        Map<String, Object> report = service.buildReadinessReport();

        assertThat(check(report, "updateLoop").get("status")).isEqualTo("DOWN");
    }

    @Test
    void databaseConnectedTrue_marksUp() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenReturn(java.util.Optional.empty());
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("connected", true);
        status.put("driver", "PostgreSQL JDBC Driver");
        status.put("mode", "postgresql");
        when(databaseConnectionProbe.status()).thenReturn(status);

        Map<String, Object> report = service.buildReadinessReport();

        assertThat(check(report, "database").get("status")).isEqualTo("UP");
    }

    @Test
    void databaseConnectedFalse_marksDown() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenReturn(java.util.Optional.empty());
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("connected", false);
        status.put("driver", "PostgreSQL JDBC Driver");
        status.put("mode", "postgresql");
        when(databaseConnectionProbe.status()).thenReturn(status);

        Map<String, Object> report = service.buildReadinessReport();

        assertThat(check(report, "database").get("status")).isEqualTo("DOWN");
        assertThat(report.get("status")).isEqualTo("DOWN");
    }

    @Test
    void databaseNoneDriverMockMode_marksNotApplicable() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenReturn(java.util.Optional.empty());
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("driver", "none");
        status.put("mode", "mock");
        when(databaseConnectionProbe.status()).thenReturn(status);

        Map<String, Object> report = service.buildReadinessReport();

        assertThat(check(report, "database").get("status")).isEqualTo("NOT_APPLICABLE");
        assertThat(report.get("status")).isEqualTo("UP");
    }

    @Test
    void databaseUnknownStatus_marksNotApplicable() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(building()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenReturn(java.util.Optional.empty());
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(java.time.Instant.now());
        when(databaseConnectionProbe.status()).thenReturn(new LinkedHashMap<>());

        Map<String, Object> report = service.buildReadinessReport();

        assertThat(check(report, "database").get("status")).isEqualTo("NOT_APPLICABLE");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> check(Map<String, Object> report, String name) {
        Map<String, Object> checks = (Map<String, Object>) report.get("checks");
        return (Map<String, Object>) checks.get(name);
    }

    private static Map<String, Object> databaseStatus(String status) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", status);
        m.put("message", "ok");
        return m;
    }

    private static Building building() {
        Room room = new Room("ZL_06.01", "6.OG", 50, 30, true, RoomState.FREE,
                new RoomEquipment(10, 5, Set.of()), new ArrayList<>(), "", RoomType.CLASS_ROOM);
        BuildingInfo info = new BuildingInfo("ZL", "ZL", "Street", "8004", "Zurich", "IT");
        return new Building(info, new HashSet<>(Set.of("6.OG")), new ArrayList<>(List.of(room)));
    }
}
