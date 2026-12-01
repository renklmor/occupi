package ch.zhaw.it.pm3.occupi.comment;

import ch.zhaw.it.pm3.occupi.auth.UserEntity;
import ch.zhaw.it.pm3.occupi.auth.UserRepository;
import ch.zhaw.it.pm3.occupi.auth.UserRole;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping({"/api", "/api/v1"})
public class CommentController {

    private static final int MAX_LENGTH = 1000;

    private final ObjectProvider<CommentRepository> commentRepoProvider;
    private final ObjectProvider<RoomRepository>    roomRepoProvider;
    private final UserRepository userRepository;

    public CommentController(ObjectProvider<CommentRepository> commentRepoProvider,
                             ObjectProvider<RoomRepository> roomRepoProvider,
                             UserRepository userRepository) {
        this.commentRepoProvider = commentRepoProvider;
        this.roomRepoProvider    = roomRepoProvider;
        this.userRepository      = userRepository;
    }

    @GetMapping("/rooms/{roomName}/comments")
    @Transactional(readOnly = true)
    public ResponseEntity<List<CommentDTO>> getComments(@PathVariable String roomName) {
        CommentRepository repo = commentRepoProvider.getIfAvailable();
        if (repo == null) return ResponseEntity.ok(List.of()); // simulation fallback

        List<CommentDTO> dtos = repo.findByRoomNameOrdered(roomName).stream()
                .map(CommentDTO::from).toList();
        return ResponseEntity.ok(dtos);
    }

    @PostMapping("/rooms/{roomName}/comments")
    @Transactional
    public ResponseEntity<Object> addComment(@PathVariable String roomName,
                                             @RequestBody CreateCommentRequest req,
                                             Authentication auth) {
        if (req.content() == null || req.content().isBlank())
            return ResponseEntity.badRequest().body("Content is required");
        String content = req.content().strip();
        if (content.length() > MAX_LENGTH)
            return ResponseEntity.badRequest().body("Content too long (max " + MAX_LENGTH + ")");

        Optional<UserEntity> userOpt = resolveUser(auth);
        if (userOpt.isEmpty())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        CommentRepository commentRepo = commentRepoProvider.getIfAvailable();
        RoomRepository    roomRepo    = roomRepoProvider.getIfAvailable();
        if (commentRepo == null || roomRepo == null)
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Comments require database mode");

        Optional<RoomEntity> roomOpt = roomRepo.findByName(roomName);
        if (roomOpt.isEmpty())
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Room not found");

        CommentEntity saved = commentRepo.save(
                new CommentEntity(roomOpt.get(), userOpt.get(), content));
        return ResponseEntity.ok(CommentDTO.from(saved));
    }

    @DeleteMapping("/comments/{id}")
    @Transactional
    public ResponseEntity<Object> deleteComment(@PathVariable Integer id, Authentication auth) {
        Optional<UserEntity> userOpt = resolveUser(auth);
        if (userOpt.isEmpty())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        CommentRepository repo = commentRepoProvider.getIfAvailable();
        if (repo == null) return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();

        Optional<CommentEntity> commentOpt = repo.findById(id);
        if (commentOpt.isEmpty()) return ResponseEntity.notFound().build();

        CommentEntity comment = commentOpt.get();
        UserEntity caller = userOpt.get();
        boolean isOwner = comment.getAuthor() != null
                          && comment.getAuthor().getId().equals(caller.getId());
        boolean isAdmin = caller.getRole() == UserRole.ADMIN
                       || caller.getRole() == UserRole.SUPER_ADMIN;
        if (!isOwner && !isAdmin)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        repo.delete(comment);
        return ResponseEntity.noContent().build();
    }

    private Optional<UserEntity> resolveUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return Optional.empty();
        return userRepository.findByUsername(auth.getName());
    }

    record CommentDTO(Integer id, String content, String author, LocalDateTime createdAt) {
        static CommentDTO from(CommentEntity e) {
            return new CommentDTO(
                e.getId(),
                e.getContent(),
                e.getAuthor() != null ? e.getAuthor().getUsername() : null,
                e.getCreatedAt()
            );
        }
    }
    record CreateCommentRequest(String content) {}
}