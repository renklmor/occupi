package ch.zhaw.it.pm3.occupi.database.jpa;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class SensorReadingJsonEntityTest {

    @Test
    void constructor_populatesRoomIdAndPeopleCount() {
        SensorReadingJsonEntity reading = new SensorReadingJsonEntity("ZL_06.01", 12);

        assertThat(reading.getRoomId()).isEqualTo("ZL_06.01");
        assertThat(reading.getPeopleInRoom()).isEqualTo(12);
        assertThat(reading.getId()).isNull();
        assertThat(reading.getRecordedAt()).isNull();
    }

    @Test
    void prePersist_setsRecordedAtWhenMissing() throws Exception {
        SensorReadingJsonEntity reading = new SensorReadingJsonEntity("room", 1);
        LocalDateTime before = LocalDateTime.now();

        invokePrePersist(reading);

        assertThat(reading.getRecordedAt()).isNotNull();
        assertThat(reading.getRecordedAt()).isAfterOrEqualTo(before.minusSeconds(1));
    }

    @Test
    void prePersist_preservesExistingRecordedAt() throws Exception {
        SensorReadingJsonEntity reading = new SensorReadingJsonEntity("room", 1);
        LocalDateTime preset = LocalDateTime.of(2026, 1, 1, 12, 0);
        ReflectionTestUtils.setField(reading, "recordedAt", preset);

        invokePrePersist(reading);

        assertThat(reading.getRecordedAt()).isEqualTo(preset);
    }

    private static void invokePrePersist(SensorReadingJsonEntity reading) throws Exception {
        Method method = SensorReadingJsonEntity.class.getDeclaredMethod("prePersist");
        method.setAccessible(true);
        method.invoke(reading);
    }
}
