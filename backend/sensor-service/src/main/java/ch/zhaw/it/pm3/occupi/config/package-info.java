/**
 * Spring configuration classes for the Occupi sensor-service.
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.config.SecurityConfig} – configures the static bearer
 *       token filter chain; sensor endpoints require a valid token,
 *       the health endpoint is permit-all</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.config.SimulationConfig} – wires the file-based
 *       {@link ch.zhaw.it.pm3.occupi.sensors.simulation.FileSensorAPI} when the
 *       {@code sim} Spring profile is active</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.config;
