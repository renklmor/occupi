package ch.zhaw.it.pm3.occupi.comment;

import ch.zhaw.it.pm3.occupi.auth.UserEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "room_comments")
public class CommentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private RoomEntity room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserEntity author;

    @Column(nullable = false, length = 1000)
    private String content;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected CommentEntity() { /* JPA */ }

    public CommentEntity(RoomEntity room, UserEntity author, String content) {
        this.room = room;
        this.author = author;
        this.content = content;
    }

    public Integer getId()             { return id; }
    public RoomEntity getRoom()        { return room; }
    public UserEntity getAuthor()      { return author; }
    public String getContent()         { return content; }
    public LocalDateTime getCreatedAt(){ return createdAt; }

    public void setContent(String content) { this.content = content; }
}