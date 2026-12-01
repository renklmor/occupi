package ch.zhaw.it.pm3.occupi.auth;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class UserRolePolicyTest {

    private final UserRolePolicy policy = new UserRolePolicy();

    @Test
    void canChangeRole_nullActor_returnsFalse() {
        assertThat(policy.canChangeRole(null, user(2, UserRole.USER, true), UserRole.ADMIN, 1)).isFalse();
    }

    @Test
    void canChangeRole_nullTarget_returnsFalse() {
        assertThat(policy.canChangeRole(user(1, UserRole.SUPER_ADMIN, true), null, UserRole.ADMIN, 1)).isFalse();
    }

    @Test
    void canChangeRole_nullNewRole_returnsFalse() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canChangeRole(actor, target, null, 1)).isFalse();
    }

    @Test
    void canChangeRole_disabledActor_returnsFalse() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, false);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canChangeRole(actor, target, UserRole.ADMIN, 1)).isFalse();
    }

    @Test
    void canChangeRole_nonSuperAdminActor_returnsFalse() {
        UserEntity actor = user(1, UserRole.ADMIN, true);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canChangeRole(actor, target, UserRole.ADMIN, 1)).isFalse();
    }

    @Test
    void canChangeRole_assignGuestNotAllowed() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canChangeRole(actor, target, UserRole.GUEST, 1)).isFalse();
    }

    @Test
    void canChangeRole_superAdminCanPromoteUserToAdmin() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canChangeRole(actor, target, UserRole.ADMIN, 1)).isTrue();
    }

    @Test
    void canChangeRole_superAdminCanDemoteAdminToUser() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.ADMIN, true);

        assertThat(policy.canChangeRole(actor, target, UserRole.USER, 1)).isTrue();
    }

    @Test
    void canChangeRole_cannotDemoteOtherSuperAdmin() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canChangeRole(actor, target, UserRole.ADMIN, 2)).isFalse();
    }

    @Test
    void canChangeRole_canSelfDemoteWhenOtherSuperAdminRemains() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canChangeRole(actor, actor, UserRole.ADMIN, 2)).isTrue();
    }

    @Test
    void canChangeRole_cannotSelfDemoteWhenLastSuperAdmin() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canChangeRole(actor, actor, UserRole.ADMIN, 1)).isFalse();
    }

    @Test
    void canChangeRole_selfAssignSuperAdminAlwaysAllowed() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canChangeRole(actor, actor, UserRole.SUPER_ADMIN, 1)).isTrue();
    }

    private static UserEntity user(int id, UserRole role, boolean enabled) {
        UserEntity entity = new UserEntity("user" + id, "hash", role);
        entity.setEnabled(enabled);
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
