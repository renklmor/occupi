package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI;
import ch.zhaw.it.pm3.occupi.reservation.api.TimeWindow;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping({"/api", "/api/v1"})
public class RoomReservationsController {

    private final ReservationAPI reservationAPI;

    public RoomReservationsController(ReservationAPI reservationAPI) {
        this.reservationAPI = reservationAPI;
    }

    @GetMapping("/rooms/{roomName}/reservations")
    public ResponseEntity<List<ReservationWindowDTO>> getRoomReservations(@PathVariable String roomName) {
        List<ReservationWindowDTO> windows = reservationAPI.getReservations().stream()
                .filter(r -> r.roomID().equals(roomName))
                .flatMap(r -> r.timeWindows().stream())
                .filter(tw -> tw.end().isAfter(LocalDateTime.now()))
                .sorted(Comparator.comparing(TimeWindow::start))
                .map(tw -> new ReservationWindowDTO(tw.start(), tw.end()))
                .toList();
        return ResponseEntity.ok(windows);
    }

    record ReservationWindowDTO(LocalDateTime start, LocalDateTime end) {}
}
