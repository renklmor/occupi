package ch.zhaw.it.pm3.occupi.auth;

import java.util.Objects;

/**
 * Centralizes authorization rules for manual user role changes.
 * <p>
 * Super admins can manage regular admins, including demoting an ADMIN to USER,
 * while standard admins can never change admin or super admin rights. Other
 * super admins are protected from demotion, and the last active super admin must
 * always remain in place.
 */
public class UserRolePolicy {

    /**
     * Determines whether {@code actor} may change {@code target}'s role.
     * <p>
     * Only enabled super admins can assign roles, GUEST cannot be assigned
     * manually, and a super admin can demote themself only if another active
     * super admin remains.
     *
     * @param actor the authenticated user requesting the change
     * @param target the user whose role would change
     * @param newRole the requested target role
     * @param activeSuperAdminCount number of enabled users with SUPER_ADMIN role
     * @return {@code true} when the role change is authorized
     */
    public boolean canChangeRole(UserEntity actor, UserEntity target, UserRole newRole, long activeSuperAdminCount) {
        if (actor == null || target == null || newRole == null || !actor.isEnabled()) {
            return false;
        }
        if (!actor.getRole().isSuperAdmin() || !newRole.isManuallyAssignable()) {
            return false;
        }
        if (target.getRole().isSuperAdmin()) {
            if (!Objects.equals(actor.getId(), target.getId())) {
                return false;
            }
            return newRole.isSuperAdmin() || activeSuperAdminCount > 1;
        }
        return true;
    }
}
