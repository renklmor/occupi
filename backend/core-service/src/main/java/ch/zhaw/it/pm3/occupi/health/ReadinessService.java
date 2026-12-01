package ch.zhaw.it.pm3.occupi.health;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.persistence.DatabaseConnectionProbe;
import ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI;
import ch.zhaw.it.pm3.occupi.reservation.api.RoomReservation;
import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Aggregates health checks for all major service dependencies and produces a
 * structured readiness report that can be exposed via the readiness endpoint.
 * <p>
 * The report covers: building storage, reservation API, sensor API, the background
 * update loop, and the database connection. The overall status is {@code DOWN} if
 * any individual check reports {@code DOWN}.
 */
@Service
public class ReadinessService {
    static final String STATUS_UP = "UP";
    static final String STATUS_DOWN = "DOWN";
    static final String STATUS_NOT_APPLICABLE = "NOT_APPLICABLE";
    private static final String KEY_STATUS = "status";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_ERROR = "error";

    private final BuildingStorageAPI buildingStorageAPI;
    private final ReservationAPI reservationAPI;
    private final SensorAPI sensorAPI;
    private final BuildingController buildingController;
    private final DatabaseConnectionProbe databaseConnectionProbe;

    /**
     * Creates a new {@code ReadinessService} with all required dependencies.
     *
     * @param buildingStorageAPI     API used to load buildings and rooms
     * @param reservationAPI         API used to retrieve room reservations
     * @param sensorAPI              API used to read room occupancy from sensors
     * @param buildingController     controller that runs the background update loop
     * @param databaseConnectionProbe probe that checks the database connection status
     */
    public ReadinessService(
            BuildingStorageAPI buildingStorageAPI,
            ReservationAPI reservationAPI,
            SensorAPI sensorAPI,
            BuildingController buildingController,
            DatabaseConnectionProbe databaseConnectionProbe) {
        this.buildingStorageAPI = buildingStorageAPI;
        this.reservationAPI = reservationAPI;
        this.sensorAPI = sensorAPI;
        this.buildingController = buildingController;
        this.databaseConnectionProbe = databaseConnectionProbe;
    }

    /**
     * Runs all readiness checks and assembles the result into a structured map.
     * <p>
     * The returned map contains:
     * <ul>
     *   <li>{@code status} – overall status ({@code UP} or {@code DOWN})</li>
     *   <li>{@code checkedAt} – timestamp of the check</li>
     *   <li>{@code checks} – individual check results keyed by check ID</li>
     * </ul>
     *
     * @return an ordered map with the aggregated readiness report
     */
    public Map<String, Object> buildReadinessReport() {
        List<CheckOutcome> outcomes = new ArrayList<>();
        LinkedHashMap<String, Object> checks = new LinkedHashMap<>();

        BuildingStorageCheck buildingStorageCheck = checkBuildingStorage();
        addCheck("buildingStorage", buildingStorageCheck.outcome(), checks, outcomes);
        addCheck("reservationApi", checkReservationApi(), checks, outcomes);
        addCheck("sensorApi", checkSensorApi(buildingStorageCheck.buildings()), checks, outcomes);
        addCheck("updateLoop", checkUpdateLoop(), checks, outcomes);
        addCheck("database", checkDatabase(), checks, outcomes);

        LinkedHashMap<String, Object> report = new LinkedHashMap<>();
        report.put(KEY_STATUS, overallStatus(outcomes));
        report.put("checkedAt", Instant.now());
        report.put("checks", checks);
        return report;
    }

    private void addCheck(
            String checkId,
            CheckOutcome outcome,
            Map<String, Object> checks,
            Collection<CheckOutcome> outcomes) {
        checks.put(checkId, toMap(outcome));
        outcomes.add(outcome);
    }

    private BuildingStorageCheck checkBuildingStorage() {
        LinkedHashMap<String, Object> details = baseDetails(buildingStorageAPI);

        try {
            List<Building> buildings = buildingStorageAPI.getBuildings();
            if (buildings == null) {
                details.put("buildingCount", null);
                details.put("roomCount", null);
                return new BuildingStorageCheck(
                        down("Building storage returned null.", details),
                        List.of()
                );
            }

            details.put("buildingCount", buildings.size());
            details.put("roomCount", buildings.stream()
                    .map(Building::rooms)
                    .mapToInt(List::size)
                    .sum());

            if (buildings.isEmpty()) {
                return new BuildingStorageCheck(
                        down("Building storage returned no buildings.", details),
                        buildings
                );
            }

            return new BuildingStorageCheck(
                    up("Building storage loaded building data successfully.", details),
                    buildings
            );
        } catch (Exception exception) {
            details.put(KEY_ERROR, exception.getMessage());
            return new BuildingStorageCheck(
                    down("Building storage check failed: " + exception.getMessage(), details),
                    List.of()
            );
        }
    }

    private CheckOutcome checkReservationApi() {
        LinkedHashMap<String, Object> details = baseDetails(reservationAPI);

        try {
            List<RoomReservation> reservations = reservationAPI.getReservations();
            if (reservations == null) {
                details.put("reservationCount", null);
                return down("Reservation API returned null.", details);
            }

            details.put("reservationCount", reservations.size());
            return up("Reservation API responded successfully.", details);
        } catch (Exception exception) {
            details.put(KEY_ERROR, exception.getMessage());
            return down("Reservation API check failed: " + exception.getMessage(), details);
        }
    }

    private CheckOutcome checkSensorApi(List<Building> buildings) {
        LinkedHashMap<String, Object> details = baseDetails(sensorAPI);
        String sampleRoomId = findSampleRoomId(buildings);
        details.put("sampleRoomId", sampleRoomId);

        if (sampleRoomId == null) {
            return down("No sample room is available to probe the sensor API.", details);
        }

        try {
            Optional<RoomOccupancy> occupancy = sensorAPI.getOccupancy(sampleRoomId);
            details.put("readingPresent", occupancy.isPresent());
            return up("Sensor API responded successfully for the sample room.", details);
        } catch (Exception exception) {
            details.put(KEY_ERROR, exception.getMessage());
            return down("Sensor API check failed: " + exception.getMessage(), details);
        }
    }

    private CheckOutcome checkUpdateLoop() {
        LinkedHashMap<String, Object> details = new LinkedHashMap<>();
        details.put("refreshPeriodSeconds", buildingController.getRefreshPeriodSeconds());
        details.put("lastUpdateStartedAt", buildingController.getLastUpdateStartedAt());
        details.put("lastUpdateSucceededAt", buildingController.getLastUpdateSucceededAt());
        details.put("lastUpdateError", buildingController.getLastUpdateError());

        if (buildingController.getLastUpdateError() != null) {
            return down("The background update loop reported an error.", details);
        }

        if (buildingController.getLastUpdateSucceededAt() != null) {
            return up("The background update loop has completed successfully.", details);
        }

        if (buildingController.getLastUpdateStartedAt() != null) {
            return up("The background update loop is currently running.", details);
        }

        return down("The background update loop has not started yet.", details);
    }

    private CheckOutcome checkDatabase() {
        LinkedHashMap<String, Object> status = new LinkedHashMap<>(databaseConnectionProbe.status());
        String checkStatus = resolveDatabaseStatus(status);
        String message = String.valueOf(status.getOrDefault(KEY_MESSAGE, "No database status available."));

        status.remove(KEY_STATUS);
        status.remove(KEY_MESSAGE);

        return new CheckOutcome(checkStatus, message, status);
    }

    private String resolveDatabaseStatus(Map<String, Object> status) {
        Object explicitStatus = status.get(KEY_STATUS);
        if (explicitStatus != null) {
            return String.valueOf(explicitStatus);
        }

        Object connected = status.get("connected");
        Object driver = status.get("driver");
        Object mode = status.get("mode");
        if ("none".equals(driver) && "mock".equalsIgnoreCase(String.valueOf(mode))) {
            return STATUS_NOT_APPLICABLE;
        }
        if (connected instanceof Boolean) {
            return Boolean.TRUE.equals(connected) ? STATUS_UP : STATUS_DOWN;
        }
        return STATUS_NOT_APPLICABLE;
    }

    private LinkedHashMap<String, Object> baseDetails(Object dependency) {
        LinkedHashMap<String, Object> details = new LinkedHashMap<>();
        details.put("implementation", dependency.getClass().getSimpleName());
        return details;
    }

    private String overallStatus(Collection<CheckOutcome> outcomes) {
        boolean hasDown = outcomes.stream().anyMatch(outcome -> STATUS_DOWN.equals(outcome.status()));
        return hasDown ? STATUS_DOWN : STATUS_UP;
    }

    private Map<String, Object> toMap(CheckOutcome outcome) {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        map.put(KEY_STATUS, outcome.status());
        map.put(KEY_MESSAGE, outcome.message());
        map.put("details", outcome.details());
        return map;
    }

    private String findSampleRoomId(List<Building> buildings) {
        return buildings.stream()
                .map(Building::rooms)
                .flatMap(List::stream)
                .map(Room::getName)
                .findFirst()
                .orElse(null);
    }

    private CheckOutcome up(String message, Map<String, Object> details) {
        return new CheckOutcome(STATUS_UP, message, details);
    }

    private CheckOutcome down(String message, Map<String, Object> details) {
        return new CheckOutcome(STATUS_DOWN, message, details);
    }

    private record BuildingStorageCheck(CheckOutcome outcome, List<Building> buildings) { }

    private record CheckOutcome(String status, String message, Map<String, Object> details) { }
}
