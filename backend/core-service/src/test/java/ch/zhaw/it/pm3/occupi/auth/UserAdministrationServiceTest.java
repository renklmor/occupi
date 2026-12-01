package ch.zhaw.it.pm3.occupi.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAdministrationServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserPermissionService userPermissionService;

    private UserAdministrationService service;

    @BeforeEach
    void setUp() {
        service = new UserAdministrationService(userRepository, userPermissionService);
    }

    // ── listUsers ────────────────────────────────────────────────────────────

    @Test
    void listUsers_superAdminActor_returnsSummariesSortedById() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        UserEntity user2 = user(2, "b@zhaw.ch", UserRole.USER, true);
        UserEntity user3 = user(3, "c@zhaw.ch", UserRole.ADMIN, false);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findAll()).thenReturn(List.of(user3, actor, user2));
        when(userPermissionService.getPermissions(any(UserEntity.class))).thenReturn(Set.of());

        List<UserSummaryResponse> result = service.listUsers("super@zhaw.ch");

        assertThat(result).extracting(UserSummaryResponse::id).containsExactly(1, 2, 3);
        assertThat(result.get(0).username()).isEqualTo("super@zhaw.ch");
        assertThat(result.get(2).enabled()).isFalse();
    }

    @Test
    void listUsers_adminActor_returnsOnlyUserAndGuest() {
        UserEntity actor = user(1, "admin@zhaw.ch", UserRole.ADMIN, true);
        UserEntity user = user(2, "user@zhaw.ch", UserRole.USER, true);
        UserEntity guest = user(3, "guest@zhaw.ch", UserRole.GUEST, true);
        UserEntity admin = user(4, "other-admin@zhaw.ch", UserRole.ADMIN, true);
        UserEntity superAdmin = user(5, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        when(userRepository.findByUsername("admin@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findAll()).thenReturn(List.of(superAdmin, admin, guest, user, actor));
        when(userPermissionService.getPermissions(any(UserEntity.class))).thenReturn(Set.of());

        List<UserSummaryResponse> result = service.listUsers("admin@zhaw.ch");

        assertThat(result).extracting(UserSummaryResponse::role).containsExactly(UserRole.USER, UserRole.GUEST);
    }

    @Test
    void listUsers_blankActorUsername_throwsForbidden() {
        assertForbidden(() -> service.listUsers(""));
        assertForbidden(() -> service.listUsers(null));
    }

    @Test
    void listUsers_actorNotFound_throwsForbidden() {
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        assertForbidden(() -> service.listUsers("unknown"));
    }

    @Test
    void listUsers_actorDisabled_throwsForbidden() {
        UserEntity actor = user(1, "disabled@zhaw.ch", UserRole.SUPER_ADMIN, false);
        when(userRepository.findByUsername("disabled@zhaw.ch")).thenReturn(Optional.of(actor));

        assertForbidden(() -> service.listUsers("disabled@zhaw.ch"));
    }

    // ── removeAdmin ──────────────────────────────────────────────────────────

    @Test
    void removeAdmin_superAdminRemovingAdmin_deletes() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, "admin@zhaw.ch", UserRole.ADMIN, true);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true)).thenReturn(1L);

        service.removeAdmin("super@zhaw.ch", 2);

        verify(userRepository).delete(target);
    }

    @Test
    void removeAdmin_targetNotFound_throwsNotFound() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeAdmin("super@zhaw.ch", 99))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void removeAdmin_unauthorized_throwsForbidden() {
        UserEntity actor = user(1, "admin@zhaw.ch", UserRole.ADMIN, true);
        UserEntity target = user(2, "other@zhaw.ch", UserRole.ADMIN, true);
        when(userRepository.findByUsername("admin@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true)).thenReturn(1L);

        assertForbidden(() -> service.removeAdmin("admin@zhaw.ch", 2));
        verify(userRepository, never()).delete(any());
    }

    // ── changeUserRole ───────────────────────────────────────────────────────

    @Test
    void changeUserRole_validPromotion_persistsNewRole() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, "user@zhaw.ch", UserRole.USER, true);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true)).thenReturn(1L);

        service.changeUserRole("super@zhaw.ch", 2, UserRole.ADMIN);

        assertThat(target.getRole()).isEqualTo(UserRole.ADMIN);
        verify(userRepository).save(target);
    }

    @Test
    void changeUserRole_nullRole_throwsBadRequest() {
        assertThatThrownBy(() -> service.changeUserRole("super@zhaw.ch", 2, null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void changeUserRole_guestRole_throwsBadRequest() {
        assertThatThrownBy(() -> service.changeUserRole("super@zhaw.ch", 2, UserRole.GUEST))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void changeUserRole_unauthorized_throwsForbidden() {
        UserEntity actor = user(1, "admin@zhaw.ch", UserRole.ADMIN, true);
        UserEntity target = user(2, "user@zhaw.ch", UserRole.USER, true);
        when(userRepository.findByUsername("admin@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true)).thenReturn(1L);

        assertForbidden(() -> service.changeUserRole("admin@zhaw.ch", 2, UserRole.ADMIN));
        verify(userRepository, never()).save(any());
    }

    // ── changeUserEnabled ────────────────────────────────────────────────────

    @Test
    void changeUserEnabled_validDisable_persistsAndUpdates() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, "user@zhaw.ch", UserRole.USER, true);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true)).thenReturn(1L);

        service.changeUserEnabled("super@zhaw.ch", 2, false);

        assertThat(target.isEnabled()).isFalse();
        verify(userRepository).save(target);
    }

    @Test
    void changeUserEnabled_reEnableDisabledSuperAdmin_persistsAndUpdates() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, "disabled-super@zhaw.ch", UserRole.SUPER_ADMIN, false);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true)).thenReturn(1L);

        service.changeUserEnabled("super@zhaw.ch", 2, true);

        assertThat(target.isEnabled()).isTrue();
        verify(userRepository).save(target);
    }

    @Test
    void changeUserEnabled_disableSuperAdmin_throwsForbidden() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, "other-super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true)).thenReturn(2L);

        assertForbidden(() -> service.changeUserEnabled("super@zhaw.ch", 2, false));
        verify(userRepository, never()).save(any());
    }

    @Test
    void changeUserEnabled_nullEnabled_throwsBadRequest() {
        assertThatThrownBy(() -> service.changeUserEnabled("super@zhaw.ch", 2, null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void changeUserEnabled_unauthorized_throwsForbidden() {
        UserEntity actor = user(1, "user@zhaw.ch", UserRole.USER, true);
        UserEntity target = user(2, "other@zhaw.ch", UserRole.USER, true);
        when(userRepository.findByUsername("user@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(2)).thenReturn(Optional.of(target));
        when(userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true)).thenReturn(0L);

        assertForbidden(() -> service.changeUserEnabled("user@zhaw.ch", 2, false));
        verify(userRepository, never()).save(any());
    }

    @Test
    void changeUserEnabled_targetNotFound_throwsNotFound() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));
        when(userRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeUserEnabled("super@zhaw.ch", 99, false))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    @Test
    void changeUserPermission_validRequest_delegatesToPermissionService() {
        UserEntity actor = user(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true);
        when(userRepository.findByUsername("super@zhaw.ch")).thenReturn(Optional.of(actor));

        service.changeUserPermission("super@zhaw.ch", 2, UserPermission.DENY_CREATE_EVENTS, true);

        verify(userPermissionService).setPermissionDenied(actor, 2, UserPermission.DENY_CREATE_EVENTS, true);
    }

    @Test
    void changeUserPermission_nullPermission_throwsBadRequest() {
        assertThatThrownBy(() -> service.changeUserPermission("super@zhaw.ch", 2, null, true))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    private static UserEntity user(int id, String username, UserRole role, boolean enabled) {
        UserEntity entity = new UserEntity(username, "hash", role);
        entity.setEnabled(enabled);
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    private static void assertForbidden(org.assertj.core.api.ThrowableAssert.ThrowingCallable callable) {
        assertThatThrownBy(callable)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
