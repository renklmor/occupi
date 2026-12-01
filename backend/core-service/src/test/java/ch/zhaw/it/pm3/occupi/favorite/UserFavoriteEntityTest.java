package ch.zhaw.it.pm3.occupi.favorite;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserFavoriteEntityTest {

    @Test
    void constructor_populatesUserIdAndRoomName() {
        UserFavoriteEntity entity = new UserFavoriteEntity(42, "ZL_06.01");

        assertThat(entity.getUserId()).isEqualTo(42);
        assertThat(entity.getRoomName()).isEqualTo("ZL_06.01");
    }

    @Test
    void favoriteId_equals_sameValuesAreEqual() {
        UserFavoriteEntity.FavoriteId a = new UserFavoriteEntity.FavoriteId(1, "room");
        UserFavoriteEntity.FavoriteId b = new UserFavoriteEntity.FavoriteId(1, "room");

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    void favoriteId_equals_differentUserIdNotEqual() {
        UserFavoriteEntity.FavoriteId a = new UserFavoriteEntity.FavoriteId(1, "room");
        UserFavoriteEntity.FavoriteId b = new UserFavoriteEntity.FavoriteId(2, "room");

        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void favoriteId_equals_differentRoomNameNotEqual() {
        UserFavoriteEntity.FavoriteId a = new UserFavoriteEntity.FavoriteId(1, "roomA");
        UserFavoriteEntity.FavoriteId b = new UserFavoriteEntity.FavoriteId(1, "roomB");

        assertThat(a).isNotEqualTo(b);
    }

    @Test
    @SuppressWarnings({"EqualsWithItself", "ConstantConditions"})
    void favoriteId_equals_sameReferenceIsEqual() {
        UserFavoriteEntity.FavoriteId id = new UserFavoriteEntity.FavoriteId(1, "room");

        assertThat(id.equals(id)).isTrue();
    }

    @Test
    @SuppressWarnings("ConstantConditions")
    void favoriteId_equals_differentTypeIsNotEqual() {
        UserFavoriteEntity.FavoriteId id = new UserFavoriteEntity.FavoriteId(1, "room");

        assertThat(id.equals("not-a-favoriteId")).isFalse();
        assertThat(id.equals(null)).isFalse();
    }

    @Test
    void favoriteId_defaultConstructor_fieldsAreNull() {
        UserFavoriteEntity.FavoriteId id = new UserFavoriteEntity.FavoriteId();
        UserFavoriteEntity.FavoriteId other = new UserFavoriteEntity.FavoriteId();

        assertThat(id).isEqualTo(other);
        assertThat(id.hashCode()).isEqualTo(other.hashCode());
    }
}
