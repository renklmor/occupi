package ch.zhaw.it.pm3.occupi.comment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CommentRepository extends JpaRepository<CommentEntity, Integer> {

    @Query("SELECT c FROM CommentEntity c LEFT JOIN FETCH c.author " +
           "WHERE c.room.name = :roomName ORDER BY c.createdAt DESC")
    List<CommentEntity> findByRoomNameOrdered(@Param("roomName") String roomName);
}