package ch.zhaw.it.pm3.occupi.auth;

/**
 * Request body for setting or clearing a user permission denial.
 * <p>
 * {@code denied=true} applies the negative permission flag; {@code denied=false}
 * removes it and restores the default behavior.
 *
 * @param permission denied permission flag name
 * @param denied whether the denial should be applied or removed
 */
public record ChangeUserPermissionRequest(String permission, Boolean denied) {}
