package ch.zhaw.it.pm3.occupi.sensors.api;

import java.time.LocalDateTime;

/**
 * API contract for writing sensor readings to a data store.
 * <p>
 * Separating write responsibilities from {@link SensorAPI} (which covers reads) follows the
 * Interface Segregation Principle: consumers that only persist readings (e.g. the Raspberry Pi
 * watcher) depend solely on this interface, while read-only consumers depend on {@link SensorAPI}.
 * <p>
 * If the sensor-service is replaced by a different ingestion system, only an implementation
 * of this interface needs to be provided — no read-side code is affected.
 */
public interface SensorWriterAPI {

    /**
     * Persists a sensor reading, using the server's current time as the timestamp.
     *
     * @param roomId       the identifier of the room (non-null, non-blank)
     * @param peopleInRoom number of people detected in the room (&gt;= 0)
     */
    void insertReading(String roomId, int peopleInRoom);

    /**
     * Persists a sensor reading with an explicit timestamp as reported by the sensor hardware.
     * If {@code timestamp} is {@code null}, the server's current time is used as a fallback.
     *
     * @param roomId       the identifier of the room (non-null, non-blank)
     * @param peopleInRoom number of people detected in the room (&gt;= 0)
     * @param timestamp    when the reading was taken; may be {@code null}
     */
    void insertReading(String roomId, int peopleInRoom, LocalDateTime timestamp);
}
