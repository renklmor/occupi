package ch.zhaw.it.pm3.occupi.database.jpa;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EventEntityTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 4, 1, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 4, 1, 12, 0);

    @Test
    void constructor_populatesAllFields() {
        EventEntity entity = new EventEntity(
                "Title", "Description", START, END, List.of("a", "b"), "owner@zhaw.ch");

        assertThat(entity.getTitle()).isEqualTo("Title");
        assertThat(entity.getDescription()).isEqualTo("Description");
        assertThat(entity.getStartDate()).isEqualTo(START);
        assertThat(entity.getEndDate()).isEqualTo(END);
        assertThat(entity.getTags()).containsExactly("a", "b");
        assertThat(entity.getContact()).isEqualTo("owner@zhaw.ch");
        assertThat(entity.getId()).isNull();
        assertThat(entity.getRoom()).isNull();
    }

    @Test
    void constructor_nullTags_defaultsToEmptyList() {
        EventEntity entity = new EventEntity(
                "Title", "Description", START, END, null, null);

        assertThat(entity.getTags()).isEmpty();
        assertThat(entity.getContact()).isNull();
    }

    @Test
    void constructor_copiesTagsIntoIndependentList() {
        List<String> original = new java.util.ArrayList<>(List.of("a"));
        EventEntity entity = new EventEntity("t", "d", START, END, original, null);

        original.add("b");

        assertThat(entity.getTags()).containsExactly("a");
    }

    @Test
    void setRoom_attachesOwningRoom() {
        EventEntity entity = new EventEntity("t", "d", START, END, List.of(), null);
        RoomEntity room = new RoomEntity("room", "floor", 0, 0, false, null, 0, 0, "", null);

        entity.setRoom(room);

        assertThat(entity.getRoom()).isSameAs(room);
    }
}
