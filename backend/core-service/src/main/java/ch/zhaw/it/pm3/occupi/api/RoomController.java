package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.database.jpa.EventRepository;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.model.RoomInfrastructure;
import ch.zhaw.it.pm3.occupi.model.RoomType;
import ch.zhaw.it.pm3.occupi.search.FilterCriteriaDTO;
import ch.zhaw.it.pm3.occupi.search.PaginatedSearchResult;
import ch.zhaw.it.pm3.occupi.search.SearchResultDTO;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * REST controller that exposes paginated room search endpoints.
 */
@RestController
@RequestMapping({"/api", "/api/v1"})
@SuppressWarnings("HardcodedFileSeparator")
public class RoomController {

    private final BuildingController buildingController;
    private final SensorAPI sensorAPI;
    private final ObjectProvider<EventRepository> eventRepositoryProvider;

    /**
     * @param buildingController      the building controller used to perform room searches
     * @param sensorAPI               sensor source abstraction
     * @param eventRepositoryProvider optional JPA event repository (absent in simulation mode)
     */
    public RoomController(BuildingController buildingController, SensorAPI sensorAPI,
                          ObjectProvider<EventRepository> eventRepositoryProvider) {
        this.buildingController = buildingController;
        this.sensorAPI = sensorAPI;
        this.eventRepositoryProvider = eventRepositoryProvider;
    }

    /**
     * Returns a paginated list of rooms matching the provided search and filter parameters.
     * <p>
     * When running against a real database and a query string is provided, results are
     * augmented with rooms whose <em>events</em> (title, description, or tags) match the
     * query — something the in-memory {@link BuildingController} cannot do for events that
     * were persisted after startup.
     *
     * @param page zero-based page index (default {@code 0})
     * @param size number of results per page (default {@code 10})
     * @return paginated search result containing rooms grouped by building
     */
    @GetMapping("/rooms")
    public PaginatedSearchResult getRooms(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String building,
            @RequestParam(required = false) RoomType roomType,
            @RequestParam(required = false) String floor,
            @RequestParam(defaultValue = "0") int capacity,
            @RequestParam(required = false) List<RoomInfrastructure> infrastructure,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        FilterCriteriaDTO criteria = new FilterCriteriaDTO(
                query == null ? "" : query,
                blankToNull(city),
                blankToNull(building),
                roomType,
                blankToNull(floor),
                Math.max(capacity, 0),
                toInfrastructureSet(infrastructure)
        );

        PaginatedSearchResult baseResult = buildingController.searchRoomsPaginated(criteria, page, size);

        // In prod mode (JPA available), also search events stored in the DB.
        // Events added after startup are not reflected in BuildingController's in-memory buildings,
        // so we query EventRepository directly and merge any additional rooms into the result.
        EventRepository eventRepo = eventRepositoryProvider.getIfAvailable();
        if (eventRepo != null && query != null && !query.isBlank()) {
            Set<String> alreadyFound = baseResult.searchResult().values().stream()
                    .flatMap(List::stream)
                    .map(Room::getName)
                    .collect(Collectors.toSet());

            List<String> eventMatchNames = eventRepo.findRoomNamesByEventQuery(query);
            List<String> newNames = eventMatchNames.stream()
                    .filter(n -> !alreadyFound.contains(n))
                    .toList();

            if (!newNames.isEmpty()) {
                List<SearchResultDTO> extraDTOs = buildingController.getSearchDTOsForRoomNames(newNames);
                if (!extraDTOs.isEmpty()) {
                    // Flatten base result back to a full list, append extras, re-paginate
                    List<SearchResultDTO> baseDTOs = baseResult.searchResult().entrySet().stream()
                            .flatMap(e -> e.getValue().stream()
                                    .map(r -> new SearchResultDTO(e.getKey(), r)))
                            .collect(Collectors.toCollection(ArrayList::new));
                    baseDTOs.addAll(extraDTOs);
                    return buildingController.paginateSearchResults(baseDTOs, page, size);
                }
            }
        }

        return baseResult;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private Set<RoomInfrastructure> toInfrastructureSet(List<RoomInfrastructure> infrastructure) {
        if (infrastructure == null || infrastructure.isEmpty()) {
            return EnumSet.noneOf(RoomInfrastructure.class);
        }
        return EnumSet.copyOf(infrastructure);
    }

    /**
     * Returns the IDs of rooms that have at least one real sensor reading.
     * An empty list means no real sensor data has been received yet.
     *
     * @return list of room IDs with real sensor data
     */
    @GetMapping("/rooms/real-sensor-room-ids")
    public List<String> getRealSensorRoomIds() {
        return sensorAPI.getKnownRoomIds();
    }
}
