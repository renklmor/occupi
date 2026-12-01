package ch.zhaw.it.pm3.occupi.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAdministrationControllerTest {

    @Mock private UserAdministrationService service;

    private UserAdministrationController controller;

    @BeforeEach
    void setUp() {
        controller = new UserAdministrationController(service);
    }

    @Test
    void listUsers_forwardsAuthenticationUsername() {
        Authentication auth = new UsernamePasswordAuthenticationToken("super@zhaw.ch", null);
        List<UserSummaryResponse> summaries = List.of(
                new UserSummaryResponse(1, "super@zhaw.ch", UserRole.SUPER_ADMIN, true, Set.of()));
        when(service.listUsers("super@zhaw.ch")).thenReturn(summaries);

        ResponseEntity<List<UserSummaryResponse>> response = controller.listUsers(auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(summaries);
    }

    @Test
    void listUsers_nullAuthentication_passesNullUsername() {
        when(service.listUsers(null)).thenReturn(List.of());

        ResponseEntity<List<UserSummaryResponse>> response = controller.listUsers(null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(service).listUsers(null);
    }

    @Test
    void removeAdmin_invokesService_returnsNoContent() {
        Authentication auth = new UsernamePasswordAuthenticationToken("super@zhaw.ch", null);

        ResponseEntity<Void> response = controller.removeAdmin(7, auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(service).removeAdmin("super@zhaw.ch", 7);
    }

    @Test
    void changeUserRole_validRequest_callsServiceWithParsedRole() {
        Authentication auth = new UsernamePasswordAuthenticationToken("super@zhaw.ch", null);

        ResponseEntity<Void> response = controller.changeUserRole(7,
                new ChangeUserRoleRequest("admin"), auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(service).changeUserRole("super@zhaw.ch", 7, UserRole.ADMIN);
    }

    @Test
    void changeUserRole_lowercaseAndPadded_acceptsAfterNormalization() {
        Authentication auth = new UsernamePasswordAuthenticationToken("super@zhaw.ch", null);

        controller.changeUserRole(7, new ChangeUserRoleRequest("  super_admin "), auth);

        verify(service).changeUserRole("super@zhaw.ch", 7, UserRole.SUPER_ADMIN);
    }

    @Test
    void changeUserRole_nullRequest_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserRole(7, null, null));
        verify(service, never()).changeUserRole(any(), any(), any());
    }

    @Test
    void changeUserRole_nullRoleField_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserRole(7, new ChangeUserRoleRequest(null), null));
        verify(service, never()).changeUserRole(any(), any(), any());
    }

    @Test
    void changeUserRole_blankRole_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserRole(7, new ChangeUserRoleRequest("   "), null));
    }

    @Test
    void changeUserRole_unknownRole_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserRole(7, new ChangeUserRoleRequest("PRESIDENT"), null));
    }

    @Test
    void changeUserEnabled_validRequest_callsServiceWithFlag() {
        Authentication auth = new UsernamePasswordAuthenticationToken("super@zhaw.ch", null);

        ResponseEntity<Void> response = controller.changeUserEnabled(7,
                new ChangeUserEnabledRequest(false), auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(service).changeUserEnabled("super@zhaw.ch", 7, false);
    }

    @Test
    void changeUserEnabled_nullRequest_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserEnabled(7, null, null));
        verify(service, never()).changeUserEnabled(any(), eq(7), any());
    }

    @Test
    void changeUserEnabled_nullFlag_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserEnabled(7,
                new ChangeUserEnabledRequest(null), null));
    }

    @Test
    void changeUserPermission_validRequest_callsServiceWithParsedPermission() {
        Authentication auth = new UsernamePasswordAuthenticationToken("super@zhaw.ch", null);

        ResponseEntity<Void> response = controller.changeUserPermission(7,
                new ChangeUserPermissionRequest("deny_create_events", true), auth);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(service).changeUserPermission("super@zhaw.ch", 7, UserPermission.DENY_CREATE_EVENTS, true);
    }

    @Test
    void changeUserPermission_nullRequest_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserPermission(7, null, null));
        verify(service, never()).changeUserPermission(any(), eq(7), any(), any());
    }

    @Test
    void changeUserPermission_unknownPermission_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserPermission(7,
                new ChangeUserPermissionRequest("CREATE_EVENTS", true), null));
    }

    @Test
    void changeUserPermission_nullDenied_throwsBadRequest() {
        assertBadRequest(() -> controller.changeUserPermission(7,
                new ChangeUserPermissionRequest("DENY_CREATE_EVENTS", null), null));
    }

    private static void assertBadRequest(org.assertj.core.api.ThrowableAssert.ThrowingCallable callable) {
        assertThatThrownBy(callable)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
