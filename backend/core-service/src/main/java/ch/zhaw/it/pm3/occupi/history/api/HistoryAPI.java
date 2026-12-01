package ch.zhaw.it.pm3.occupi.history.api;

import ch.zhaw.it.pm3.occupi.model.Room;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
/**
 * The {@code HistoryAPI} interface provides access to historical usage data
 * of {@link Room} instances.
 * <p>
 * Implementations of this interface are responsible for retrieving and
 * supplying information about how often a given room has been used over
 * time. This data can be leveraged for analytics, reporting, or optimizing
 * room utilization within a facility.
 * </p>
 *
 * <h2>Responsibilities:</h2>
 * <ul>
 *   <li>Provide room usage history mapped to specific dates.</li>
 *   <li>Ensure that returned usage data is consistent and reflects actual
 *       recorded usage.</li>
 *   <li>Enable consumers of this API to analyze trends in room utilization.</li>
 * </ul>
 */
@SuppressWarnings("InterfaceWithOnlyOneDirectInheritor")
public interface HistoryAPI {

    /**
     * Method to get Room usage History for a specific Room
     *
     * @param roomId the {@link Room} which usage history is requested for
     * @return a map containing the room usage history with dates as keys and usage counts as values
     */
    Map<LocalDateTime,Integer> getRoomUsageHistory(String roomId);

    /**
     * Returns the usage history for a room limited to the given time window.
     * The default implementation filters the full history map; concrete implementations may
     * override this with a more efficient bounded query.
     *
     * @param roomId the room to query
     * @param from   inclusive lower bound (timestamps strictly before {@code from} are excluded)
     * @param to     exclusive upper bound (timestamps at or after {@code to} are excluded)
     * @return ordered map of timestamps to occupancy counts within the window
     */
    default Map<LocalDateTime, Integer> getRoomUsageHistoryBetween(String roomId, LocalDateTime from, LocalDateTime to) {
        Map<LocalDateTime, Integer> result = new LinkedHashMap<>();
        getRoomUsageHistory(roomId).entrySet().stream()
                .filter(entry -> !entry.getKey().isBefore(from) && entry.getKey().isBefore(to))
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> result.put(entry.getKey(), entry.getValue()));
        return result;
    }
}