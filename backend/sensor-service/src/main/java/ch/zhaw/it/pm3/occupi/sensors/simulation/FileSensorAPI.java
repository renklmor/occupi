package ch.zhaw.it.pm3.occupi.sensors.simulation;

import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.util.JsonReader;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * File-backed {@link SensorAPI} implementation.
 * <p>
 * This simulator reads occupancy snapshots from a given file.
 * It tries to load the resource from the classpath first
 * and falls back to the project path when running from source.
 * <p>
 * Each object is mapped to a {@code SensorEntry} and the first matching {@code roomID}
 * is converted into a {@link RoomOccupancy} value.
 * <p>
 * Error handling: IO and mapping errors are propagated as {@link java.io.IOException} to the caller,
 * allowing them to handle errors appropriately.
 */
public class FileSensorAPI implements SensorAPI {
    private final JsonReader<SensorEntry> jsonReader;
    private final AtomicReference<List<SensorEntry>> cachedEntries = new AtomicReference<>(List.of());
    private Path filePath;

    /**
     * Constructs an {@code FileSensorAPI} instance using a user-specified file path.
     * <p>
     * The constructor validates the provided path and attempts to locate the sensor data file.
     * If the specified path does not exist, it falls back to the default path
     * ({@code src/main/resources/jsonData/SensorData.json}).
     * <p>
     * A warning is logged to {@code System.err} if the fallback occurs.
     *
     * @param userFilePath              the path to the sensor data file (must not be null)
     * @throws FileNotFoundException    if neither the provided path nor the default path exists
     */
    public FileSensorAPI(Path userFilePath) throws IOException {
        this.jsonReader = new JsonReader<>(SensorEntry.class);
        setValidFilePath(userFilePath);
        this.cachedEntries.set(loadEntries());
    }

    @Override
    public void refresh() throws IOException {
        cachedEntries.set(loadEntries());
    }

    /**
     * Retrieves the occupancy data for a specific room from the cached sensor data.
     * <p>
     * This method searches through the cached sensor entries to find the first entry
     * matching the given room ID. If found, the entry is converted to a {@link RoomOccupancy} object.
     *
     * @param roomID the unique identifier of the room
     * @return an {@link Optional} containing the {@link RoomOccupancy} if found;
     *         empty if the room is unknown, or roomID is null or blank
     */
    @Override
    public Optional<RoomOccupancy> getOccupancy(String roomID) {
        if (roomID == null || roomID.isBlank()) {
            return Optional.empty();
        }
        return cachedEntries.get().stream()
                .filter(entry -> roomID.equals(entry.roomID))
                .findFirst()
                .map(this::toOccupancy);
    }

    @Override
    public List<String> getKnownRoomIds() {
        return cachedEntries.get().stream()
                .map(entry -> entry.roomID)
                .distinct()
                .sorted()
                .toList();
    }

    private void setValidFilePath(Path path) throws FileNotFoundException {
        if (Files.isRegularFile(path)) {
            this.filePath = path;
        } else {
            throw new FileNotFoundException("FileSensorAPI (sensors.api): sensor data file not found: " + path);
        }
    }

    private List<SensorEntry> loadEntries() throws IOException {
        return jsonReader.readValues(filePath);
    }

    private RoomOccupancy toOccupancy(SensorEntry entry) {
        return new RoomOccupancy(entry.roomID, entry.peopleInRoom);
    }

    private record SensorEntry(
            String roomID,
            int peopleInRoom
    ) {
    }
}
