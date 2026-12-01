package ch.zhaw.it.pm3.occupi.database;

import org.flywaydb.core.Flyway;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * Manages the database connection and schema initialization.
 */
public class DatabaseManager {

    private final String jdbcUrl;
    private final String user;
    private final String password;
    private final DataSource dataSource;

    /**
     * Creates a DatabaseManager with explicit JDBC connection parameters.
     *
     * @param jdbcUrl  the JDBC URL
     * @param user     the database user
     * @param password the database password
     */
    public DatabaseManager(String jdbcUrl, String user, String password) {
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl);
        this.user = user;
        this.password = password;
        this.dataSource = null;
    }

    /**
     * Creates a DatabaseManager using a DataSource (useful for testing with H2).
     *
     * @param dataSource the DataSource to use
     */
    public DatabaseManager(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource);
        this.jdbcUrl = null;
        this.user = null;
        this.password = null;
    }

    /**
     * Returns a new database connection.
     *
     * @return a JDBC Connection
     * @throws SQLException if a connection cannot be established
     */
    public Connection getConnection() throws SQLException {
        if (dataSource != null) {
            return dataSource.getConnection();
        }
        return DriverManager.getConnection(jdbcUrl, user, password);
    }

    /**
     * Initializes the database schema via Flyway migrations.
     * <p>
     * The method is idempotent: if our schema is already present (detected by
     * checking that the {@code usage_history} table exists) it does nothing.
     */
    public void initializeSchema() {
        if (schemaAlreadyInitialized()) {
            return;
        }

        try {
            var config = Flyway.configure()
                    .locations("classpath:db/migration")
                    .baselineOnMigrate(true)
                    .baselineVersion("0");
            if (dataSource != null) {
                config.dataSource(dataSource);
            } else {
                config.dataSource(jdbcUrl, user, password);
            }
            config.load().migrate();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize database schema", e);
        }
    }

    /**
     * Returns {@code true} when our full schema is already present.
     * We probe for the {@code usage_history} table which is the last table
     * created by our DDL and does not exist in the legacy schema.
     */
    private boolean schemaAlreadyInitialized() {
        try (Connection conn = getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, "usage_history", new String[]{"TABLE"})) {
                if (rs.next()) {
                    return true;
                }
            }
            // H2 stores table names in upper case
            try (ResultSet rs = meta.getTables(null, null, "USAGE_HISTORY", new String[]{"TABLE"})) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Checks if the database is empty (no buildings exist).
     *
     * @return true if no buildings are stored
     */
    public boolean isDatabaseEmpty() {
        String sql = "SELECT COUNT(*) FROM buildings";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1) == 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to check if database is empty", e);
        }
    }

    /**
     * Closes the database manager and releases resources.
     */
    public void close() {
        // Nothing to close for DriverManager-based connections.
        // DataSource lifecycle is managed externally.
    }
}
