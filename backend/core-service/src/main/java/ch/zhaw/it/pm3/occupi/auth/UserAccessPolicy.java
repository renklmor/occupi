package ch.zhaw.it.pm3.occupi.auth;

/**
 * Centralizes authorization rules for enabling and disabling user access.
 * <p>
 * {@code enabled=false} disables login and authenticated API access while
 * keeping the user record in the database for traceability and later
 * investigation. Admins may manage only non-admin accounts; super admins may
 * manage users, guests, and standard admins. Super-admin accounts can be
 * re-enabled by another enabled super admin, but cannot be disabled here.
 */
public class UserAccessPolicy {

    /**
     * Determines whether {@code actor} may change the access state of
     * {@code target}.
     * <p>
     * Super-admin accounts cannot be disabled through the app. A disabled
     * super-admin account may be re-enabled by another enabled super admin.
     *
     * @param actor the authenticated user requesting the access change
     * @param target the user whose access would change
     * @param enabled requested access state
     * @param activeSuperAdminCount number of enabled users with SUPER_ADMIN role
     * @return {@code true} when changing enabled is authorized
     */
    public boolean canSetEnabled(UserEntity actor, UserEntity target, boolean enabled, long activeSuperAdminCount) {
        if (actor == null || target == null || !actor.isEnabled()) {
            return false;
        }

        if (actor.getRole() == UserRole.ADMIN) {
            return target.getRole() == UserRole.USER || target.getRole() == UserRole.GUEST;
        }

        if (!actor.getRole().isSuperAdmin()) {
            return false;
        }

        if (target.getRole().isSuperAdmin()) {
            return enabled;
        }

        return true;
    }
}
