/**
 * Controller layer for the Occupi application.
 * <p>
 * This package contains backend orchestration classes between APIs and data sources.
 * Controllers coordinate data retrieval and search/filter operations.
 * </p>
 *
 * <h2>Key Components:</h2>
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.controllers.BuildingController} - Business controller
 *       that manages building data, coordinates sensor/reservation APIs, and delegates
 *       search requests to the search logic</li>
 * </ul>
 *
 * <h2>Responsibilities:</h2>
 * <ul>
 *   <li>Orchestrate backend workflows and data flow</li>
 *   <li>Coordinate multiple data sources (storage, sensors, reservations)</li>
 *   <li>Delegate business logic to appropriate services</li>
 *   <li>Provide backend services to API endpoints</li>
 * </ul>
 *
 * @see ch.zhaw.it.pm3.occupi.storage
 * @see ch.zhaw.it.pm3.occupi.search
 * @see ch.zhaw.it.pm3.occupi.sensors.api
 * @see ch.zhaw.it.pm3.occupi.sensors.simulation
 * @see ch.zhaw.it.pm3.occupi.reservation.api
 * @see ch.zhaw.it.pm3.occupi.reservation.simulation
 */
package ch.zhaw.it.pm3.occupi.controllers;