package ch.zhaw.it.pm3.occupi.config;
import ch.zhaw.it.pm3.occupi.history.api.HistoryAPI;
import ch.zhaw.it.pm3.occupi.history.simulation.FileHistoryAPI;
import ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI;
import ch.zhaw.it.pm3.occupi.reservation.simulation.FileReservationAPI;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.sensors.simulation.FileSensorAPI;
import ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI;
import ch.zhaw.it.pm3.occupi.storage.FileBuildingStorageAPI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;

/**
 * Spring configuration that wires file-backed API implementations when the
 * {@code simulation} profile is active.
 * <p>
 * Each bean extracts the corresponding JSON resource from the classpath into a
 * temporary file so that the file-based API implementations can read and write it
 * without unpacking concerns.
 */
@Configuration
@Profile("simulation")
public class SimulationConfig {

    /**
     * @return file-backed building storage seeded from the classpath JSON resource
     * @throws IOException if the resource cannot be extracted to a temp file
     */
    @Bean
    public BuildingStorageAPI buildingStorageAPI() throws IOException {
        Path path = extractResourceToTemp("jsonData/buildingData/BuildingData.json");
        return new FileBuildingStorageAPI(path);
    }

    /**
     * @return file-backed reservation API seeded from the classpath JSON resource
     * @throws IOException if the resource cannot be extracted to a temp file
     */
    @Bean
    public ReservationAPI reservationAPI() throws IOException {
        Path path = extractResourceToTemp("jsonData/reservationData/ReservationData.json");
        return new FileReservationAPI(path);
    }

    /**
     * @return file-backed sensor API seeded from the classpath JSON resource
     * @throws IOException if the resource cannot be extracted to a temp file
     */
    @Bean
    public SensorAPI sensorAPI() throws IOException {
        Path path = extractResourceToTemp("jsonData/sensorData/SensorData.json");
        return new FileSensorAPI(path);
    }

    /**
     * @return file-backed history API seeded from the classpath JSON resource
     * @throws IOException if the resource cannot be extracted to a temp file
     */
    @Bean
    public HistoryAPI historyAPI() throws IOException {
        Path path = extractResourceToTemp("jsonData/historyData/HistoryData.json");
        return new FileHistoryAPI(path);
    }

    /**
     * Private per-JVM scratch directory used as the parent of every extracted
     * resource. Created with owner-only permissions on POSIX so files inside are
     * not exposed in a publicly writable directory.
     */
    private static final Path PRIVATE_TEMP_DIR = createPrivateTempDir();

    private static Path createPrivateTempDir() {
        try {
            Path dir = createOwnerOnlyTempDirectory("occupi-");
            dir.toFile().deleteOnExit();
            return dir;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create private temp directory", e);
        }
    }

    private static Path createOwnerOnlyTempDirectory(String prefix) throws IOException {
        try {
            FileAttribute<Set<PosixFilePermission>> ownerOnly =
                    PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------"));
            return Files.createTempDirectory(prefix, ownerOnly);
        } catch (UnsupportedOperationException e) {
            // Non-POSIX FS (e.g. Windows): system temp is already per-user there.
            return Files.createTempDirectory(prefix);
        }
    }

    /**
     * Extracts a classpath resource to a temporary file so file-based APIs can use it.
     *
     * @param resourcePath classpath-relative resource path
     * @return path to the temp file (deleted on JVM exit)
     * @throws IOException if the resource cannot be read or the temp file cannot be written
     */
    private Path extractResourceToTemp(String resourcePath) throws IOException {
        ClassPathResource resource = new ClassPathResource(resourcePath);
        Path tempFile = Files.createTempFile(PRIVATE_TEMP_DIR, "occupi-", ".json");
        tempFile.toFile().deleteOnExit();
        Files.copy(resource.getInputStream(), tempFile,
                StandardCopyOption.REPLACE_EXISTING);
        return tempFile;
    }
}