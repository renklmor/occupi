/**
 * Static-token authentication for the sensor-service API.
 * <p>
 * The sensor-service is protected by a single shared bearer token
 * (configured via the {@code sensor.api.token} property) rather than
 * the full JWT stack used in core-service.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.TokenAuthFilter} – servlet filter that
 *       reads the {@code Authorization: Bearer <token>} header and populates the
 *       Spring Security context when the token matches</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.auth;
