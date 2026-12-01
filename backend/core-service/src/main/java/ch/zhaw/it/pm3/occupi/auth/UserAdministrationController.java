package ch.zhaw.it.pm3.occupi.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * REST endpoints for admin user management.
 * <p>
 * The controller exposes user listing, role changes, access enable/disable,
 * permission denials, and the technical admin removal endpoint under both
 * supported admin prefixes.
 * Authorization and business rules are delegated to {@link UserAdministrationService}.
 */
@RestController
@RequestMapping({"/api/admin/users", "/api/v1/admin/users"})
public class UserAdministrationController {

    private final UserAdministrationService userAdministrationService;

    /**
     * @param userAdministrationService service that applies user administration rules
     */
    public UserAdministrationController(UserAdministrationService userAdministrationService) {
        this.userAdministrationService = userAdministrationService;
    }

    /**
     * Lists users for the management UI. The service layer limits visibility
     * according to the current admin role.
     *
     * @param authentication current Spring Security authentication
     * @return minimal user summaries
     */
    @GetMapping
    public ResponseEntity<List<UserSummaryResponse>> listUsers(Authentication authentication) {
        return ResponseEntity.ok(userAdministrationService.listUsers(actorUsername(authentication)));
    }

    /**
     * Deletes an admin through the technical removal endpoint.
     * <p>
     * The service protects standard admins from deleting admins, prevents
     * deleting other super admins, and protects the last active super admin.
     *
     * @param id target user id
     * @param authentication current Spring Security authentication
     * @return 204 when deletion succeeds
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeAdmin(@PathVariable Integer id, Authentication authentication) {
        userAdministrationService.removeAdmin(actorUsername(authentication), id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Changes a user's role to USER, ADMIN, or SUPER_ADMIN.
     *
     * @param id target user id
     * @param request request body containing the role name
     * @param authentication current Spring Security authentication
     * @return 204 when the role is changed
     */
    @PatchMapping("/{id}/role")
    public ResponseEntity<Void> changeUserRole(@PathVariable Integer id,
                                               @RequestBody ChangeUserRoleRequest request,
                                               Authentication authentication) {
        userAdministrationService.changeUserRole(actorUsername(authentication), id, parseRole(request));
        return ResponseEntity.noContent().build();
    }

    /**
     * Enables or disables access for a user without deleting the user record.
     *
     * @param id target user id
     * @param request request body containing the requested enabled state
     * @param authentication current Spring Security authentication
     * @return 204 when the access state is changed
     */
    @PatchMapping("/{id}/enabled")
    public ResponseEntity<Void> changeUserEnabled(@PathVariable Integer id,
                                                  @RequestBody ChangeUserEnabledRequest request,
                                                  Authentication authentication) {
        userAdministrationService.changeUserEnabled(actorUsername(authentication), id, parseEnabled(request));
        return ResponseEntity.noContent().build();
    }

    /**
     * Applies or removes a denied permission for a user.
     * <p>
     * This endpoint only manages explicit permission denials; it does not create
     * audit-log or misconduct records.
     *
     * @param id target user id
     * @param request request body containing permission and denied state
     * @param authentication current Spring Security authentication
     * @return 204 when the permission state is changed
     */
    @PatchMapping("/{id}/permissions")
    public ResponseEntity<Void> changeUserPermission(@PathVariable Integer id,
                                                     @RequestBody ChangeUserPermissionRequest request,
                                                     Authentication authentication) {
        userAdministrationService.changeUserPermission(
                actorUsername(authentication),
                id,
                parsePermission(request),
                parseDenied(request)
        );
        return ResponseEntity.noContent().build();
    }

    private String actorUsername(Authentication authentication) {
        return authentication == null ? null : authentication.getName();
    }

    private UserRole parseRole(ChangeUserRoleRequest request) {
        if (request == null || request.role() == null || request.role().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        try {
            return UserRole.valueOf(request.role().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private Boolean parseEnabled(ChangeUserEnabledRequest request) {
        if (request == null || request.enabled() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return request.enabled();
    }

    private UserPermission parsePermission(ChangeUserPermissionRequest request) {
        if (request == null || request.permission() == null || request.permission().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        try {
            return UserPermission.valueOf(request.permission().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private Boolean parseDenied(ChangeUserPermissionRequest request) {
        if (request == null || request.denied() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return request.denied();
    }
}
