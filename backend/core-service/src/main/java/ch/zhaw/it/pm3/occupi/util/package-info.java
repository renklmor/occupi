/**
 * Provides utility classes for the Occupi application.
 * <p>
 * This package contains helper classes used across the application
 * for common operations such as JSON I/O and data conversion.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.util.JsonReader} – generic JSON file reader/writer
 *       backed by Jackson; used by all file-based simulation APIs</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.util.FileValidator} – validates that a file path
 *       is non-null, non-blank, and points to an existing readable file</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.util.Weekdays} – enum mapping Java
 *       {@link java.time.DayOfWeek} values to German weekday labels</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.util;