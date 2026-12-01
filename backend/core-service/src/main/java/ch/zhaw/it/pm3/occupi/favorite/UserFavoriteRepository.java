package ch.zhaw.it.pm3.occupi.favorite;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Spring Data JPA repository for {@link UserFavoriteEntity}.
 *
 * <p>Provides CRUD operations and custom queries for managing
 * a user's favourite rooms.
 */
public interface UserFavoriteRepository
        extends JpaRepository<UserFavoriteEntity, UserFavoriteEntity.FavoriteId> {

    /**
     * Returns all favourite entries for the given user.
     *
     * @param userId the ID of the user
     * @return list of favourite entities belonging to the user
     */
    List<UserFavoriteEntity> findByUserId(Integer userId);

    /**
     * Checks whether a specific room is already marked as favourite by the given user.
     *
     * @param userId   the ID of the user
     * @param roomName the name of the room
     * @return {@code true} if the favourite entry exists, {@code false} otherwise
     */
    boolean existsByUserIdAndRoomName(Integer userId, String roomName);

    /**
     * Deletes the favourite entry for the given user and room.
     * Does nothing if no such entry exists.
     *
     * @param userId   the ID of the user
     * @param roomName the name of the room to remove from favourites
     */
    @Transactional
    void deleteByUserIdAndRoomName(Integer userId, String roomName);
}
