package ch.zhaw.it.pm3.occupi.auth;

import java.util.Set;

/**
 * Minimal user representation returned to the administration UI.
 * <p>
 * Sensitive fields such as password hashes, verification tokens, and JWT data
 * are intentionally excluded.
 *
 * @param id user id
 * @param username unique login name
 * @param role current role
 * @param enabled whether the account can authenticate
 * @param permissions explicit permission denials applied to the user
 */
public record UserSummaryResponse(Integer id, String username, UserRole role, boolean enabled,
                                  Set<UserPermission> permissions) {}
