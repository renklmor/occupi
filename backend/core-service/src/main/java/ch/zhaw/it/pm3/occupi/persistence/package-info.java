/**
 * Low-level database connectivity utilities for the Occupi core-service.
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.persistence.DatabaseConnectionProbe} – attempts a
 *       real JDBC connection and returns {@code UP}, {@code DOWN}, or
 *       {@code NOT_APPLICABLE} (when running in mock/simulation mode without a
 *       configured {@link javax.sql.DataSource})</li>
 * </ul>
 *
 * @see ch.zhaw.it.pm3.occupi.health.ReadinessService
 */
package ch.zhaw.it.pm3.occupi.persistence;
