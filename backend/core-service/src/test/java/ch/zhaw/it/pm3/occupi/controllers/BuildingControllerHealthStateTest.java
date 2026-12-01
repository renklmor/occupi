package ch.zhaw.it.pm3.occupi.controllers;

import ch.zhaw.it.pm3.occupi.history.api.HistoryAPI;
import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.model.BuildingInfo;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.model.RoomEquipment;
import ch.zhaw.it.pm3.occupi.model.RoomState;
import ch.zhaw.it.pm3.occupi.model.RoomType;
import ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI;
import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BuildingControllerHealthStateTest {

    @Mock
    private ReservationAPI reservationAPI;

    @Mock
    private SensorAPI sensorAPI;

    @Mock
    private BuildingStorageAPI buildingStorageAPI;

    @Mock
    private HistoryAPI historyAPI;

    private BuildingController controller;

    @AfterEach
    void tearDown() {
        if (controller != null) {
            controller.shutdown();
        }
    }

    @Test
    void performUpdateRecordsSuccessfulTimestamps() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(createBuilding()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenReturn(Optional.of(new RoomOccupancy("ZL_06.01", 4)));

        controller = new BuildingController(reservationAPI, sensorAPI, buildingStorageAPI, historyAPI);
        controller.shutdown();

        controller.performUpdate();

        assertNotNull(controller.getLastUpdateStartedAt());
        assertNotNull(controller.getLastUpdateSucceededAt());
        assertNull(controller.getLastUpdateError());
    }

    @Test
    void performUpdateRecordsFailureInformation() {
        when(buildingStorageAPI.getBuildings()).thenReturn(List.of(createBuilding()));
        when(reservationAPI.getReservations()).thenReturn(Collections.emptyList());
        when(sensorAPI.getOccupancy(anyString())).thenThrow(new IllegalStateException("sensor unavailable"));

        controller = new BuildingController(reservationAPI, sensorAPI, buildingStorageAPI, historyAPI);
        controller.shutdown();

        IllegalStateException exception = assertThrows(IllegalStateException.class, controller::performUpdate);

        assertNotNull(controller.getLastUpdateStartedAt());
        assertTrue(controller.getLastUpdateError().contains("IllegalStateException"));
        assertTrue(controller.getLastUpdateError().contains("sensor unavailable"));
        assertTrue(exception.getMessage().contains("sensor unavailable"));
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
