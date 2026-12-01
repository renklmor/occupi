package ch.zhaw.it.pm3.occupi.database.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link SensorReadingJsonEntity} instances.
 * Provides standard CRUD operations on the {@code sensor_readings_json} table.
 */
public interface SensorReadingJsonRepository extends JpaRepository<SensorReadingJsonEntity, Integer> {
}
