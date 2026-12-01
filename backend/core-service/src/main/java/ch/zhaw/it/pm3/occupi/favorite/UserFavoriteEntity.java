package ch.zhaw.it.pm3.occupi.favorite;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/**
 * JPA entity representing a user's favourite room.
 *
 * <p>Uses a composite primary key ({@code user_id}, {@code room_name})
 * defined by the inner {@link FavoriteId} class.
 */
@Entity
@Table(name = "user_favorites")
@IdClass(UserFavoriteEntity.FavoriteId.class)
public class UserFavoriteEntity {

    @Id
    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Id
    @Column(name = "room_name", nullable = false)
    private String roomName;

    /** Required by JPA. */
    protected UserFavoriteEntity() {}

    /**
     * @param userId   the ID of the user who marked the room as favourite
     * @param roomName the name of the favourite room
     */
    public UserFavoriteEntity(Integer userId, String roomName) {
        this.userId   = userId;
        this.roomName = roomName;
    }

    /**
     * @return the ID of the owning user
     */
    public Integer getUserId() { return userId; }

    /**
     * @return the name of the favourite room
     */
    public String getRoomName() { return roomName; }

    /**
     * Composite primary key class for {@link UserFavoriteEntity}.
     */
    public static class FavoriteId implements Serializable {
        private Integer userId;
        private String  roomName;

        /** Required by JPA. */
        public FavoriteId() {}

        /**
         * @param userId   the user ID component of the key
         * @param roomName the room name component of the key
         */
        public FavoriteId(Integer userId, String roomName) {
            this.userId   = userId;
            this.roomName = roomName;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof FavoriteId that)) return false;
            return Objects.equals(userId, that.userId) && Objects.equals(roomName, that.roomName);
        }

        @Override
        public int hashCode() { return Objects.hash(userId, roomName); }
    }
}
