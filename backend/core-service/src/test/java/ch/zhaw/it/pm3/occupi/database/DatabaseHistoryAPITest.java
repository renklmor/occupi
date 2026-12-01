package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseHistoryAPITest {

    @Mock
    private SensorReadingRepository sensorReadingRepository;

    @Mock
    private UsageHistoryRepository usageHistoryRepository;

    private DatabaseHistoryAPI api;

    @BeforeEach
    void setUp() {
        api = new DatabaseHistoryAPI(sensorReadingRepository, usageHistoryRepository);
    }

    @Test
    void getRoomUsageHistory_mapsSensorReadings() {
        LocalDateTime date1 = LocalDateTime.of(2025, 6, 2, 10, 0);
        LocalDateTime date2 = LocalDateTime.of(2025, 6, 2, 14, 0);
        when(sensorReadingRepository.findByRoomIdOrderByRecordedAtDesc(eq("R1"), any(Pageable.class)))
                .thenReturn(List.of(
                        new SensorReadingEntity("R1", 25, date2),
                        new SensorReadingEntity("R1", 20, date1)
                ));

        Map<LocalDateTime, Integer> history = api.getRoomUsageHistory("R1");

        assertEquals(2, history.size());
        assertEquals(20, history.get(date1));
        assertEquals(25, history.get(date2));
    }

    @Test
    void getRoomUsageHistory_emptyRepository_returnsEmptyMap() {
        when(sensorReadingRepository.findByRoomIdOrderByRecordedAtDesc(eq("R1"), any(Pageable.class)))
                .thenReturn(List.of());
        assertTrue(api.getRoomUsageHistory("R1").isEmpty());
    }

    @Test
    void addUsageEntry_persistsEntity() {
        api.addUsageEntry("R1", LocalDateTime.of(2025, 6, 2, 10, 0), 11);

        boolean saveCalled = mockingDetails(usageHistoryRepository).getInvocations().stream()
                .anyMatch(invocation -> "save".equals(invocation.getMethod().getName()));
        assertTrue(saveCalled);
    }

    @Test
    void getRoomUsageHistoryBetween_returnsReadingsInsideWindow() {
        LocalDateTime from = LocalDateTime.of(2025, 6, 2, 0, 0);
        LocalDateTime to = LocalDateTime.of(2025, 6, 3, 0, 0);
        LocalDateTime t1 = LocalDateTime.of(2025, 6, 2, 9, 0);
        LocalDateTime t2 = LocalDateTime.of(2025, 6, 2, 18, 0);
        when(sensorReadingRepository.findByRoomIdAndRecordedAtBetweenOrderByRecordedAtAsc("R1", from, to))
                .thenReturn(List.of(
                        new SensorReadingEntity("R1", 12, t1),
                        new SensorReadingEntity("R1", 22, t2)
                ));

        Map<LocalDateTime, Integer> history = api.getRoomUsageHistoryBetween("R1", from, to);

        assertEquals(2, history.size());
        assertEquals(12, history.get(t1));
        assertEquals(22, history.get(t2));
    }

    @Test
    void getRoomUsageHistoryBetween_invalidArguments_returnsEmptyMap() {
        Map<LocalDateTime, Integer> history = api.getRoomUsageHistoryBetween(
                "", LocalDateTime.of(2025, 6, 2, 0, 0), LocalDateTime.of(2025, 6, 3, 0, 0));
        assertTrue(history.isEmpty());

        history = api.getRoomUsageHistoryBetween("R1", null, LocalDateTime.of(2025, 6, 3, 0, 0));
        assertTrue(history.isEmpty());

        history = api.getRoomUsageHistoryBetween("R1",
                LocalDateTime.of(2025, 6, 3, 0, 0), LocalDateTime.of(2025, 6, 2, 0, 0));
        assertTrue(history.isEmpty());
    }
}
