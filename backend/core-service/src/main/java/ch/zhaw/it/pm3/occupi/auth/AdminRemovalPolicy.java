package ch.zhaw.it.pm3.occupi.auth;

import java.util.Objects;

/**
 * Centralizes authorization rules for removing administrator accounts.
 * <p>
 * Deletion is kept as a technical destructive operation. The normal way to keep
 * traceability is to demote or disable an admin, but this policy still protects
 * super admins and the last active super admin when the delete endpoint is used.
 */
public class AdminRemovalPolicy {

    /**
     * Determines whether {@code actor} may delete {@code target} through the
     * administrator removal endpoint.
     * <p>
     * Only enabled super admins may delete standard admins. Super admins may not
     * delete other super admins, and self-removal is allowed only while at least
     * one other active super admin remains.
     *
     * @param actor the authenticated user requesting the removal
     * @param target the user that would be removed
     * @param activeSuperAdminCount number of enabled users with SUPER_ADMIN role
     * @return {@code true} when removal is authorized
     */
    public boolean canRemoveAdmin(UserEntity actor, UserEntity target, long activeSuperAdminCount) {
        if (actor == null || target == null || !actor.isEnabled() || !actor.getRole().isSuperAdmin()) {
            return false;
        }

        if (target.getRole() == UserRole.ADMIN) {
            return true;
        }

        if (target.getRole().isSuperAdmin()) {
            return Objects.equals(actor.getId(), target.getId()) && activeSuperAdminCount > 1;
        }

        return false;
    }
}
