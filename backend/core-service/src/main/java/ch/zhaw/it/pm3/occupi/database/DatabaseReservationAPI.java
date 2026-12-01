package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.ReservationEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.ReservationRepository;
import ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI;
import ch.zhaw.it.pm3.occupi.reservation.api.RoomReservation;
import ch.zhaw.it.pm3.occupi.reservation.api.TimeWindow;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Database-backed implementation of {@link ReservationAPI}.
 */
@Service
@Profile("prod")
public class DatabaseReservationAPI implements ReservationAPI {

    private final ReservationRepository reservationRepository;

    /**
     * Creates a new reservation API backed by the given JPA repository.
     *
     * @param reservationRepository the repository used to read and write reservation entities
     */
    public DatabaseReservationAPI(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomReservation> getReservations() {
        Map<String, List<TimeWindow>> reservationMap = new LinkedHashMap<>();

        reservationRepository.findAllByOrderByRoomIdAscStartTimeAsc().forEach(entity ->
                reservationMap.computeIfAbsent(entity.getRoomId(), key -> new ArrayList<>())
                        .add(new TimeWindow(entity.getStartTime(), entity.getEndTime()))
        );

        List<RoomReservation> result = new ArrayList<>();
        for (Map.Entry<String, List<TimeWindow>> entry : reservationMap.entrySet()) {
            result.add(new RoomReservation(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    @Override
    public void refresh() {
        // Database-backed reservations are read on demand and do not need an explicit refresh step.
    }

    /**
     * Adds a reservation to the database.
     *
     * @param roomId the room identifier
     * @param start  the start time
     * @param end    the end time
     */
    @Transactional
    public void addReservation(String roomId, LocalDateTime start, LocalDateTime end) {
        reservationRepository.save(new ReservationEntity(roomId, start, end));
    }
}
