package ch.zhaw.it.pm3.occupi.auth;

/**
 * Request body for enabling or disabling user access.
 * <p>
 * {@code enabled=false} blocks login and authenticated requests while keeping
 * the user record in the database for traceability.
 *
 * @param enabled requested access state
 */
public record ChangeUserEnabledRequest(Boolean enabled) {}
