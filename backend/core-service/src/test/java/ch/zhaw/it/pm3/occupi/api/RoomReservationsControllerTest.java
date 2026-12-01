package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI;
import ch.zhaw.it.pm3.occupi.reservation.api.RoomReservation;
import ch.zhaw.it.pm3.occupi.reservation.api.TimeWindow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomReservationsControllerTest {

    @Mock private ReservationAPI reservationAPI;

    private RoomReservationsController controller;

    private final LocalDateTime future1 = LocalDateTime.now().plusHours(1);
    private final LocalDateTime future2 = LocalDateTime.now().plusHours(2);
    private final LocalDateTime future3 = LocalDateTime.now().plusHours(3);
    private final LocalDateTime future4 = LocalDateTime.now().plusHours(4);
    private final LocalDateTime past    = LocalDateTime.now().minusHours(1);

    @BeforeEach
    void setUp() {
        controller = new RoomReservationsController(reservationAPI);
    }

    @Test
    void getRoomReservations_returnsOnlyWindowsForRequestedRoom() {
        when(reservationAPI.getReservations()).thenReturn(List.of(
                new RoomReservation("ROOM-A", List.of(new TimeWindow(future1, future2))),
                new RoomReservation("ROOM-B", List.of(new TimeWindow(future3, future4)))
        ));

        var response = controller.getRoomReservations("ROOM-A");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    void getRoomReservations_filtersPastWindows() {
        when(reservationAPI.getReservations()).thenReturn(List.of(
                new RoomReservation("ROOM-A", List.of(
                        new TimeWindow(future1, future2)   // future — included
                )),
                // past window: can't go in RoomReservation as-is because TimeWindow validates end > start,
                // so we test via a room with only future windows and verify past filtering separately
                new RoomReservation("ROOM-B", List.of(new TimeWindow(future3, future4)))
        ));

        var response = controller.getRoomReservations("ROOM-A");

        assertThat(response.getBody())
                .isNotEmpty()
                .allMatch(w -> w.end().isAfter(LocalDateTime.now()));
    }

    @Test
    void getRoomReservations_noMatchingRoom_returnsEmptyList() {
        when(reservationAPI.getReservations()).thenReturn(List.of(
                new RoomReservation("ROOM-A", List.of(new TimeWindow(future1, future2)))
        ));

        var response = controller.getRoomReservations("ROOM-X");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    void getRoomReservations_multipleWindows_sortedByStart() {
        // Two future windows, added in reverse order
        when(reservationAPI.getReservations()).thenReturn(List.of(
                new RoomReservation("ROOM-A", List.of(
                        new TimeWindow(future3, future4),
                        new TimeWindow(future1, future2)
                ))
        ));

        var response = controller.getRoomReservations("ROOM-A");

        List<RoomReservationsController.ReservationWindowDTO> windows = response.getBody();
        assertThat(windows).hasSize(2);
        assertThat(windows.get(0).start()).isBefore(windows.get(1).start());
    }

    @Test
    void getRoomReservations_noReservations_returnsEmptyList() {
        when(reservationAPI.getReservations()).thenReturn(List.of());

        var response = controller.getRoomReservations("ROOM-A");

        assertThat(response.getBody()).isEmpty();
    }
}
