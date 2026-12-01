package ch.zhaw.it.pm3.occupi.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseConnectionProbeMoreTest {

    @Mock private Environment environment;
    @Mock private ObjectProvider<DataSource> dataSourceProvider;

    @Test
    void status_noDataSourceInNonMockMode_marksDownAndNotApplicableFalse() {
        when(environment.getProperty("app.database.mode", "mock")).thenReturn("postgresql");
        when(environment.getProperty("app.database.url", "not-configured")).thenReturn("jdbc:postgresql://db/occupi");
        when(dataSourceProvider.getIfAvailable()).thenReturn(null);

        Map<String, Object> status = new DatabaseConnectionProbe(environment, dataSourceProvider).status();

        assertThat(status.get("status")).isEqualTo("DOWN");
        assertThat((Boolean) status.get("applicable")).isFalse();
        assertThat((Boolean) status.get("connected")).isFalse();
        assertThat(status.get("driver")).isEqualTo("none");
        assertThat(String.valueOf(status.get("message"))).contains("DataSource");
    }

    @Test
    void status_realDataSourceValidConnection_marksUp() throws SQLException {
        when(environment.getProperty("app.database.mode", "mock")).thenReturn("postgresql");
        when(environment.getProperty("app.database.url", "not-configured")).thenReturn("jdbc:postgresql://db/occupi");
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(anyInt())).thenReturn(true);
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getDriverName()).thenReturn("PostgreSQL JDBC Driver");
        when(dataSourceProvider.getIfAvailable()).thenReturn(dataSource);

        Map<String, Object> status = new DatabaseConnectionProbe(environment, dataSourceProvider).status();

        assertThat(status.get("status")).isEqualTo("UP");
        assertThat((Boolean) status.get("connected")).isTrue();
        assertThat((Boolean) status.get("applicable")).isTrue();
        assertThat(status.get("driver")).isEqualTo("PostgreSQL JDBC Driver");
    }

    @Test
    void status_realDataSourceInvalidConnection_marksDown() throws SQLException {
        when(environment.getProperty("app.database.mode", "mock")).thenReturn("postgresql");
        when(environment.getProperty("app.database.url", "not-configured")).thenReturn("jdbc:postgresql://db/occupi");
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(anyInt())).thenReturn(false);
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getDriverName()).thenReturn("H2 JDBC Driver");
        when(dataSourceProvider.getIfAvailable()).thenReturn(dataSource);

        Map<String, Object> status = new DatabaseConnectionProbe(environment, dataSourceProvider).status();

        assertThat(status.get("status")).isEqualTo("DOWN");
        assertThat((Boolean) status.get("connected")).isFalse();
    }

    @Test
    void status_realDataSourceThrows_marksDownWithUnknownDriver() throws SQLException {
        when(environment.getProperty("app.database.mode", "mock")).thenReturn("postgresql");
        when(environment.getProperty("app.database.url", "not-configured")).thenReturn("jdbc:postgresql://db/occupi");
        DataSource dataSource = mock(DataSource.class);
        when(dataSource.getConnection()).thenThrow(new SQLException("connection refused"));
        when(dataSourceProvider.getIfAvailable()).thenReturn(dataSource);

        Map<String, Object> status = new DatabaseConnectionProbe(environment, dataSourceProvider).status();

        assertThat(status.get("status")).isEqualTo("DOWN");
        assertThat(status.get("driver")).isEqualTo("unknown");
        assertThat(String.valueOf(status.get("message"))).contains("connection refused");
    }
}
