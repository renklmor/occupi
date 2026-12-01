/**
 * Main application package for Occupi backend services.
 * <p>
 * This package contains the Spring Boot entry point and backend bootstrapping logic.
 * The service provides REST APIs for room occupancy, reservations, and building information.
 * </p>
 *
 * <h2>Key Components:</h2>
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.OccupiApplication} - Spring Boot application entry point</li>
 * </ul>
 *
 * <h2>Architecture Overview:</h2>
 * <p>
 * The application follows a layered architecture with clear separation of concerns:
 * </p>
 * <ul>
 *   <li><strong>API Layer:</strong> Spring MVC REST controllers</li>
 *   <li><strong>Controller Layer:</strong> Backend orchestration and flow control</li>
 *   <li><strong>Service Layer:</strong> API implementations for data access</li>
 *   <li><strong>Model Layer:</strong> Domain objects and data structures</li>
 * </ul>
 *
 * @see ch.zhaw.it.pm3.occupi.controllers
 * @see ch.zhaw.it.pm3.occupi.model
 * @see ch.zhaw.it.pm3.occupi.storage
 * @see ch.zhaw.it.pm3.occupi.sensors.api
 * @see ch.zhaw.it.pm3.occupi.sensors.simulation
 * @see ch.zhaw.it.pm3.occupi.reservation.api
 * @see ch.zhaw.it.pm3.occupi.reservation.simulation
 */
package ch.zhaw.it.pm3.occupi;