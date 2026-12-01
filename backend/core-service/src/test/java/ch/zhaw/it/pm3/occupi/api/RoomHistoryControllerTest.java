package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.history.api.HistoryAPI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomHistoryControllerTest {

    @Mock private BuildingController buildingController;
    @Mock private HistoryAPI historyAPI;

    private RoomHistoryController controller;
    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-05-18T10:30:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        controller = new RoomHistoryController(buildingController, fixedClock);
        lenient().when(buildingController.getHistoryAPI()).thenReturn(historyAPI);
    }

    @Test
    void getRoomHistory_returnsMappedEntries() {
        LocalDateTime t1 = LocalDateTime.of(2026, 4, 21, 10, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 4, 21, 11, 0);
        when(historyAPI.getRoomUsageHistory("O6.16")).thenReturn(Map.of(t1, 5, t2, 12));

        var response = controller.getRoomHistory("O6.16");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody())
                .anyMatch(e -> e.timestamp().equals(t1) && e.occupancy() == 5)
                .anyMatch(e -> e.timestamp().equals(t2) && e.occupancy() == 12);
    }

    @Test
    void getRoomHistory_emptyHistory_returnsEmptyList() {
        when(historyAPI.getRoomUsageHistory("UNKNOWN")).thenReturn(Map.of());

        var response = controller.getRoomHistory("UNKNOWN");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    void getRoomHistory_delegatesRoomNameToApi() {
        when(historyAPI.getRoomUsageHistory("O6.16")).thenReturn(Map.of());

        controller.getRoomHistory("O6.16");

        // verify the correct room ID is passed
        var inOrder = org.mockito.Mockito.inOrder(buildingController, historyAPI);
        inOrder.verify(buildingController).getHistoryAPI();
        inOrder.verify(historyAPI).getRoomUsageHistory("O6.16");
    }

    @Test
    void getDailyHistory_returnsRequestedNumberOfBucketsEndingToday() {
        when(historyAPI.getRoomUsageHistoryBetween(eq("O6.16"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(Map.of(
                        LocalDateTime.of(2026, 5, 17, 9, 0), 4,
                        LocalDateTime.of(2026, 5, 17, 10, 0), 10,
                        LocalDateTime.of(2026, 5, 18, 9, 0), 6
                ));

        var response = controller.getDailyHistory("O6.16", 3);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var buckets = response.getBody();
        assertThat(buckets).hasSize(3);
        assertThat(buckets.get(0).date()).isEqualTo("2026-05-16");
        assertThat(buckets.get(0).sampleCount()).isZero();
        assertThat(buckets.get(0).averageOccupancy()).isZero();
        assertThat(buckets.get(1).date()).isEqualTo("2026-05-17");
        assertThat(buckets.get(1).sampleCount()).isEqualTo(2);
        assertThat(buckets.get(1).averageOccupancy()).isEqualTo(7);
        assertThat(buckets.get(1).peakOccupancy()).isEqualTo(10);
        assertThat(buckets.get(2).date()).isEqualTo("2026-05-18");
        assertThat(buckets.get(2).averageOccupancy()).isEqualTo(6);
    }

    @Test
    void getDailyHistory_defaultsToSevenDaysWhenParamMissing() {
        when(historyAPI.getRoomUsageHistoryBetween(eq("O6.16"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(Map.of());

        var response = controller.getDailyHistory("O6.16", null);

        assertThat(response.getBody()).hasSize(7);
        assertThat(response.getBody().getLast().date()).isEqualTo("2026-05-18");
        assertThat(response.getBody().getFirst().date()).isEqualTo("2026-05-12");
    }

    @Test
    void getDailyHistory_capsDaysAtUpperLimit() {
        when(historyAPI.getRoomUsageHistoryBetween(eq("O6.16"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(Map.of());

        var response = controller.getDailyHistory("O6.16", 999);

        assertThat(response.getBody()).hasSize(31);
    }

    @Test
    void getHourlyHistory_returnsTwentyFourBucketsForGivenDate() {
        when(historyAPI.getRoomUsageHistoryBetween(eq("O6.16"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(Map.of(
                        LocalDateTime.of(2026, 5, 17, 9, 15), 3,
                        LocalDateTime.of(2026, 5, 17, 9, 45), 7,
                        LocalDateTime.of(2026, 5, 17, 14, 0), 12
                ));

        var response = controller.getHourlyHistory("O6.16", "2026-05-17");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var buckets = response.getBody();
        assertThat(buckets).hasSize(24);
        assertThat(buckets.get(0).hour()).isZero();
        assertThat(buckets.get(0).sampleCount()).isZero();
        assertThat(buckets.get(9).hour()).isEqualTo(9);
        assertThat(buckets.get(9).averageOccupancy()).isEqualTo(5);
        assertThat(buckets.get(9).peakOccupancy()).isEqualTo(7);
        assertThat(buckets.get(9).sampleCount()).isEqualTo(2);
        assertThat(buckets.get(14).averageOccupancy()).isEqualTo(12);
    }

    @Test
    void getHourlyHistory_invalidDateThrows() {
        assertThatThrownBy(() -> controller.getHourlyHistory("O6.16", "not-a-date"))
                .isInstanceOf(InvalidDateParameterException.class);
    }

    @Test
    void getHourlyHistory_missingDateDefaultsToToday() {
        when(historyAPI.getRoomUsageHistoryBetween(eq("O6.16"), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(Map.of());

        var response = controller.getHourlyHistory("O6.16", null);

        assertThat(response.getBody()).hasSize(24);
    }
}
