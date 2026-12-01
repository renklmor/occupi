package ch.zhaw.it.pm3.occupi.sensors.raspberry;

import java.time.LocalDateTime;

/**
 * Represents a single sensor reading as received from the Raspberry Pi via SCP.
 * <p>
 * JSON format sent by the Pi:
 * <pre>
 * [
 *   {
 *     "roomID": "ZL O3.01",
 *     "peopleInRoom": 12,
 *     "timestamp": "2026-04-12T14:30:00"
 *   }
 * ]
 * </pre>
 *
 * @param roomID        the room identifier (non-null, non-blank)
 * @param peopleInRoom  number of people currently in the room (&gt;= 0)
 * @param timestamp     when the reading was taken on the Pi; may be null (server time is used as fallback)
 */
public record SensorPayload(
        String roomID,
        int peopleInRoom,
        LocalDateTime timestamp
) {
}
