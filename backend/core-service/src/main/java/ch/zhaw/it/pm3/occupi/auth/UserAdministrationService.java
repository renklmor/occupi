package ch.zhaw.it.pm3.occupi.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

/**
 * Business service for privileged user administration actions.
 * <p>
 * The service keeps authorization checks in one place for listing users,
 * changing roles, disabling access, and the technical admin removal endpoint.
 * Disabling access is preferred over deletion because it blocks login while
 * preserving the user record for traceability.
 */
@SuppressWarnings("null")
@Service
public class UserAdministrationService {

    private final UserRepository userRepository;
    private final UserPermissionService userPermissionService;
    private final AdminRemovalPolicy adminRemovalPolicy = new AdminRemovalPolicy();
    private final UserRolePolicy userRolePolicy = new UserRolePolicy();
    private final UserAccessPolicy userAccessPolicy = new UserAccessPolicy();
    private final UserPermissionPolicy userPermissionPolicy = new UserPermissionPolicy();

    /**
     * @param userRepository repository used to load and update user records
     */
    public UserAdministrationService(UserRepository userRepository,
                                     UserPermissionService userPermissionService) {
        this.userRepository = userRepository;
        this.userPermissionService = userPermissionService;
    }

    /**
     * Lists visible users for the administration page without exposing
     * password hashes, verification tokens, or other sensitive fields.
     *
     * @param actorUsername username from the current authentication
     * @return user summaries sorted by id
     * @throws ResponseStatusException with 403 if the actor is not an enabled admin
     */
    @Transactional(readOnly = true)
    public List<UserSummaryResponse> listUsers(String actorUsername) {
        UserEntity actor = findActor(actorUsername);
        if (!actor.getRole().hasAdminPrivileges()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        return userRepository.findAll().stream()
                .filter(user -> userPermissionPolicy.canViewUser(actor, user))
                .sorted(Comparator.comparing(UserEntity::getId))
                .map(user -> new UserSummaryResponse(
                        user.getId(),
                        user.getUsername(),
                        user.getRole(),
                        user.isEnabled(),
                        userPermissionService.getPermissions(user)
                ))
                .toList();
    }

    /**
     * Deletes an admin account through the technical removal endpoint.
     * <p>
     * This is intentionally stricter than general user deletion: only admins or
     * allowed self-removal of a super admin are eligible, and the last active
     * super admin is protected. The UI uses disable/demotion as the primary
     * traceable management actions.
     *
     * @param actorUsername username from the current authentication
     * @param targetId id of the user to delete
     * @throws ResponseStatusException with 403 if unauthorized or 404 if the target does not exist
     */
    @Transactional
    public void removeAdmin(String actorUsername, Integer targetId) {
        UserEntity actor = findActor(actorUsername);
        UserEntity target = findTarget(targetId);
        long activeSuperAdminCount = activeSuperAdminCount();

        if (!adminRemovalPolicy.canRemoveAdmin(actor, target, activeSuperAdminCount)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        userRepository.delete(target);
    }

    /**
     * Changes a user's role when allowed by {@link UserRolePolicy}.
     * <p>
     * Only USER, ADMIN, and SUPER_ADMIN are manually assignable. A standard
     * ADMIN cannot change roles, cannot demote another ADMIN, and cannot remove
     * rights from a SUPER_ADMIN.
     *
     * @param actorUsername username from the current authentication
     * @param targetId id of the user to update
     * @param newRole requested new role
     * @throws ResponseStatusException with 400, 403, or 404 according to validation and authorization
     */
    @Transactional
    public void changeUserRole(String actorUsername, Integer targetId, UserRole newRole) {
        if (newRole == null || !newRole.isManuallyAssignable()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        UserEntity actor = findActor(actorUsername);
        UserEntity target = findTarget(targetId);
        long activeSuperAdminCount = activeSuperAdminCount();

        if (!userRolePolicy.canChangeRole(actor, target, newRole, activeSuperAdminCount)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        target.setRole(newRole);
        userRepository.save(target);
    }

    /**
     * Enables or disables user access while keeping the user row in the database.
     * <p>
     * Disabled users cannot log in and, when JWT filtering resolves users from
     * the database, existing tokens stop authenticating on subsequent requests.
     *
     * @param actorUsername username from the current authentication
     * @param targetId id of the user to update
     * @param enabled requested access state
     * @throws ResponseStatusException with 400, 403, or 404 according to validation and authorization
     */
    @Transactional
    public void changeUserEnabled(String actorUsername, Integer targetId, Boolean enabled) {
        if (enabled == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        UserEntity actor = findActor(actorUsername);
        UserEntity target = findTarget(targetId);
        long activeSuperAdminCount = activeSuperAdminCount();

        if (!userAccessPolicy.canSetEnabled(actor, target, enabled, activeSuperAdminCount)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        target.setEnabled(enabled);
        userRepository.save(target);
    }

    /**
     * Applies or removes a denied permission for a user.
     *
     * @param actorUsername username from the current authentication
     * @param targetId id of the user to update
     * @param permission denied permission flag
     * @param denied requested denied state
     * @throws ResponseStatusException with 400, 403, or 404 according to validation and authorization
     */
    @Transactional
    public void changeUserPermission(String actorUsername, Integer targetId, UserPermission permission, Boolean denied) {
        if (permission == null || denied == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        UserEntity actor = findActor(actorUsername);
        userPermissionService.setPermissionDenied(actor, targetId, permission, denied);
    }

    private UserEntity findActor(String username) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        UserEntity actor = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        if (!actor.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return actor;
    }

    private UserEntity findTarget(Integer targetId) {
        return userRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private long activeSuperAdminCount() {
        return userRepository.countByRoleAndEnabled(UserRole.SUPER_ADMIN, true);
    }
}
