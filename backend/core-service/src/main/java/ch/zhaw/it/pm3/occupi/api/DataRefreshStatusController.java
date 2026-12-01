package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.controllers.DataRefreshStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller that exposes the current data refresh status of the building controller.
 */
@RestController
@RequestMapping({"/api", "/api/v1"})
public class DataRefreshStatusController {

    private final BuildingController buildingController;

    /**
     * @param buildingController the building controller to query for refresh status
     */
    public DataRefreshStatusController(BuildingController buildingController) {
        this.buildingController = buildingController;
    }

    /**
     * Returns a snapshot of the most recent data refresh state.
     *
     * @return the current {@link DataRefreshStatus}
     */
    @GetMapping("/data-refresh-status")
    public DataRefreshStatus dataRefreshStatus() {
        return buildingController.getDataRefreshStatus();
    }
}
