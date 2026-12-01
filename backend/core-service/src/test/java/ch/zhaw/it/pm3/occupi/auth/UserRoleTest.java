package ch.zhaw.it.pm3.occupi.auth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserRoleTest {

    @Test
    void hasAdminPrivileges_trueForAdminAndSuperAdmin() {
        assertThat(UserRole.ADMIN.hasAdminPrivileges()).isTrue();
        assertThat(UserRole.SUPER_ADMIN.hasAdminPrivileges()).isTrue();
    }

    @Test
    void hasAdminPrivileges_falseForUserAndGuest() {
        assertThat(UserRole.USER.hasAdminPrivileges()).isFalse();
        assertThat(UserRole.GUEST.hasAdminPrivileges()).isFalse();
    }

    @Test
    void isSuperAdmin_onlyTrueForSuperAdmin() {
        assertThat(UserRole.SUPER_ADMIN.isSuperAdmin()).isTrue();
        assertThat(UserRole.ADMIN.isSuperAdmin()).isFalse();
        assertThat(UserRole.USER.isSuperAdmin()).isFalse();
        assertThat(UserRole.GUEST.isSuperAdmin()).isFalse();
    }

    @Test
    void isManuallyAssignable_excludesGuest() {
        assertThat(UserRole.USER.isManuallyAssignable()).isTrue();
        assertThat(UserRole.ADMIN.isManuallyAssignable()).isTrue();
        assertThat(UserRole.SUPER_ADMIN.isManuallyAssignable()).isTrue();
        assertThat(UserRole.GUEST.isManuallyAssignable()).isFalse();
    }
}
