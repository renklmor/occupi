package ch.zhaw.it.pm3.occupi.prediction;

import java.time.LocalDateTime;
import java.util.List;

/**
 * API payload for room occupancy prediction.
 *
 * @param buildingName     building full name
 * @param roomName         room name
 * @param seats            room capacity
 * @param method           prediction method identifier
 * @param generatedAt      timestamp when the prediction was generated
 * @param historyAvailable whether any historical data exists for the room
 * @param predictions      future prediction slots
 */
public record RoomPredictionResponse(
        String buildingName,
        String roomName,
        int seats,
        String method,
        LocalDateTime generatedAt,
        boolean historyAvailable,
        List<PredictionSlot> predictions
) {
}
