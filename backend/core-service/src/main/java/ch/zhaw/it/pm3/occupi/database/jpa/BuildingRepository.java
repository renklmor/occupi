package ch.zhaw.it.pm3.occupi.database.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link BuildingEntity} instances.
 * Provides standard CRUD operations on the {@code buildings} table.
 */
public interface BuildingRepository extends JpaRepository<BuildingEntity, Integer> {
}
