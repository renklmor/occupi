/**
 * Authentication and authorisation layer for the Occupi application.
 * <p>
 * Provides JWT-based authentication for the REST API. Only {@code @zhaw.ch} email
 * addresses are accepted at registration; new accounts must confirm their address via
 * a verification link before they can log in.
 * </p>
 *
 * <h2>Key Components</h2>
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.AuthController} – Login, logout, register, guest,
 *       and email-verification endpoints</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.JwtUtil} – JWT creation, claim extraction, and
 *       token validation</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.JwtAuthFilter} – Servlet filter that validates the
 *       {@code Authorization: Bearer <token>} header on every request</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.UserEntity} – JPA entity for the {@code users} table
 *       (email, BCrypt password, role, enabled flag, verification token)</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.UserRepository} – Spring Data JPA repository for
 *       user persistence</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.UserSeeder} – Seeds default user accounts on startup
 *       (rotates passwords on each run)</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.UserRole} – Enumeration of roles:
 *       {@code USER}, {@code ADMIN}, {@code SUPER_ADMIN}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.UserAdministrationController} – Super-admin endpoint
 *       for listing users and changing their role or enabled state</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.UserAdministrationService} – Business logic
 *       enforcing role-change and removal policies</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.auth.AdminRemovalPolicy} – Policy rules that prevent
 *       removal of the last admin account</li>
 * </ul>
 *
 * @see ch.zhaw.it.pm3.occupi.config.SecurityConfig
 */
package ch.zhaw.it.pm3.occupi.auth;