package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository;
import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Database-backed {@link SensorAPI} implementation for the {@code prod} profile.
 * Reads the most recent sensor reading for a room from the {@code sensor_readings_real_test} table,
 * which is populated by the sensor-service.
 */
@Service
@Profile("prod")
public class DatabaseSensorAPI implements SensorAPI {

    private final SensorReadingRepository sensorReadingRepository;

    /**
     * @param sensorReadingRepository repository used to read the latest room occupancy entries
     */
    public DatabaseSensorAPI(SensorReadingRepository sensorReadingRepository) {
        this.sensorReadingRepository = sensorReadingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RoomOccupancy> getOccupancy(String roomID) {
        Optional<RoomOccupancy> occupancy = Optional.empty();
        if (roomID != null && !roomID.isBlank()) {
            occupancy = sensorReadingRepository.findFirstByRoomIdOrderByRecordedAtDesc(roomID)
                    .map(entity -> new RoomOccupancy(entity.getRoomId(), entity.getPeopleInRoom()));
        }
        return occupancy;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getKnownRoomIds() {
        return sensorReadingRepository.findDistinctRoomIds();
    }

    @Override
    public void refresh() {
        // Database-backed; readings are fetched on demand, no local cache to refresh.
    }
}
