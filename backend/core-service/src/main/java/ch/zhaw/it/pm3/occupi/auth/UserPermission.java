package ch.zhaw.it.pm3.occupi.auth;

/**
 * Negative user-level permission flags.
 * <p>
 * Permissions in this enum represent explicit denials; absence means the user
 * keeps the default capability.
 */
public enum UserPermission {
    /**
     * Blocks event creation for a specific user. Users without this denial keep
     * the default ability to create events according to the existing rules.
     */
    DENY_CREATE_EVENTS
}
