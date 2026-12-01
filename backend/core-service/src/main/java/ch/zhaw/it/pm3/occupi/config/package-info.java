/**
 * Spring configuration classes for the Occupi core-service.
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.config.SecurityConfig} – stateless JWT security filter
 *       chain; defines public, authenticated, and admin-only routes</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.config.CorsConfig} – global CORS configuration driven
 *       by the {@code app.cors.allowed-origins} property</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.config.PasswordEncoderConfig} – exposes a BCrypt
 *       {@link org.springframework.security.crypto.password.PasswordEncoder} bean</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.config.SimulationConfig} – wires file-based mock beans
 *       (sensor, reservation, history, storage) when {@code app.database.mode=mock}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.config.SpaController} – forwards unknown GET paths to
 *       {@code index.html} so the React SPA handles client-side routing</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.config;
