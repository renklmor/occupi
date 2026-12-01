package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.ReservationEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.ReservationRepository;
import ch.zhaw.it.pm3.occupi.reservation.api.RoomReservation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseReservationAPITest {

    @Mock
    private ReservationRepository reservationRepository;

    private DatabaseReservationAPI api;

    @BeforeEach
    void setUp() {
        api = new DatabaseReservationAPI(reservationRepository);
    }

    @Test
    void getReservations_groupsByRoom() {
        LocalDateTime start = LocalDateTime.of(2025, 6, 1, 10, 0);
        LocalDateTime end = LocalDateTime.of(2025, 6, 1, 12, 0);
        when(reservationRepository.findAllByOrderByRoomIdAscStartTimeAsc()).thenReturn(List.of(
                new ReservationEntity("R1", start, end),
                new ReservationEntity("R1", start.plusHours(2), end.plusHours(2)),
                new ReservationEntity("R2", start, end)
        ));

        List<RoomReservation> reservations = api.getReservations();

        assertEquals(2, reservations.size());
        assertEquals("R1", reservations.get(0).roomID());
        assertEquals(2, reservations.get(0).timeWindows().size());
        assertEquals("R2", reservations.get(1).roomID());
    }

    @Test
    void addReservation_persistsEntity() {
        LocalDateTime start = LocalDateTime.of(2025, 6, 1, 10, 0);
        LocalDateTime end = LocalDateTime.of(2025, 6, 1, 12, 0);

        api.addReservation("R1", start, end);

        verify(reservationRepository).save(any(ReservationEntity.class));
    }

    @Test
    void getReservations_emptyRepository_returnsEmptyList() {
        when(reservationRepository.findAllByOrderByRoomIdAscStartTimeAsc()).thenReturn(List.of());
        assertTrue(api.getReservations().isEmpty());
    }
}
