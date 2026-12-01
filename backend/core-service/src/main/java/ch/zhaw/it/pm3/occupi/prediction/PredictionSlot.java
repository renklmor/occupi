package ch.zhaw.it.pm3.occupi.prediction;

import java.time.LocalDateTime;

/**
 * Prediction data for a single future time slot.
 *
 * @param slotStart                   predicted slot start timestamp
 * @param predictedOccupancy          predicted people count
 * @param predictedUtilizationPercent predicted utilization of the room in percent
 * @param utilizationLevel            utilization bucket for the predicted slot
 * @param sampleSize                  number of historical entries used for this prediction
 */
public record PredictionSlot(
        LocalDateTime slotStart,
        int predictedOccupancy,
        int predictedUtilizationPercent,
        UtilizationLevel utilizationLevel,
        int sampleSize
) {
}
