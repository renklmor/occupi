package ch.zhaw.it.pm3.occupi.favorite;

import ch.zhaw.it.pm3.occupi.auth.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST controller for managing a user's favourite rooms.
 *
 * <p>Exposes endpoints under {@code /api/favorites} and {@code /api/v1/favorites}
 * to retrieve, add, and remove favourite rooms for the authenticated user.
 */
@RestController
@RequestMapping({"/api/favorites", "/api/v1/favorites"})
public class FavoriteController {

    private final UserFavoriteRepository favoriteRepository;
    private final UserRepository userRepository;

    /**
     * @param favoriteRepository repository for persisting favourite entries
     * @param userRepository     repository used to resolve the authenticated user's ID
     */
    public FavoriteController(UserFavoriteRepository favoriteRepository,
                              UserRepository userRepository) {
        this.favoriteRepository = favoriteRepository;
        this.userRepository     = userRepository;
    }

    /**
     * Returns the list of room names that the authenticated user has marked as favourite.
     *
     * @param auth the current authentication principal
     * @return {@code 200 OK} with a list of room name strings,
     *         or {@code 401 Unauthorized} if the user is not authenticated
     */
    @GetMapping
    public ResponseEntity<List<String>> getFavorites(Authentication auth) {
        return resolveUserId(auth)
                .map(userId -> ResponseEntity.ok(
                        favoriteRepository.findByUserId(userId)
                                .stream()
                                .map(UserFavoriteEntity::getRoomName)
                                .toList()
                ))
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    /**
     * Adds a room to the authenticated user's favourites.
     * If the room is already a favourite, the request is silently ignored.
     *
     * @param roomName the name of the room to add
     * @param auth     the current authentication principal
     * @return {@code 200 OK} with {@code {"status": "added"}},
     *         or {@code 401 Unauthorized} if the user is not authenticated
     */
    @PostMapping("/{roomName}")
    public ResponseEntity<Map<String, String>> addFavorite(@PathVariable String roomName,
                                                           Authentication auth) {
        return resolveUserId(auth)
                .map(userId -> {
                    if (!favoriteRepository.existsByUserIdAndRoomName(userId, roomName)) {
                        favoriteRepository.save(new UserFavoriteEntity(userId, roomName));
                    }
                    return ResponseEntity.ok(Map.of("status", "added"));
                })
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    /**
     * Removes a room from the authenticated user's favourites.
     * If the room is not a favourite, the request is silently ignored.
     *
     * @param roomName the name of the room to remove
     * @param auth     the current authentication principal
     * @return {@code 200 OK} with {@code {"status": "removed"}},
     *         or {@code 401 Unauthorized} if the user is not authenticated
     */
    @DeleteMapping("/{roomName}")
    public ResponseEntity<Map<String, String>> removeFavorite(@PathVariable String roomName,
                                                              Authentication auth) {
        return resolveUserId(auth)
                .map(userId -> {
                    favoriteRepository.deleteByUserIdAndRoomName(userId, roomName);
                    return ResponseEntity.ok(Map.of("status", "removed"));
                })
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    /**
     * Resolves the numeric user ID from the given authentication principal.
     *
     * @param auth the current authentication principal, may be {@code null}
     * @return an {@link java.util.Optional} containing the user ID,
     *         or empty if the principal is {@code null}, unauthenticated, or not found
     */
    private java.util.Optional<Integer> resolveUserId(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return java.util.Optional.empty();
        String username = auth.getName();
        return userRepository.findByUsername(username).map(u -> u.getId());
    }
}
