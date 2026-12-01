package ch.zhaw.it.pm3.occupi.database.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * JPA entity representing a sensor reading row in the {@code sensor_readings_real_test} table.
 * Each row captures how many people were detected in a given room at a point in time.
 */
@Entity
@Table(name = "sensor_readings_real_test")
public class SensorReadingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "room_id", nullable = false)
    private String roomId;

    @Column(name = "people_in_room", nullable = false)
    private int peopleInRoom;

    @Column(name = "recorded_at")
    private LocalDateTime recordedAt;

    protected SensorReadingEntity() {
        // JPA
    }

    /**
     * Creates a reading with the server timestamp assigned at persist time via {@link #prePersist()}.
     *
     * @param roomId       the room identifier
     * @param peopleInRoom number of people detected in the room
     */
    public SensorReadingEntity(String roomId, int peopleInRoom) {
        this.roomId = roomId;
        this.peopleInRoom = peopleInRoom;
    }

    /**
     * Creates a reading with an explicit timestamp (e.g. as reported by the Raspberry Pi).
     * The {@link #prePersist()} callback will not overwrite a non-null {@code recordedAt}.
     *
     * @param roomId        the room identifier
     * @param peopleInRoom  number of people in the room
     * @param recordedAt    timestamp of the reading; may be null (server time is used as fallback)
     */
    public SensorReadingEntity(String roomId, int peopleInRoom, LocalDateTime recordedAt) {
        this.roomId = roomId;
        this.peopleInRoom = peopleInRoom;
        this.recordedAt = recordedAt;
    }

    @PrePersist
    void prePersist() {
        if (recordedAt == null) {
            recordedAt = LocalDateTime.now();
        }
    }

    public Integer getId() { return id; }
    public String getRoomId() { return roomId; }
    public int getPeopleInRoom() { return peopleInRoom; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
}
