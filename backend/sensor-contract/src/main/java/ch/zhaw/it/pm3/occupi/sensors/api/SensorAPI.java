package ch.zhaw.it.pm3.occupi.sensors.api;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * API abstraction for accessing sensor data for the occupancy of rooms.
 * <p>
 * Implementations may provide real hardware adapters, external service clients, or simulators.
 */
@SuppressWarnings("InterfaceWithOnlyOneDirectInheritor")
public interface SensorAPI {
    /**
     * Returns occupancy details for the given room.
     *
     * Contract: implementations must return {@link Optional#empty()} for null or blank
     * {@code roomID} — they must never throw an unchecked exception for these inputs.
     *
     * @param roomID the identifier of the room to query
     * @return an Optional containing the occupancy if the room is known; empty if unknown,
     *         null, or blank
     */
    Optional<RoomOccupancy> getOccupancy(String roomID);

    /**
     * Returns room identifiers for which this sensor source has data.
     *
     * @return list of room IDs; empty when no data is available
     */
    List<String> getKnownRoomIds();

    /**
     * Reloads the sensor source if the implementation uses a cached backing store.
     *
     * @throws IOException if the underlying data source cannot be refreshed
     */
    void refresh() throws IOException;
}


