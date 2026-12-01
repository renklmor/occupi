package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository;
import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SensorReadingServiceTest {

    @Mock
    private SensorReadingRepository sensorReadingRepository;

    private SensorReadingService service;

    @BeforeEach
    void setUp() {
        service = new SensorReadingService(sensorReadingRepository);
    }

    @Test
    void getOccupancy_returnsLatestReading() {
        when(sensorReadingRepository.findFirstByRoomIdOrderByRecordedAtDesc("R1"))
                .thenReturn(Optional.of(new SensorReadingEntity("R1", 15)));

        Optional<RoomOccupancy> result = service.getOccupancy("R1");

        assertTrue(result.isPresent());
        assertEquals("R1", result.get().roomID());
        assertEquals(15, result.get().peopleInRoom());
    }

    @Test
    void getOccupancy_unknownRoom_returnsEmpty() {
        assertTrue(service.getOccupancy("UNKNOWN").isEmpty());
    }

    @Test
    void getOccupancy_nullRoomId_returnsEmpty() {
        assertTrue(service.getOccupancy(null).isEmpty());
    }

    @Test
    void getOccupancy_blankRoomId_returnsEmpty() {
        assertTrue(service.getOccupancy("  ").isEmpty());
    }

    @Test
    void insertReading_persistsEntity() {
        service.insertReading("R1", 10);
        verify(sensorReadingRepository).save(any(SensorReadingEntity.class));
    }
}
