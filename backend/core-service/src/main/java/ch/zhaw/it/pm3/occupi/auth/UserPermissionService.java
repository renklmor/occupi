package ch.zhaw.it.pm3.occupi.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

/**
 * Service for reading and mutating explicit user permission denials.
 * <p>
 * Event creation remains allowed by default. It is denied only when the user is
 * disabled or has {@link UserPermission#DENY_CREATE_EVENTS}.
 */
@Service
public class UserPermissionService {

    private final UserRepository userRepository;
    private final UserPermissionPolicy userPermissionPolicy = new UserPermissionPolicy();

    /**
     * @param userRepository repository used to load users and persist permission changes
     */
    public UserPermissionService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * @param user user whose permissions are requested
     * @return immutable set of denied permissions
     */
    @Transactional(readOnly = true)
    public Set<UserPermission> getPermissions(UserEntity user) {
        if (user == null) {
            return Set.of();
        }
        return Set.copyOf(user.getPermissions());
    }

    /**
     * Applies or removes a permission denial for a user.
     *
     * @param actor authenticated admin performing the change
     * @param targetId target user id
     * @param permission permission denial to mutate
     * @param denied true to apply the denial, false to remove it
     */
    @Transactional
    public void setPermissionDenied(UserEntity actor, Integer targetId, UserPermission permission, boolean denied) {
        if (permission == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        UserEntity target = userRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        if (!userPermissionPolicy.canManagePermissions(actor, target)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (denied) {
            target.addPermission(permission);
        } else {
            target.removePermission(permission);
        }
        userRepository.save(target);
    }

    /**
     * Checks whether a loaded user can create events.
     * <p>
     * Disabled users are always rejected, independently of their explicit
     * permission flags.
     *
     * @param user user to check
     * @return true when the user is enabled and not denied event creation
     */
    @Transactional(readOnly = true)
    public boolean canCreateEvents(UserEntity user) {
        return user != null
                && user.isEnabled()
                && !user.getPermissions().contains(UserPermission.DENY_CREATE_EVENTS);
    }

    /**
     * @param userId user id to check
     * @return true when the user is enabled and not denied event creation
     */
    @Transactional(readOnly = true)
    public boolean canCreateEvents(Integer userId) {
        return userRepository.findById(userId)
                .map(this::canCreateEvents)
                .orElse(false);
    }

    /**
     * @param username username to check
     * @return true when the user is enabled and not denied event creation
     */
    @Transactional(readOnly = true)
    public boolean canCreateEvents(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        return userRepository.findByUsername(username)
                .map(this::canCreateEvents)
                .orElse(false);
    }
}
