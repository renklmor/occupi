package ch.zhaw.it.pm3.occupi.persistence;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Probes the configured database connection and reports its status.
 * <p>
 * In mock mode (when {@code app.database.mode=mock} and no {@link DataSource} bean is present)
 * the probe reports {@code NOT_APPLICABLE} instead of {@code DOWN}. In all other modes a real
 * connection attempt is made and the result is reflected as {@code UP} or {@code DOWN}.
 */
@Component
public class DatabaseConnectionProbe {
    private static final String KEY_STATUS = "status";
    private static final String KEY_APPLICABLE = "applicable";
    private static final String KEY_CONNECTED = "connected";
    private static final String KEY_DRIVER = "driver";
    private static final String KEY_MESSAGE = "message";

    private final Environment environment;
    private final ObjectProvider<DataSource> dataSourceProvider;

    /**
     * Creates a new probe that reads the database mode from the given environment
     * and obtains the {@link DataSource} lazily via the provider.
     *
     * @param environment        the Spring environment used to read {@code app.database.mode}
     *                           and {@code app.database.url}
     * @param dataSourceProvider lazily resolves the {@link DataSource} bean, if one exists
     */
    public DatabaseConnectionProbe(Environment environment, ObjectProvider<DataSource> dataSourceProvider) {
        this.environment = environment;
        this.dataSourceProvider = dataSourceProvider;
    }

    /**
     * Checks the current database connection and returns a status map with the following keys:
     * <ul>
     *   <li>{@code mode} – the configured database mode (e.g. {@code mock} or {@code real})</li>
     *   <li>{@code configuredUrl} – the value of {@code app.database.url}</li>
     *   <li>{@code status} – {@code UP}, {@code DOWN}, or {@code NOT_APPLICABLE}</li>
     *   <li>{@code applicable} – whether a real DataSource was expected</li>
     *   <li>{@code connected} – whether the connection test passed</li>
     *   <li>{@code driver} – JDBC driver name, or {@code none} / {@code unknown}</li>
     *   <li>{@code message} – human-readable description of the outcome</li>
     * </ul>
     *
     * @return an ordered map containing the connection status details
     */
    public Map<String, Object> status() {
        String mode = environment.getProperty("app.database.mode", "mock");
        String configuredUrl = environment.getProperty("app.database.url", "not-configured");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mode", mode);
        result.put("configuredUrl", configuredUrl);

        DataSource dataSource = dataSourceProvider.getIfAvailable();
        if (dataSource == null) {
            boolean mockMode = "mock".equalsIgnoreCase(mode);
            result.put(KEY_STATUS, mockMode ? "NOT_APPLICABLE" : "DOWN");
            result.put(KEY_APPLICABLE, false);
            result.put(KEY_CONNECTED, mockMode);
            result.put(KEY_DRIVER, "none");
            result.put(KEY_MESSAGE, mockMode
                    ? "No DataSource bean found. Running with mocked database connection."
                    : "No DataSource bean found for the configured database mode.");
            return result;
        }

        try (Connection connection = dataSource.getConnection()) {
            boolean connected = connection.isValid(2);
            result.put(KEY_STATUS, connected ? "UP" : "DOWN");
            result.put(KEY_APPLICABLE, true);
            result.put(KEY_CONNECTED, connected);
            result.put(KEY_DRIVER, connection.getMetaData().getDriverName());
            result.put(KEY_MESSAGE, connected
                    ? "Real DataSource is available."
                    : "Real DataSource is available but connection validation failed.");
        } catch (Exception exception) {
            result.put(KEY_STATUS, "DOWN");
            result.put(KEY_APPLICABLE, true);
            result.put(KEY_CONNECTED, false);
            result.put(KEY_DRIVER, "unknown");
            result.put(KEY_MESSAGE, "DataSource exists but connection failed: " + exception.getMessage());
        }

        return result;
    }
}
