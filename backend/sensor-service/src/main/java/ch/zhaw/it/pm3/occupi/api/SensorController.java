package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

/**
 * REST controller that exposes sensor occupancy data for diagnostics and monitoring.
 * This is an internal endpoint — it is not intended for direct browser access.
 * In production, access should be secured via the static bearer token ({@code sensor.api.token}).
 */
@RestController
@RequestMapping("/api/sensor")
@SuppressWarnings("HardcodedFileSeparator")
public class SensorController {

    private final SensorAPI sensorAPI;

    /**
     * @param sensorAPI sensor source abstraction used to query occupancy and known room IDs
     */
    public SensorController(SensorAPI sensorAPI) {
        this.sensorAPI = sensorAPI;
    }

    /**
     * Returns the current occupancy for the given room.
     *
     * @param roomId the room identifier
     * @return 200 with {@link RoomOccupancy}, or 404 if the room is unknown
     */
    @GetMapping("/occupancy/{roomId}")
    public ResponseEntity<RoomOccupancy> getOccupancy(@PathVariable String roomId) {
        Optional<RoomOccupancy> occupancy = sensorAPI.getOccupancy(roomId);

        ResponseEntity<RoomOccupancy> response = new ResponseEntity<>(HttpStatus.NOT_FOUND);

        if (occupancy.isPresent()) {
            response = ResponseEntity.ok(occupancy.get());
        }
        return response;

    }

    /**
     * Returns room IDs that currently have sensor data in the active backend.
     *
     * @return list of known room IDs
     */
    @GetMapping("/room-ids")
    public List<String> getKnownRoomIds() {
        return sensorAPI.getKnownRoomIds();
    }
}
