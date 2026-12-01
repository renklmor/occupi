package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.prediction.PredictionRange;
import ch.zhaw.it.pm3.occupi.prediction.RoomPredictionResponse;
import ch.zhaw.it.pm3.occupi.prediction.RoomPredictionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for room occupancy prediction data.
 */
@RestController
@RequestMapping({"/api", "/api/v1"})
public class RoomPredictionController {

    private final RoomPredictionService roomPredictionService;

    /**
     * Creates a prediction controller with the required prediction service.
     *
     * @param roomPredictionService service used to build prediction responses
     */
    public RoomPredictionController(RoomPredictionService roomPredictionService) {
        this.roomPredictionService = roomPredictionService;
    }

    /**
     * Returns the occupancy forecast for a room in a building.
     *
     * The {@code range} query parameter selects the bucket granularity:
     * <ul>
     *   <li>{@code hourly} – 24 hourly slots covering tomorrow.</li>
     *   <li>{@code daily} – seven daily slots starting tomorrow.</li>
     *   <li>omitted – legacy behaviour returning three observed-time slots.</li>
     * </ul>
     *
     * @param buildingName building full name
     * @param roomName     room name
     * @param range        optional aggregation range
     * @return prediction response for the requested room
     */
    @GetMapping("/buildings/{buildingName}/rooms/{roomName}/prediction")
    public RoomPredictionResponse getRoomPrediction(
            @PathVariable String buildingName,
            @PathVariable String roomName,
            @RequestParam(name = "range", required = false) String range
    ) {
        return roomPredictionService.getRoomPrediction(buildingName, roomName, PredictionRange.parseOrDefault(range));
    }
}
