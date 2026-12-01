package ch.zhaw.it.pm3.occupi.sensors.raspberry;

import ch.zhaw.it.pm3.occupi.sensors.api.SensorWriterAPI;
import ch.zhaw.it.pm3.occupi.util.JsonReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

/**
 * Watches a server-side directory for JSON files delivered by the Raspberry Pi via SCP.
 * <p>
 * Every {@code sensor.poll-interval-ms} milliseconds this component lists all {@code *.json}
 * files in the configured incoming directory, parses each file as a list of {@link SensorPayload}
 * objects, persists every reading to the database, and moves successfully processed files
 * into a {@code processed/} sub-directory.
 * <p>
 * Expected JSON format (array of objects):
 * <pre>
 * [
 *   {
 *     "roomID": "ZL O3.01",
 *     "peopleInRoom": 12,
 *     "timestamp": "2026-04-12T14:30:00"
 *   }
 * ]
 * </pre>
 * The {@code timestamp} field is optional; if absent, the server's current time is used.
 * <p>
 * Only active under the {@code prod} Spring profile.
 */
@Component
@Profile("prod")
@SuppressWarnings("HardcodedFileSeparator")
public class RaspberryPiSensorWatcher {

    private static final Logger logger = LoggerFactory.getLogger(RaspberryPiSensorWatcher.class);

    private final SensorWriterAPI sensorWriterAPI;
    private final JsonReader<SensorPayload> jsonReader;
    private final Path watchDir;
    private final Path processedDir;

    /**
     * Creates the watcher, wires up the sensor persistence service, and ensures the watch
     * and processed directories exist on the filesystem.
     *
     * @param sensorWriterAPI the writer used to persist sensor readings
     * @param watchDirStr          directory path to watch for incoming JSON files
     *                             (configurable via {@code sensor.watch-dir}; default: {@code /var/occupi/sensor-data/incoming})
     * @throws IOException if the watch or processed directories cannot be created
     */
    public RaspberryPiSensorWatcher(
            SensorWriterAPI sensorWriterAPI,
            // Linux runner path used in production deployment.
            @Value("${sensor.watch-dir:/var/occupi/sensor-data/incoming}") String watchDirStr)
            throws IOException {
        this.sensorWriterAPI = sensorWriterAPI;
        this.jsonReader = new JsonReader<>(SensorPayload.class);
        this.watchDir = Paths.get(watchDirStr);
        this.processedDir = watchDir.resolve("processed");
        Files.createDirectories(watchDir);
        Files.createDirectories(processedDir);
        logger.info("RaspberryPiSensorWatcher watching: {}", watchDir.toAbsolutePath());
    }

    /**
     * Polls the incoming directory for new JSON files and processes them.
     * Runs at a fixed delay configured by {@code sensor.poll-interval-ms} (default: 60 000 ms).
     */
    @Scheduled(fixedDelayString = "${sensor.poll-interval-ms:60000}")
    void processIncomingFiles() {
        try (Stream<Path> files = Files.list(watchDir)) {
            files
                    .filter(this::isJsonRegularFile)
                    .forEach(this::processFile);
        } catch (IOException e) {
            logger.error("Failed to list sensor incoming directory {}: {}", watchDir, e.getMessage());
        }
    }

    /**
     * Parses a single JSON file, persists every reading, and moves the file to the processed directory.
     * On parse or persistence error the file is left in place so it can be re-tried or inspected.
     *
     * @param file path to the JSON file to process
     */
    private void processFile(Path file) {
        List<SensorPayload> readings = List.of();
        boolean parseSucceeded = false;
        try {
            readings = jsonReader.readValues(file);
            parseSucceeded = true;
        } catch (IOException e) {
            logger.error("Failed to parse sensor file {}: {}", file.getFileName(), e.getMessage());
        }

        if (parseSucceeded) {
            for (SensorPayload reading : readings) {
                String roomId = reading.roomID();
                if (roomId == null || roomId.isBlank()) {
                    logger.warn("Skipping entry in {} with missing roomID", file.getFileName());
                    continue;
                }
                if (reading.peopleInRoom() < 0) {
                    logger.warn("Skipping entry in {} with negative peopleInRoom for room {}", file.getFileName(), roomId);
                    continue;
                }
                sensorWriterAPI.insertReading(roomId, reading.peopleInRoom(), reading.timestamp());
                logger.info("Stored sensor reading: room='{}', people={}, timestamp={}",
                        roomId, reading.peopleInRoom(), reading.timestamp());
            }

            moveToProcessed(file);
        }
    }

    private boolean isJsonRegularFile(Path path) {
        Path fileNamePath = path.getFileName();
        String fileName = fileNamePath == null ? "" : fileNamePath.toString();
        return Files.isRegularFile(path) && fileName.endsWith(".json");
    }

    /**
     * Moves the processed file to the {@code processed/} sub-directory.
     * If a file with the same name already exists there it is replaced.
     *
     * @param file path to the file to move
     */
    private void moveToProcessed(Path file) {
        try {
            Files.move(file, processedDir.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            logger.error("Failed to move processed file {} to {}: {}", file.getFileName(), processedDir, e.getMessage());
        }
    }
}
