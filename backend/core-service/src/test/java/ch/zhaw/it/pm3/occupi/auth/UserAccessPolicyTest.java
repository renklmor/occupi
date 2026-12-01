package ch.zhaw.it.pm3.occupi.auth;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class UserAccessPolicyTest {

    private final UserAccessPolicy policy = new UserAccessPolicy();

    @Test
    void canSetEnabled_nullActor_returnsFalse() {
        assertThat(policy.canSetEnabled(null, user(1, UserRole.USER, true), false, 1)).isFalse();
    }

    @Test
    void canSetEnabled_nullTarget_returnsFalse() {
        assertThat(policy.canSetEnabled(user(1, UserRole.SUPER_ADMIN, true), null, false, 1)).isFalse();
    }

    @Test
    void canSetEnabled_disabledActor_returnsFalse() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, false);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canSetEnabled(actor, target, false, 1)).isFalse();
    }

    @Test
    void canSetEnabled_adminCanDisableUser() {
        UserEntity actor = user(1, UserRole.ADMIN, true);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canSetEnabled(actor, target, false, 1)).isTrue();
    }

    @Test
    void canSetEnabled_adminCanDisableGuest() {
        UserEntity actor = user(1, UserRole.ADMIN, true);
        UserEntity target = user(2, UserRole.GUEST, true);

        assertThat(policy.canSetEnabled(actor, target, false, 1)).isTrue();
    }

    @Test
    void canSetEnabled_adminCannotDisableAdmin() {
        UserEntity actor = user(1, UserRole.ADMIN, true);
        UserEntity target = user(2, UserRole.ADMIN, true);

        assertThat(policy.canSetEnabled(actor, target, false, 1)).isFalse();
    }

    @Test
    void canSetEnabled_adminCannotDisableSuperAdmin() {
        UserEntity actor = user(1, UserRole.ADMIN, true);
        UserEntity target = user(2, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canSetEnabled(actor, target, false, 1)).isFalse();
    }

    @Test
    void canSetEnabled_userActor_returnsFalse() {
        UserEntity actor = user(1, UserRole.USER, true);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canSetEnabled(actor, target, false, 1)).isFalse();
    }

    @Test
    void canSetEnabled_superAdminCanDisableNonSuperAdmin() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.ADMIN, true);

        assertThat(policy.canSetEnabled(actor, target, false, 2)).isTrue();
    }

    @Test
    void canSetEnabled_superAdminCannotDisableOtherSuperAdmin() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canSetEnabled(actor, target, false, 2)).isFalse();
    }

    @Test
    void canSetEnabled_superAdminCannotDisableSelfEvenWhenOtherSuperAdminExists() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canSetEnabled(actor, actor, false, 2)).isFalse();
    }

    @Test
    void canSetEnabled_superAdminCannotDisableSelfWhenLastActive() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canSetEnabled(actor, actor, false, 1)).isFalse();
    }

    @Test
    void canSetEnabled_superAdminCanReEnableDisabledSuperAdmin() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.SUPER_ADMIN, false);

        assertThat(policy.canSetEnabled(actor, target, true, 1)).isTrue();
    }

    private static UserEntity user(int id, UserRole role, boolean enabled) {
        UserEntity entity = new UserEntity("user" + id, "hash", role);
        entity.setEnabled(enabled);
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
