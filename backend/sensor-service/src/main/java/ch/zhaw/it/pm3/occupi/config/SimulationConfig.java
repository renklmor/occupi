package ch.zhaw.it.pm3.occupi.config;

import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.sensors.simulation.FileSensorAPI;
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
 * Spring configuration that wires a file-backed {@link SensorAPI} when the
 * {@code simulation} profile is active.
 */
@Configuration
@Profile("simulation")
public class SimulationConfig {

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
     * Private per-JVM scratch directory used as the parent of every extracted resource.
     * On POSIX systems the directory is created with owner-only permissions so files
     * inside are not exposed in a publicly writable directory.
     */
    private static final Path PRIVATE_TEMP_DIR = createPrivateTempDir();

    private static Path createPrivateTempDir() {
        try {
            Path dir = createOwnerOnlyTempDirectory("occupi-sensor-");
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
            // Non-POSIX filesystem (e.g. Windows): system temp is already per-user there.
            return Files.createTempDirectory(prefix);
        }
    }

    private Path extractResourceToTemp(String resourcePath) throws IOException {
        ClassPathResource resource = new ClassPathResource(resourcePath);
        Path tempFile = Files.createTempFile(PRIVATE_TEMP_DIR, "occupi-sensor-", ".json");
        tempFile.toFile().deleteOnExit();
        Files.copy(resource.getInputStream(), tempFile, StandardCopyOption.REPLACE_EXISTING);
        return tempFile;
    }
}
