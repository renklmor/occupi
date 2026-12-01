package ch.zhaw.it.pm3.occupi.database.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link SensorReadingEntity} instances.
 * Provides standard CRUD operations on the {@code sensor_readings_real_test} table.
 */
public interface SensorReadingRepository extends JpaRepository<SensorReadingEntity, Integer> {

    /**
     * Returns the most recent sensor reading for the given room, ordered by recorded time descending.
     *
     * @param roomId the identifier of the room to query
     * @return an {@link Optional} containing the latest reading, or empty if none exists
     */
    Optional<SensorReadingEntity> findFirstByRoomIdOrderByRecordedAtDesc(String roomId);

    /**
     * Returns all sensor readings for the given room, ordered chronologically.
     *
     * @param roomId the identifier of the room to query
     * @return ordered list of sensor readings for that room
     */
    List<SensorReadingEntity> findByRoomIdOrderByRecordedAtDesc(String roomId, Pageable pageable);

    /**
     * Returns sensor readings for the given room within the supplied time range, ordered chronologically.
     *
     * @param roomId the identifier of the room to query
     * @param from   inclusive lower bound of the recorded timestamp
     * @param to     exclusive upper bound of the recorded timestamp
     * @return sensor readings inside the requested window, oldest first
     */
    List<SensorReadingEntity> findByRoomIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            String roomId, LocalDateTime from, LocalDateTime to);

    /**
     * Returns the distinct room IDs that have at least one real sensor reading.
     *
     * @return list of room IDs with real sensor data, sorted alphabetically
     */
    @Query("SELECT DISTINCT s.roomId FROM SensorReadingEntity s ORDER BY s.roomId")
    List<String> findDistinctRoomIds();
}
