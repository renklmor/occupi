package ch.zhaw.it.pm3.occupi.auth;

/**
 * Defines the roles used for authentication and authorization.
 * <p>
 * {@link #SUPER_ADMIN} intentionally has every standard admin privilege and adds
 * the ability to manage administrator access. {@link #GUEST} is a system role
 * and is therefore excluded from manual role assignment.
 */
public enum UserRole {
    GUEST,
    USER,
    ADMIN,
    SUPER_ADMIN;

    /**
     * Indicates whether the role can pass endpoints guarded by the ADMIN role.
     * Super admins inherit admin privileges so they can use the existing admin
     * surface without duplicating security rules.
     *
     * @return {@code true} for ADMIN and SUPER_ADMIN
     */
    public boolean hasAdminPrivileges() {
        return this == ADMIN || this == SUPER_ADMIN;
    }

    /**
     * @return {@code true} when this role is SUPER_ADMIN
     */
    public boolean isSuperAdmin() {
        return this == SUPER_ADMIN;
    }

    /**
     * Indicates whether this role may be selected manually in user management.
     * GUEST is excluded because it represents the built-in guest account rather
     * than a role that administrators should assign to regular users.
     *
     * @return {@code true} for USER, ADMIN, and SUPER_ADMIN
     */
    public boolean isManuallyAssignable() {
        return this == USER || this == ADMIN || this == SUPER_ADMIN;
    }
}
