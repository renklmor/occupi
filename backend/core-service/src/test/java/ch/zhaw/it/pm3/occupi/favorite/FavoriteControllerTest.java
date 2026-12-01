package ch.zhaw.it.pm3.occupi.favorite;

import ch.zhaw.it.pm3.occupi.auth.UserEntity;
import ch.zhaw.it.pm3.occupi.auth.UserRepository;
import ch.zhaw.it.pm3.occupi.auth.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteControllerTest {

    @Mock private UserFavoriteRepository favoriteRepository;
    @Mock private UserRepository userRepository;

    private FavoriteController controller;

    @BeforeEach
    void setUp() {
        controller = new FavoriteController(favoriteRepository, userRepository);
    }

    // ── getFavorites ─────────────────────────────────────────────────────────

    @Test
    void getFavorites_authenticatedUser_returnsRoomNames() {
        Authentication auth = authenticated("alice");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user(42)));
        when(favoriteRepository.findByUserId(42)).thenReturn(List.of(
                new UserFavoriteEntity(42, "ZL_06.01"),
                new UserFavoriteEntity(42, "TW_01.02")));

        ResponseEntity<List<String>> response = controller.getFavorites(auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly("ZL_06.01", "TW_01.02");
    }

    @Test
    void getFavorites_nullAuth_returnsUnauthorized() {
        ResponseEntity<List<String>> response = controller.getFavorites(null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(favoriteRepository, never()).findByUserId(any());
    }

    @Test
    void getFavorites_unauthenticated_returnsUnauthorized() {
        Authentication auth = new UsernamePasswordAuthenticationToken("alice", null);
        // not authenticated until credentials present
        assertThat(auth.isAuthenticated()).isFalse();

        ResponseEntity<List<String>> response = controller.getFavorites(auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getFavorites_unknownUser_returnsUnauthorized() {
        Authentication auth = authenticated("alice");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.empty());

        ResponseEntity<List<String>> response = controller.getFavorites(auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // ── addFavorite ──────────────────────────────────────────────────────────

    @Test
    void addFavorite_newRoom_persistsAndReturnsStatus() {
        Authentication auth = authenticated("alice");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user(42)));
        when(favoriteRepository.existsByUserIdAndRoomName(42, "ZL_06.01")).thenReturn(false);

        ResponseEntity<Map<String, String>> response = controller.addFavorite("ZL_06.01", auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "added");
        verify(favoriteRepository).save(any(UserFavoriteEntity.class));
    }

    @Test
    void addFavorite_existingRoom_skipsPersistButReturnsAdded() {
        Authentication auth = authenticated("alice");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user(42)));
        when(favoriteRepository.existsByUserIdAndRoomName(42, "ZL_06.01")).thenReturn(true);

        ResponseEntity<Map<String, String>> response = controller.addFavorite("ZL_06.01", auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "added");
        verify(favoriteRepository, never()).save(any());
    }

    @Test
    void addFavorite_unauthenticated_returnsUnauthorized() {
        ResponseEntity<Map<String, String>> response = controller.addFavorite("ZL_06.01", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(favoriteRepository, never()).save(any());
    }

    // ── removeFavorite ───────────────────────────────────────────────────────

    @Test
    void removeFavorite_authenticated_invokesDelete() {
        Authentication auth = authenticated("alice");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user(42)));

        ResponseEntity<Map<String, String>> response = controller.removeFavorite("ZL_06.01", auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "removed");
        verify(favoriteRepository).deleteByUserIdAndRoomName(42, "ZL_06.01");
    }

    @Test
    void removeFavorite_unauthenticated_returnsUnauthorized() {
        ResponseEntity<Map<String, String>> response = controller.removeFavorite("ZL_06.01", null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(favoriteRepository, never()).deleteByUserIdAndRoomName(any(), any());
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private static Authentication authenticated(String username) {
        return new UsernamePasswordAuthenticationToken(username, "pw", List.of());
    }

    private static UserEntity user(int id) {
        UserEntity entity = new UserEntity("alice", "hash", UserRole.USER);
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
