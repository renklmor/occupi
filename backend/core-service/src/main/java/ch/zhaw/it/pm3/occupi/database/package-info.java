/**
 * JPA-based database persistence layer for the Occupi core-service.
 * <p>
 * Contains Spring Data JPA implementations of the four storage APIs,
 * backed by PostgreSQL in production and H2 in test/simulation mode.
 * Schema migrations are managed by Flyway.
 * </p>
 *
 * <h2>API Implementations</h2>
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.DatabaseBuildingStorageAPI} –
 *       implements {@link ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.DatabaseSensorAPI} –
 *       implements {@link ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI} (reads
 *       from {@code sensor_readings_fake_json} in simulation mode)</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.DatabaseReservationAPI} –
 *       implements {@link ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.DatabaseHistoryAPI} –
 *       implements {@link ch.zhaw.it.pm3.occupi.history.api.HistoryAPI}</li>
 * </ul>
 *
 * <h2>Supporting Classes</h2>
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.DatabaseManager} – legacy JDBC helper
 *       used during startup/schema checks (not the primary data access path)</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.JsonDataSeeder} – seeds initial building,
 *       room, reservation, sensor, and history data from JSON files on first startup</li>
 * </ul>
 *
 * @see ch.zhaw.it.pm3.occupi.database.jpa
 */
package ch.zhaw.it.pm3.occupi.database;
