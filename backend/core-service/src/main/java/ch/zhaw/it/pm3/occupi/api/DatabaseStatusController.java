package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.persistence.DatabaseConnectionProbe;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller that exposes the current database connection status.
 */
@RestController
@RequestMapping({"/api", "/api/v1"})
public class DatabaseStatusController {

    private final DatabaseConnectionProbe databaseConnectionProbe;

    /**
     * @param databaseConnectionProbe probe used to check the live database connection
     */
    public DatabaseStatusController(DatabaseConnectionProbe databaseConnectionProbe) {
        this.databaseConnectionProbe = databaseConnectionProbe;
    }

    /**
     * Returns the current database connection status as a key-value map.
     *
     * @return status details including connectivity, driver, and mode
     */
    @GetMapping("/database/status")
    public Map<String, Object> databaseStatus() {
        return databaseConnectionProbe.status();
    }
}