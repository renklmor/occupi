/**
 * Persistence abstraction for building data in the Occupi application.
 * <p>
 * Defines the {@link ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI} contract and
 * provides a file-based implementation for development and testing.
 * In production, the JPA-backed
 * {@link ch.zhaw.it.pm3.occupi.database.DatabaseBuildingStorageAPI} is used instead.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI} – interface for loading
 *       and persisting {@link ch.zhaw.it.pm3.occupi.model.Building} lists</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.storage.FileBuildingStorageAPI} – JSON-file-based
 *       implementation reading {@code BuildingData.json} via
 *       {@link ch.zhaw.it.pm3.occupi.util.JsonReader}</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.storage;