/**
 * Shared JPA entity and repository for real sensor readings.
 * <p>
 * The {@code db-connector} module is a {@code java-library} consumed by both
 * {@code core-service} and {@code sensor-service}. Placing these shared persistence
 * types here avoids duplicating the DB model across modules.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingEntity} – JPA entity
 *       for the {@code sensor_readings_real_test} table</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository} – Spring Data
 *       JPA repository; provides {@code findFirstByRoomIdOrderByRecordedAtDesc} for
 *       current-occupancy queries and {@code findDistinctRoomIds} for listing known rooms</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.database.jpa;
