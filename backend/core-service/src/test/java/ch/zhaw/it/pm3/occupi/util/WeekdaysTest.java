package ch.zhaw.it.pm3.occupi.util;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WeekdaysTest {

    @Test
    void getShortLabels_returnsAllSevenInOrder() {
        List<String> labels = Weekdays.getShortLabels();

        assertThat(labels).containsExactly("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So");
    }

    @Test
    void getFullLabel_returnsGermanFullName() {
        assertThat(Weekdays.MONDAY.getFullLabel()).isEqualTo("Montag");
        assertThat(Weekdays.TUESDAY.getFullLabel()).isEqualTo("Dienstag");
        assertThat(Weekdays.WEDNESDAY.getFullLabel()).isEqualTo("Mittwoch");
        assertThat(Weekdays.THURSDAY.getFullLabel()).isEqualTo("Donnerstag");
        assertThat(Weekdays.FRIDAY.getFullLabel()).isEqualTo("Freitag");
        assertThat(Weekdays.SATURDAY.getFullLabel()).isEqualTo("Samstag");
        assertThat(Weekdays.SUNDAY.getFullLabel()).isEqualTo("Sonntag");
    }

    @Test
    void fromDayOfWeek_mapsEachDayCorrectly() {
        assertThat(Weekdays.fromDayOfWeek(DayOfWeek.MONDAY)).isEqualTo(Weekdays.MONDAY);
        assertThat(Weekdays.fromDayOfWeek(DayOfWeek.TUESDAY)).isEqualTo(Weekdays.TUESDAY);
        assertThat(Weekdays.fromDayOfWeek(DayOfWeek.WEDNESDAY)).isEqualTo(Weekdays.WEDNESDAY);
        assertThat(Weekdays.fromDayOfWeek(DayOfWeek.THURSDAY)).isEqualTo(Weekdays.THURSDAY);
        assertThat(Weekdays.fromDayOfWeek(DayOfWeek.FRIDAY)).isEqualTo(Weekdays.FRIDAY);
        assertThat(Weekdays.fromDayOfWeek(DayOfWeek.SATURDAY)).isEqualTo(Weekdays.SATURDAY);
        assertThat(Weekdays.fromDayOfWeek(DayOfWeek.SUNDAY)).isEqualTo(Weekdays.SUNDAY);
    }

    @Test
    void fromDayOfWeek_nullInput_returnsNull() {
        assertThat(Weekdays.fromDayOfWeek(null)).isNull();
    }

    @Test
    void count_returnsSeven() {
        assertThat(Weekdays.count()).isEqualTo(7);
    }

    @Test
    void valueOf_resolvesEnumByName() {
        assertThat(Weekdays.valueOf("FRIDAY")).isEqualTo(Weekdays.FRIDAY);
    }
}
