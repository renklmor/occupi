package ch.zhaw.it.pm3.occupi.database;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseManagerTest {

    private DatabaseManager dbManager;

    @BeforeEach
    void setUp() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:testdb_manager;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        dbManager = new DatabaseManager(ds);
    }

    @AfterEach
    void tearDown() throws SQLException {
        try (Connection conn = dbManager.getConnection();
             var stmt = conn.createStatement()) {
            stmt.execute("DROP ALL OBJECTS");
        }
        dbManager.close();
    }

    @Test
    void initializeSchema_createsTablesWithoutError() {
        assertDoesNotThrow(() -> dbManager.initializeSchema());
    }

    @Test
    void isDatabaseEmpty_afterSchemaInit_returnsTrue() {
        dbManager.initializeSchema();
        assertTrue(dbManager.isDatabaseEmpty());
    }

    @Test
    void getConnection_returnsValidConnection() throws SQLException {
        Connection conn = dbManager.getConnection();
        assertNotNull(conn);
        conn.close();
    }

    @Test
    void initializeSchema_canBeCalledTwice() {
        dbManager.initializeSchema();
        assertDoesNotThrow(() -> dbManager.initializeSchema());
    }
}
