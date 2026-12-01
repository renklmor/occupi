package ch.zhaw.it.pm3.occupi.rating;

import ch.zhaw.it.pm3.occupi.auth.UserEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * JPA entity representing a single user's rating of a room.
 *
 * <p>Each rating holds five criteria on a 1-5 scale: quietness, comfort,
 * brightness, air quality and temperature. A unique constraint on
 * ({@code room_id}, {@code user_id}) enforces at most one rating per user and
 * room; re-rating updates the existing row in place (see {@link #setScores}).
 * The aggregate per room (per-criterion averages and an overall score) is
 * computed in {@link RatingController} rather than stored.
 */
@Entity
@Table(
        name = "room_ratings",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_room_ratings_room_user",
                columnNames = {"room_id", "user_id"}
        )
)
public class RatingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private RoomEntity room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity author;

    @Column(nullable = false)
    private int quietness;

    @Column(nullable = false)
    private int comfort;

    @Column(nullable = false)
    private int brightness;

    @Column(name = "air_quality", nullable = false)
    private int airQuality;

    @Column(nullable = false)
    private int temperature;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected RatingEntity() { /* JPA */ }

    /**
     * Creates a new rating for the given room and author.
     *
     * @param room        the rated room
     * @param author      the user submitting the rating
     * @param quietness   quietness score (1&ndash;5)
     * @param comfort     comfort score (1&ndash;5)
     * @param brightness  brightness score (1&ndash;5)
     * @param airQuality  air-quality score (1&ndash;5)
     * @param temperature temperature score (1&ndash;5)
     */
    public RatingEntity(RoomEntity room, UserEntity author,
                        int quietness, int comfort, int brightness,
                        int airQuality, int temperature) {
        this.room = room;
        this.author = author;
        setScores(quietness, comfort, brightness, airQuality, temperature);
    }

    /**
     * Overwrites all five criteria and refreshes the modification timestamp.
     * Used when a user re-rates a room they have already rated.
     *
     * @param quietness   quietness score (1&ndash;5)
     * @param comfort     comfort score (1&ndash;5)
     * @param brightness  brightness score (1&ndash;5)
     * @param airQuality  air-quality score (1&ndash;5)
     * @param temperature temperature score (1&ndash;5)
     */
    public void setScores(int quietness, int comfort, int brightness,
                          int airQuality, int temperature) {
        this.quietness = quietness;
        this.comfort = comfort;
        this.brightness = brightness;
        this.airQuality = airQuality;
        this.temperature = temperature;
        this.updatedAt = LocalDateTime.now();
    }

    public Integer getId()              { return id; }
    public RoomEntity getRoom()         { return room; }
    public UserEntity getAuthor()       { return author; }
    public int getQuietness()           { return quietness; }
    public int getComfort()             { return comfort; }
    public int getBrightness()          { return brightness; }
    public int getAirQuality()          { return airQuality; }
    public int getTemperature()         { return temperature; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}