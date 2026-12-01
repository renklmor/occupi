package ch.zhaw.it.pm3.occupi.prediction;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.database.DatabaseHistoryAPI;
import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryRepository;
import ch.zhaw.it.pm3.occupi.history.api.HistoryAPI;
import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.model.BuildingInfo;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.model.RoomEquipment;
import ch.zhaw.it.pm3.occupi.model.RoomInfrastructure;
import ch.zhaw.it.pm3.occupi.model.RoomState;
import ch.zhaw.it.pm3.occupi.model.RoomType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
class RoomPredictionServiceTest {

    @Mock
    private BuildingController buildingController;

    @Mock
    private HistoryAPI historyAPI;

    private RoomPredictionService service;
    private Building building;
    private Room room;

    @BeforeEach
    void setUp() {
        room = new Room(
                "ZL O3.01",
                "3.OG",
                0,
                40,
                true,
                RoomState.FREE,
                new RoomEquipment(8, 5, Set.of(RoomInfrastructure.PROJECTOR)),
                List.of(),
                "",
                RoomType.CLASS_ROOM
        );
        building = new Building(
                new BuildingInfo("ZL", "ZL (Lagerstrasse)", "Lagerstrasse 41", "8004", "Zurich", "IT"),
                Set.of("3.OG"),
                List.of(room)
        );
        Clock clock = Clock.fixed(Instant.parse("2026-04-13T08:30:00Z"), ZoneOffset.UTC);
        service = new RoomPredictionService(buildingController, historyAPI, clock);
    }

    @Test
    void getRoomPrediction_returnsThreeChronologicalPredictions() {
        when(buildingController.getBuildingByName("ZL (Lagerstrasse)")).thenReturn(Optional.of(building));
        when(historyAPI.getRoomUsageHistory(room.getName())).thenReturn(Map.of(
                LocalDateTime.of(2026, Month.APRIL, 6, 9, 0), 10,
                LocalDateTime.of(2026, Month.APRIL, 6, 12, 0), 20,
                LocalDateTime.of(2026, Month.APRIL, 7, 9, 0), 14
        ));

        RoomPredictionResponse response = service.getRoomPrediction("ZL (Lagerstrasse)", room.getName());

        assertTrue(response.historyAvailable());
        assertEquals(3, response.predictions().size());
        assertEquals(LocalDateTime.of(2026, Month.APRIL, 13, 9, 0), response.predictions().getFirst().slotStart());
        assertEquals(LocalDateTime.of(2026, Month.APRIL, 13, 12, 0), response.predictions().get(1).slotStart());
        assertEquals(LocalDateTime.of(2026, Month.APRIL, 14, 9, 0), response.predictions().get(2).slotStart());
    }

    @Test
    void getRoomPrediction_usesSensorReadingHistoryForForecast() {
        SensorReadingRepository sensorReadingRepository = mock(SensorReadingRepository.class);
        UsageHistoryRepository usageHistoryRepository = mock(UsageHistoryRepository.class);
        HistoryAPI sensorHistoryAPI = new DatabaseHistoryAPI(sensorReadingRepository, usageHistoryRepository);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-04-13T08:30:00Z"), ZoneOffset.UTC);
        RoomPredictionService sensorBackedService =
                new RoomPredictionService(buildingController, sensorHistoryAPI, fixedClock);

        when(buildingController.getBuildingByName("ZL (Lagerstrasse)")).thenReturn(Optional.of(building));
        when(sensorReadingRepository.findByRoomIdOrderByRecordedAtDesc(eq(room.getName()), any(Pageable.class)))
                .thenReturn(List.of(
                        new SensorReadingEntity(room.getName(), 14, LocalDateTime.of(2026, Month.APRIL, 7, 9, 0)),
                        new SensorReadingEntity(room.getName(), 18, LocalDateTime.of(2026, Month.APRIL, 6, 12, 0)),
                        new SensorReadingEntity(room.getName(), 10, LocalDateTime.of(2026, Month.APRIL, 6, 9, 0))
                ));

        RoomPredictionResponse response = sensorBackedService.getRoomPrediction("ZL (Lagerstrasse)", room.getName());

        assertTrue(response.historyAvailable());
        assertEquals(3, response.predictions().size());
        assertEquals(10, response.predictions().getFirst().predictedOccupancy());
        assertEquals(18, response.predictions().get(1).predictedOccupancy());
        assertEquals(14, response.predictions().get(2).predictedOccupancy());
    }

    @Test
    void predictSlot_prefersSameWeekdayAndTimeAverage() {
        Map<LocalDateTime, Integer> history = Map.of(
                LocalDateTime.of(2026, Month.MARCH, 30, 9, 0), 12,
                LocalDateTime.of(2026, Month.APRIL, 6, 9, 0), 20,
                LocalDateTime.of(2026, Month.APRIL, 1, 9, 0), 35
        );

        PredictionSlot prediction = service.predictSlot(room, history, LocalDateTime.of(2026, Month.APRIL, 13, 9, 0));

        assertEquals(16, prediction.predictedOccupancy());
        assertEquals(40, prediction.predictedUtilizationPercent());
        assertEquals(UtilizationLevel.MEDIUM, prediction.utilizationLevel());
        assertEquals(2, prediction.sampleSize());
    }

    @Test
    void predictSlot_fallsBackToSameTimeAcrossAllDays() {
        Map<LocalDateTime, Integer> history = Map.of(
                LocalDateTime.of(2026, Month.APRIL, 7, 9, 0), 10,
                LocalDateTime.of(2026, Month.APRIL, 8, 9, 0), 20,
                LocalDateTime.of(2026, Month.APRIL, 9, 9, 0), 30
        );

        PredictionSlot prediction = service.predictSlot(room, history, LocalDateTime.of(2026, Month.APRIL, 13, 9, 0));

        assertEquals(20, prediction.predictedOccupancy());
        assertEquals(50, prediction.predictedUtilizationPercent());
        assertEquals(UtilizationLevel.MEDIUM, prediction.utilizationLevel());
        assertEquals(3, prediction.sampleSize());
    }

    @Test
    void predictSlot_fallsBackToOverallAverageAndClampsToSeats() {
        Room smallRoom = new Room(
                "ZL O3.06",
                "3.OG",
                0,
                18,
                true,
                RoomState.FREE,
                new RoomEquipment(4, 4, Set.of(RoomInfrastructure.WHITEBOARD)),
                List.of(),
                "",
                RoomType.MEETING_ROOM
        );
        Map<LocalDateTime, Integer> history = Map.of(
                LocalDateTime.of(2026, Month.APRIL, 8, 8, 0), 10,
                LocalDateTime.of(2026, Month.APRIL, 9, 11, 0), 22,
                LocalDateTime.of(2026, Month.APRIL, 10, 14, 0), 24
        );

        PredictionSlot prediction = service.predictSlot(smallRoom, history, LocalDateTime.of(2026, Month.APRIL, 13, 16, 0));

        assertEquals(18, prediction.predictedOccupancy());
        assertEquals(100, prediction.predictedUtilizationPercent());
        assertEquals(UtilizationLevel.HIGH, prediction.utilizationLevel());
        assertEquals(3, prediction.sampleSize());
    }

    @Test
    void getRoomPrediction_emptyHistoryReturnsNoPredictions() {
        when(buildingController.getBuildingByName("ZL (Lagerstrasse)")).thenReturn(Optional.of(building));
        when(historyAPI.getRoomUsageHistory(room.getName())).thenReturn(Map.of());

        RoomPredictionResponse response = service.getRoomPrediction("ZL (Lagerstrasse)", room.getName());

        assertFalse(response.historyAvailable());
        assertTrue(response.predictions().isEmpty());
    }

    @Test
    void getRoomPrediction_missingBuildingThrowsNotFound() {
        when(buildingController.getBuildingByName("Missing")).thenReturn(Optional.empty());
        String roomName = room.getName();

        assertThrows(PredictionTargetNotFoundException.class,
                () -> service.getRoomPrediction("Missing", roomName));
    }

    @Test
    void getRoomPrediction_missingRoomThrowsNotFound() {
        when(buildingController.getBuildingByName("ZL (Lagerstrasse)")).thenReturn(Optional.of(building));

        assertThrows(PredictionTargetNotFoundException.class,
                () -> service.getRoomPrediction("ZL (Lagerstrasse)", "Unknown room"));
    }

    @Test
    void getRoomPrediction_hourlyRange_returnsTwentyFourSlotsForTomorrow() {
        when(buildingController.getBuildingByName("ZL (Lagerstrasse)")).thenReturn(Optional.of(building));
        when(historyAPI.getRoomUsageHistory(room.getName())).thenReturn(Map.of(
                LocalDateTime.of(2026, Month.APRIL, 6, 9, 0), 10,
                LocalDateTime.of(2026, Month.APRIL, 6, 14, 0), 20
        ));

        RoomPredictionResponse response = service.getRoomPrediction("ZL (Lagerstrasse)", room.getName(), PredictionRange.HOURLY);

        assertTrue(response.historyAvailable());
        assertEquals(24, response.predictions().size());
        // Tomorrow (from fixed clock 2026-04-13) is 2026-04-14
        assertEquals(LocalDateTime.of(2026, Month.APRIL, 14, 0, 0), response.predictions().getFirst().slotStart());
        assertEquals(LocalDateTime.of(2026, Month.APRIL, 14, 23, 0), response.predictions().getLast().slotStart());
    }

    @Test
    void getRoomPrediction_dailyRange_returnsSevenDailySlots() {
        when(buildingController.getBuildingByName("ZL (Lagerstrasse)")).thenReturn(Optional.of(building));
        when(historyAPI.getRoomUsageHistory(room.getName())).thenReturn(Map.of(
                LocalDateTime.of(2026, Month.APRIL, 6, 9, 0), 10,
                LocalDateTime.of(2026, Month.APRIL, 7, 9, 0), 14,
                LocalDateTime.of(2026, Month.APRIL, 8, 9, 0), 18
        ));

        RoomPredictionResponse response = service.getRoomPrediction("ZL (Lagerstrasse)", room.getName(), PredictionRange.DAILY);

        assertTrue(response.historyAvailable());
        assertEquals(7, response.predictions().size());
        assertEquals(LocalDateTime.of(2026, Month.APRIL, 14, 0, 0), response.predictions().getFirst().slotStart());
        assertEquals(LocalDateTime.of(2026, Month.APRIL, 20, 0, 0), response.predictions().getLast().slotStart());
    }

    @Test
    void getRoomPrediction_emptyHistoryHourlyRange_returnsNoPredictions() {
        when(buildingController.getBuildingByName("ZL (Lagerstrasse)")).thenReturn(Optional.of(building));
        when(historyAPI.getRoomUsageHistory(room.getName())).thenReturn(Map.of());

        RoomPredictionResponse response = service.getRoomPrediction("ZL (Lagerstrasse)", room.getName(), PredictionRange.HOURLY);

        assertFalse(response.historyAvailable());
        assertTrue(response.predictions().isEmpty());
    }
}
