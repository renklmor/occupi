package ch.zhaw.it.pm3.occupi.database.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link ReservationEntity} instances.
 * Provides standard CRUD operations on the {@code reservations} table.
 */
public interface ReservationRepository extends JpaRepository<ReservationEntity, Integer> {

    /**
     * Returns all reservations ordered first by room id (ascending) and then by start time (ascending).
     *
     * @return ordered list of all reservation entities
     */
    List<ReservationEntity> findAllByOrderByRoomIdAscStartTimeAsc();
}
