/**
 * Room occupancy prediction feature for the Occupi core-service.
 * <p>
 * Derives utilisation forecasts from real sensor history data, grouped into
 * one-hour slots for the next seven days. Predictions are based on historical
 * average occupancy for the same weekday and time slot.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.prediction.RoomPredictionService} – computes
 *       upcoming {@link ch.zhaw.it.pm3.occupi.prediction.PredictionSlot} forecasts
 *       for a given room using the {@link ch.zhaw.it.pm3.occupi.history.api.HistoryAPI}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.prediction.PredictionSlot} – a single time-slot
 *       prediction (start/end time + utilisation level)</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.prediction.UtilizationLevel} – enumeration:
 *       {@code LOW}, {@code MEDIUM}, {@code HIGH}</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.prediction.RoomPredictionResponse} – API response
 *       wrapper returned by the prediction endpoint</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.prediction.PredictionTargetNotFoundException} – thrown
 *       when no history exists for the requested room</li>
 * </ul>
 *
 * @see ch.zhaw.it.pm3.occupi.api.RoomPredictionController
 */
package ch.zhaw.it.pm3.occupi.prediction;
