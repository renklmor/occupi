package ch.zhaw.it.pm3.occupi.database.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link RoomEntity} instances.
 * <p>
 * Only available when a real {@code DataSource} bean exists (i.e. the {@code prod} profile).
 */
public interface RoomRepository extends JpaRepository<RoomEntity, Integer> {

    /**
     * Looks up a room by its unique name.
     *
     * @param name the room name (must match the {@code name} column exactly)
     * @return the matching room entity, or {@code Optional.empty()} if not found
     */
    Optional<RoomEntity> findByName(String name);
}
