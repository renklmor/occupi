package ch.zhaw.it.pm3.occupi.auth;

/**
 * Request body for changing a user's role from the administration UI.
 *
 * @param role requested role name; only USER, ADMIN, and SUPER_ADMIN are accepted
 */
public record ChangeUserRoleRequest(String role) {}
