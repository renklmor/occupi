/**
 * Service-health reporting for the Occupi core-service.
 * <p>
 * Aggregates liveness checks for the major service dependencies (database,
 * sensor API, reservation API, storage) and exposes the result as a structured
 * map that can be served through the readiness endpoint.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.health.ReadinessService} – queries each dependency
 *       and returns a combined status map suitable for JSON serialisation</li>
 * </ul>
 *
 * @see ch.zhaw.it.pm3.occupi.persistence.DatabaseConnectionProbe
 * @see ch.zhaw.it.pm3.occupi.api.SystemStatusController
 */
package ch.zhaw.it.pm3.occupi.health;
