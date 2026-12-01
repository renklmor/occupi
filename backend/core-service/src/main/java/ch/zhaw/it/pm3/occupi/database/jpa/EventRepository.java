package ch.zhaw.it.pm3.occupi.database.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link EventEntity} instances.
 * <p>
 * Only available when a real {@code DataSource} bean exists (i.e. the {@code prod} profile).
 * In simulation/mock mode no JPA infrastructure is active, so this bean will not be created.
 */
public interface EventRepository extends JpaRepository<EventEntity, Integer> {

    /**
     * Returns all events that belong to the room with the given name,
     * eagerly fetching their tags to avoid {@code LazyInitializationException}.
     *
     * @param roomName the unique room name
     * @return list of matching event entities, may be empty
     */
    @Query("SELECT e FROM EventEntity e LEFT JOIN FETCH e.tags WHERE e.room.name = :roomName")
    List<EventEntity> findByRoomName(@Param("roomName") String roomName);

    /**
     * Returns an event only when it belongs to the requested room.
     *
     * @param id event id
     * @param roomName owning room name
     * @return matching event, or empty if the id is unknown or belongs to another room
     */
    @Query("SELECT e FROM EventEntity e WHERE e.id = :id AND e.room.name = :roomName")
    Optional<EventEntity> findByIdAndRoomName(@Param("id") Integer id, @Param("roomName") String roomName);

    /**
     * Returns each distinct tag paired with the number of events it appears on,
     * ordered by frequency descending.
     *
     * @return list of {@code [tag, count]} pairs
     */
    @Query("SELECT t, COUNT(t) FROM EventEntity e JOIN e.tags t GROUP BY t ORDER BY COUNT(t) DESC")
    List<Object[]> findTagsWithCount();

    /**
     * Returns the distinct room names of rooms that have at least one event whose
     * title, description, or tags contain the given query string (case-insensitive).
     *
     * @param query the search string (must not be {@code null})
     * @return list of room names; may be empty
     */
    @Query("SELECT DISTINCT e.room.name FROM EventEntity e " +
           "WHERE LOWER(e.title) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR LOWER(e.description) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "   OR EXISTS (SELECT t FROM e.tags t WHERE LOWER(t) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<String> findRoomNamesByEventQuery(@Param("query") String query);
}
