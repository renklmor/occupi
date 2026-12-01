package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository;
import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorWriterAPI;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Sensor-backend service that reads and writes sensor readings in the
 * {@code sensor_readings_real_test} table.
 * <p>
 * Implements {@link SensorAPI} so that {@code SensorController} can serve
 * occupancy queries, and exposes {@code insertReading} for
 * {@code RaspberryPiSensorWatcher} to persist incoming Pi data.
 */
@Service
@Profile("prod")
public class SensorReadingService implements SensorAPI, SensorWriterAPI {

    private final SensorReadingRepository sensorReadingRepository;

    /**
     * @param sensorReadingRepository repository used to access sensor readings
     */
    public SensorReadingService(SensorReadingRepository sensorReadingRepository) {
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

    /**
     * Persists a sensor reading using the server's current time as the timestamp.
     *
     * @param roomId       the room identifier
     * @param peopleInRoom number of people detected in the room
     */
    @Transactional
    public void insertReading(String roomId, int peopleInRoom) {
        sensorReadingRepository.save(new SensorReadingEntity(roomId, peopleInRoom));
    }

    /**
     * Persists a sensor reading with the timestamp reported by the Raspberry Pi.
     * If {@code timestamp} is null the server's current time is used (via {@code @PrePersist}).
     *
     * @param roomId        the room identifier
     * @param peopleInRoom  number of people in the room
     * @param timestamp     timestamp from the Pi; may be null
     */
    @Transactional
    public void insertReading(String roomId, int peopleInRoom, LocalDateTime timestamp) {
        sensorReadingRepository.save(new SensorReadingEntity(roomId, peopleInRoom, timestamp));
    }
}
