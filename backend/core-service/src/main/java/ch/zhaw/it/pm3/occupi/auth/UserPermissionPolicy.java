package ch.zhaw.it.pm3.occupi.auth;

/**
 * Centralizes user-permission visibility and mutation rules.
 * <p>
 * Standard admins can manage only USER and GUEST permission denials. Super
 * admins may also manage ADMIN users, but no actor may manage permissions for a
 * SUPER_ADMIN account.
 */
public class UserPermissionPolicy {

    /**
     * Determines whether {@code actor} can see {@code target} in the user
     * management list.
     *
     * @param actor authenticated user requesting the list
     * @param target user being listed
     * @return true when the target is visible to the actor
     */
    public boolean canViewUser(UserEntity actor, UserEntity target) {
        if (actor == null || target == null || !actor.isEnabled()) {
            return false;
        }
        if (actor.getRole().isSuperAdmin()) {
            return true;
        }
        if (actor.getRole() == UserRole.ADMIN) {
            return target.getRole() == UserRole.USER || target.getRole() == UserRole.GUEST;
        }
        return false;
    }

    /**
     * Determines whether {@code actor} can modify denied permissions for
     * {@code target}.
     *
     * @param actor authenticated user requesting the change
     * @param target user whose permissions would change
     * @return true when the permission mutation is authorized
     */
    public boolean canManagePermissions(UserEntity actor, UserEntity target) {
        if (actor == null || target == null || !actor.isEnabled()) {
            return false;
        }
        if (target.getRole().isSuperAdmin()) {
            return false;
        }
        if (actor.getRole() == UserRole.ADMIN) {
            return target.getRole() == UserRole.USER || target.getRole() == UserRole.GUEST;
        }
        if (actor.getRole().isSuperAdmin()) {
            return target.getRole() == UserRole.USER
                    || target.getRole() == UserRole.GUEST
                    || target.getRole() == UserRole.ADMIN;
        }
        return false;
    }
}
