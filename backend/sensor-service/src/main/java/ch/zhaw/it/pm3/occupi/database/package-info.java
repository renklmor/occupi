/**
 * JPA-based sensor data persistence for the Occupi sensor-service.
 * <p>
 * Active only under the {@code prod} Spring profile. In simulation/test mode
 * the file-based {@link ch.zhaw.it.pm3.occupi.sensors.simulation.FileSensorAPI}
 * is used instead.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.SensorReadingService} – implements
 *       {@link ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI}; reads the latest
 *       entry from {@code sensor_readings_real_test} and exposes it as
 *       {@link ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy}. Also used by
 *       {@link ch.zhaw.it.pm3.occupi.sensors.raspberry.RaspberryPiSensorWatcher}
 *       to persist incoming Raspberry Pi payloads.</li>
 * </ul>
 *
 * @see ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository
 */
package ch.zhaw.it.pm3.occupi.database;
