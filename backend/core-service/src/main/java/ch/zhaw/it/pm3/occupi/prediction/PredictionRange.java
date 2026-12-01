package ch.zhaw.it.pm3.occupi.prediction;

import java.util.Locale;

/**
 * Aggregation range for room occupancy predictions.
 *
 * <ul>
 *   <li>{@link #HOURLY} – 24 hourly slots covering tomorrow (0:00 .. 23:00).</li>
 *   <li>{@link #DAILY} – seven daily slots starting tomorrow; each slot averages the hourly
 *       predictions for that day.</li>
 *   <li>{@link #LEGACY} – the original behaviour returning three observed-time slots.</li>
 * </ul>
 */
public enum PredictionRange {
    HOURLY,
    DAILY,
    LEGACY;

    /**
     * Parses a {@link PredictionRange} from a (case-insensitive) string, falling back to {@link #LEGACY}.
     *
     * @param raw the user-supplied range; may be {@code null}
     * @return the matching range, or {@link #LEGACY} when {@code raw} is null or unknown
     */
    public static PredictionRange parseOrDefault(String raw) {
        if (raw == null || raw.isBlank()) {
            return LEGACY;
        }
        try {
            return PredictionRange.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return LEGACY;
        }
    }
}
