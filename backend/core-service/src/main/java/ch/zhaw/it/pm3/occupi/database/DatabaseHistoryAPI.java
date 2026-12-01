package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryRepository;
import ch.zhaw.it.pm3.occupi.history.api.HistoryAPI;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Database-backed implementation of {@link HistoryAPI}.
 */
@Service
@Profile("prod")
public class DatabaseHistoryAPI implements HistoryAPI {

    private final SensorReadingRepository sensorReadingRepository;
    private final UsageHistoryRepository usageHistoryRepository;

    /**
     * Creates a new history API backed by real sensor readings.
     *
     * @param sensorReadingRepository repository used to read chronological room occupancy entries
     * @param usageHistoryRepository  repository used to persist manually added usage history entries
     */
    public DatabaseHistoryAPI(SensorReadingRepository sensorReadingRepository,
                              UsageHistoryRepository usageHistoryRepository) {
        this.sensorReadingRepository = sensorReadingRepository;
        this.usageHistoryRepository = usageHistoryRepository;
    }

    /**
     * Returns chronological real sensor readings as room usage history for prediction consumers.
     *
     * @param roomId the room identifier to query
     * @return sensor-recorded occupancy values keyed by their recording timestamps
     */
    @Override
    @Transactional(readOnly = true)
    public Map<LocalDateTime, Integer> getRoomUsageHistory(String roomId) {
        Map<LocalDateTime, Integer> result = new LinkedHashMap<>();

        if (roomId != null && !roomId.isBlank()) {
            Pageable limit = PageRequest.of(0, 1000);

            sensorReadingRepository
                    .findByRoomIdOrderByRecordedAtDesc(roomId, limit)
                    .stream()
                    .sorted((a, b) -> a.getRecordedAt().compareTo(b.getRecordedAt()))
                    .forEach(entity -> putSensorReading(result, entity));
        }

        return result;
    }

    /**
     * Returns the readings between {@code from} (inclusive) and {@code to} (exclusive) without a row cap.
     * Used by the daily / hourly aggregation endpoints which must see every reading in the window.
     */
    @Override
    @Transactional(readOnly = true)
    public Map<LocalDateTime, Integer> getRoomUsageHistoryBetween(String roomId, LocalDateTime from, LocalDateTime to) {
        Map<LocalDateTime, Integer> result = new LinkedHashMap<>();

        if (roomId == null || roomId.isBlank() || from == null || to == null || !from.isBefore(to)) {
            return result;
        }

        sensorReadingRepository
                .findByRoomIdAndRecordedAtBetweenOrderByRecordedAtAsc(roomId, from, to)
                .forEach(entity -> putSensorReading(result, entity));

        return result;
    }

    private static void putSensorReading(Map<LocalDateTime, Integer> result, SensorReadingEntity entity) {
        result.put(entity.getRecordedAt(), entity.getPeopleInRoom());
    }

    /**
     * Adds a usage history entry to the database.
     *
     * @param roomId    the room identifier
     * @param date      the date/time of the entry
     * @param occupancy the occupancy count
     */
    @Transactional
    public void addUsageEntry(String roomId, LocalDateTime date, int occupancy) {
        usageHistoryRepository.save(new UsageHistoryEntity(roomId, date, occupancy));
    }
}
