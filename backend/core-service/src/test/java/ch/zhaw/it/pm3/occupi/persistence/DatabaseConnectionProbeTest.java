package ch.zhaw.it.pm3.occupi.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseConnectionProbeTest {

    @Mock
    private Environment environment;

    @Mock
    private ObjectProvider<DataSource> dataSourceProvider;

    @Test
    void statusReturnsNotApplicableWhenNoDataSourceExists() {
        when(environment.getProperty("app.database.mode", "mock")).thenReturn("mock");
        when(environment.getProperty("app.database.url", "not-configured")).thenReturn("not-configured");
        when(dataSourceProvider.getIfAvailable()).thenReturn(null);

        DatabaseConnectionProbe probe = new DatabaseConnectionProbe(environment, dataSourceProvider);
        Map<String, Object> status = probe.status();

        assertEquals("NOT_APPLICABLE", status.get("status"));
        assertEquals("mock", status.get("mode"));
        assertEquals("not-configured", status.get("configuredUrl"));
        assertEquals("none", status.get("driver"));
        assertFalse((Boolean) status.get("applicable"));
        assertTrue((Boolean) status.get("connected"));
    }
}
