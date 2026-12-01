/**
 * JPA entities and Spring Data repositories for the Occupi core-service.
 * <p>
 * All classes in this package are annotated {@code @NonNull} by default (via the
 * package-level {@code @NonNullApi} annotation) unless explicitly overridden with
 * {@code @Nullable}.
 * </p>
 *
 * <h2>Entities</h2>
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.BuildingEntity} – {@code buildings} table</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.RoomEntity} – {@code rooms} table</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.EventEntity} – {@code events} table</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.ReservationEntity} – {@code reservations} table</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryEntity} – {@code usage_history} table</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingJsonEntity} – {@code sensor_readings_fake_json} table (simulation)</li>
 * </ul>
 *
 * <h2>Repositories</h2>
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.BuildingRepository}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.RoomRepository}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.EventRepository}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.ReservationRepository}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryRepository}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingJsonRepository}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingRepository} (from {@code db-connector})</li>
 * </ul>
 *
 * <h2>Mapper</h2>
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.database.jpa.JpaDomainMapper} – converts between
 *       JPA entities and domain model objects ({@link ch.zhaw.it.pm3.occupi.model.Building},
 *       {@link ch.zhaw.it.pm3.occupi.model.Room}, etc.)</li>
 * </ul>
 */
@org.springframework.lang.NonNullApi
package ch.zhaw.it.pm3.occupi.database.jpa;

