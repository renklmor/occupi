package ch.zhaw.it.pm3.occupi.rating;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link RatingEntity} instances.
 * <p>
 * Only available when a real {@code DataSource} bean exists (i.e. the
 * {@code prod} profile). In simulation/guest mode it is absent, which callers
 * detect via {@code ObjectProvider#getIfAvailable()}.
 */
public interface RatingRepository extends JpaRepository<RatingEntity, Integer> {

    /**
     * Returns every rating for the given room, used to compute the aggregate.
     *
     * @param roomName the unique room name
     * @return all ratings for the room (possibly empty)
     */
    @Query("SELECT r FROM RatingEntity r WHERE r.room.name = :roomName")
    List<RatingEntity> findByRoomName(@Param("roomName") String roomName);

    /**
     * Returns the rating a specific user left for a room, if any. Used both to
     * surface the caller's own rating and to upsert (find-then-update).
     *
     * @param roomName the unique room name
     * @param username the author's username
     * @return the user's rating for the room, or empty
     */
    @Query("SELECT r FROM RatingEntity r "
            + "WHERE r.room.name = :roomName AND r.author.username = :username")
    Optional<RatingEntity> findByRoomNameAndUsername(@Param("roomName") String roomName,
                                                     @Param("username") String username);
}