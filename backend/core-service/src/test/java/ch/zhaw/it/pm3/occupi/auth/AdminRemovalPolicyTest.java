package ch.zhaw.it.pm3.occupi.auth;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class AdminRemovalPolicyTest {

    private final AdminRemovalPolicy policy = new AdminRemovalPolicy();

    @Test
    void canRemoveAdmin_nullActor_returnsFalse() {
        assertThat(policy.canRemoveAdmin(null, user(2, UserRole.ADMIN, true), 1)).isFalse();
    }

    @Test
    void canRemoveAdmin_nullTarget_returnsFalse() {
        assertThat(policy.canRemoveAdmin(user(1, UserRole.SUPER_ADMIN, true), null, 1)).isFalse();
    }

    @Test
    void canRemoveAdmin_disabledActor_returnsFalse() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, false);
        UserEntity target = user(2, UserRole.ADMIN, true);

        assertThat(policy.canRemoveAdmin(actor, target, 1)).isFalse();
    }

    @Test
    void canRemoveAdmin_actorNotSuperAdmin_returnsFalse() {
        UserEntity actor = user(1, UserRole.ADMIN, true);
        UserEntity target = user(2, UserRole.ADMIN, true);

        assertThat(policy.canRemoveAdmin(actor, target, 1)).isFalse();
    }

    @Test
    void canRemoveAdmin_targetIsAdmin_returnsTrue() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.ADMIN, true);

        assertThat(policy.canRemoveAdmin(actor, target, 1)).isTrue();
    }

    @Test
    void canRemoveAdmin_targetIsRegularUser_returnsFalse() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.USER, true);

        assertThat(policy.canRemoveAdmin(actor, target, 1)).isFalse();
    }

    @Test
    void canRemoveAdmin_otherSuperAdmin_returnsFalse() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);
        UserEntity target = user(2, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canRemoveAdmin(actor, target, 2)).isFalse();
    }

    @Test
    void canRemoveAdmin_selfRemovalAllowedWhenOtherSuperAdminExists() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canRemoveAdmin(actor, actor, 2)).isTrue();
    }

    @Test
    void canRemoveAdmin_lastSuperAdminCannotSelfRemove() {
        UserEntity actor = user(1, UserRole.SUPER_ADMIN, true);

        assertThat(policy.canRemoveAdmin(actor, actor, 1)).isFalse();
    }

    private static UserEntity user(int id, UserRole role, boolean enabled) {
        UserEntity entity = new UserEntity("user" + id, "hash", role);
        entity.setEnabled(enabled);
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
