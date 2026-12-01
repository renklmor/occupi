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
import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadinessServiceTest {

    @Mock
    private BuildingStorageAPI buildingStorageAPI;

    @Mock
    private ReservationAPI reservationAPI;

    @Mock
    private SensorAPI sensorAPI;

    @Mock
    private BuildingController buildingController;

    @Mock
    private DatabaseConnectionProbe databaseConnectionProbe;

    private ReadinessService readinessService;

    @BeforeEach
    void setUp() {
        readinessService = new ReadinessService(
                buildingStorageAPI,
                reservationAPI,
                sensorAPI,
                buildingController,
                databaseConnectionProbe
        );
    }

    @Test
    void buildReadinessReportReturnsUpWhenDependenciesAreHealthy() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(createBuilding()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy("ZL_06.01")).thenReturn(Optional.of(new RoomOccupancy("ZL_06.01", 5)));
        when(buildingController.getRefreshPeriodSeconds()).thenReturn(30);
        when(buildingController.getLastUpdateStartedAt()).thenReturn(Instant.parse("2026-04-07T10:00:00Z"));
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(Instant.parse("2026-04-07T10:00:01Z"));
        when(buildingController.getLastUpdateError()).thenReturn(null);
        when(databaseConnectionProbe.status()).thenReturn(notApplicableDatabaseStatus());

        Map<String, Object> report = readinessService.buildReadinessReport();
        Map<String, Object> checks = checks(report);
        Map<String, Object> updateLoop = check(checks, "updateLoop");
        Map<String, Object> database = check(checks, "database");

        assertEquals("UP", report.get("status"));
        assertNotNull(report.get("checkedAt"));
        assertEquals("UP", updateLoop.get("status"));
        assertEquals("NOT_APPLICABLE", database.get("status"));
    }

    @Test
    void buildReadinessReportReturnsDownWhenUpdateLoopHasError() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(createBuilding()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy("ZL_06.01")).thenReturn(Optional.of(new RoomOccupancy("ZL_06.01", 5)));
        when(buildingController.getRefreshPeriodSeconds()).thenReturn(30);
        when(buildingController.getLastUpdateStartedAt()).thenReturn(Instant.parse("2026-04-07T10:00:00Z"));
        when(buildingController.getLastUpdateSucceededAt()).thenReturn(Instant.parse("2026-04-07T10:00:01Z"));
        when(buildingController.getLastUpdateError()).thenReturn("IllegalStateException: update failed");
        when(databaseConnectionProbe.status()).thenReturn(notApplicableDatabaseStatus());

        Map<String, Object> report = readinessService.buildReadinessReport();
        Map<String, Object> checks = checks(report);
        Map<String, Object> updateLoop = check(checks, "updateLoop");

        assertEquals("DOWN", report.get("status"));
        assertEquals("DOWN", updateLoop.get("status"));
        assertTrue(String.valueOf(updateLoop.get("message")).contains("error"));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> checks(Map<String, Object> report) {
        return (Map<String, Object>) report.get("checks");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> check(Map<String, Object> checks, String checkName) {
        return (Map<String, Object>) checks.get(checkName);
    }

    private Map<String, Object> notApplicableDatabaseStatus() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "NOT_APPLICABLE");
        result.put("message", "No runtime DataSource bean found in the current profile.");
        result.put("applicable", false);
        result.put("mode", "mock");
        result.put("configuredUrl", "not-configured");
        result.put("driver", "none");
        return result;
    }

    private Building createBuilding() {
        Room room = new Room(
                "ZL_06.01",
                "6.OG",
                50,
                30,
                true,
                RoomState.FREE,
                new RoomEquipment(10, 5, Set.of()),
                new ArrayList<>(),
                "",
                RoomType.CLASS_ROOM
        );

        BuildingInfo buildingInfo = new BuildingInfo(
                "ZL",
                "ZL (Lagerstrasse)",
                "Lagerstrasse 41",
                "8004",
                "Zurich",
                "IT"
        );

        return new Building(
                buildingInfo,
                new HashSet<>(Set.of("6.OG")),
                new ArrayList<>(List.of(room))
        );
    }
}
