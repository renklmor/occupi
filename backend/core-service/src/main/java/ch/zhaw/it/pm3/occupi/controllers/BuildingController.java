package ch.zhaw.it.pm3.occupi.controllers;

import ch.zhaw.it.pm3.occupi.history.api.HistoryAPI;
import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.model.BuildingInfo;
import ch.zhaw.it.pm3.occupi.model.Event;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.model.RoomState;
import ch.zhaw.it.pm3.occupi.reservation.api.ReservationAPI;
import ch.zhaw.it.pm3.occupi.reservation.api.RoomReservation;
import ch.zhaw.it.pm3.occupi.search.FilterCriteriaDTO;
import ch.zhaw.it.pm3.occupi.search.PaginatedSearchResult;
import ch.zhaw.it.pm3.occupi.search.Search;
import ch.zhaw.it.pm3.occupi.search.SearchResultDTO;
import ch.zhaw.it.pm3.occupi.sensors.api.RoomOccupancy;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Controller class for managing buildings and API interactions.
 */
@Service
@SuppressWarnings({"ChainedMethodCall", "ClassWithTooManyFields"})
public class BuildingController {
    private static final Logger LOG = LoggerFactory.getLogger(BuildingController.class);

    private final ReservationAPI reservationAPI;
    private final SensorAPI sensorAPI;
    private final BuildingStorageAPI buildingStorageAPI;
    private final HistoryAPI historyAPI;
    private final Clock clock;

    private final List<Building> buildings;
    private final List<BuildingObserver> observers;

    private final boolean schedulerEnabled;
    private final ScheduledExecutorService executorService;
    private volatile Instant lastUpdateStartedAt;
    private volatile Instant lastUpdateSucceededAt;
    private volatile String lastUpdateError;
    private final AtomicReference<DataRefreshStatus> dataRefreshStatus;

    // Time in seconds until reservations and room occupancy are refreshed
    private static final int REFRESH_PERIOD = 30;
    private static final Duration MAX_DATA_AGE = Duration.ofMinutes(5);

    /**
     * Constructor for BuildingController
     *
     * @param reservationAPI     API for managing reservations
     * @param sensorAPI          API for managing sensors
     * @param buildingStorageAPI API for managing building storage
     * @param historyAPI         API for managing history data
     */
    @Autowired
    public BuildingController(ReservationAPI reservationAPI, SensorAPI sensorAPI, BuildingStorageAPI buildingStorageAPI, HistoryAPI historyAPI) {
        this(reservationAPI, sensorAPI, buildingStorageAPI, historyAPI, Clock.systemDefaultZone(), true);
    }

    BuildingController(ReservationAPI reservationAPI, SensorAPI sensorAPI,
                       BuildingStorageAPI buildingStorageAPI, HistoryAPI historyAPI, Clock clock, boolean startScheduler) {
        this.reservationAPI = Objects.requireNonNull(reservationAPI);
        this.sensorAPI = Objects.requireNonNull(sensorAPI);
        this.buildingStorageAPI = Objects.requireNonNull(buildingStorageAPI);
        this.historyAPI = Objects.requireNonNull(historyAPI);
        this.clock = Objects.requireNonNull(clock);

        // read by request threads while the scheduler may refill it
        this.buildings = new CopyOnWriteArrayList<>(buildingStorageAPI.getBuildings());
        this.observers = new CopyOnWriteArrayList<>();
        this.dataRefreshStatus = new AtomicReference<>(DataRefreshStatus.initial());

        this.schedulerEnabled = startScheduler;
        if (startScheduler) {
            this.executorService = Executors.newSingleThreadScheduledExecutor();
        } else {
            this.executorService = null;
        }
    }

    /**
     * Starts the background update loop after the application (including data seeders) is ready.
     */
    @EventListener(ApplicationReadyEvent.class)
    void scheduleBackgroundUpdates() {
        if (schedulerEnabled && executorService != null) {
            executorService.scheduleWithFixedDelay(new UpdateJob(), 0, REFRESH_PERIOD, TimeUnit.SECONDS);
        }
    }

    /**
     * Returns the HistoryAPI instance.
     *
     * @return the HistoryAPI
     */
    public HistoryAPI getHistoryAPI() {
        return historyAPI;
    }

    /**
     * Returns the current events for a room, identified by its name.
     *
     * @param roomName the name of the room
     * @return unmodifiable list of events, or empty list if the room is not found
     * @throws NullPointerException if roomName is null
     */
    public List<Event> getEventsForRoom(String roomName) {
        Objects.requireNonNull(roomName, "Room name must not be null");
        return buildings.stream()
                .flatMap(b -> b.rooms().stream())
                .filter(r -> r.getName().equals(roomName))
                .findFirst()
                .map(Room::getCurrentEvents)
                .orElse(List.of());
    }

    /**
     * Returns all events across every room in every building.
     *
     * @return unmodifiable list of all events; never {@code null}
     */
    public List<Event> getAllEvents() {
        return buildings.stream()
                .flatMap(b -> b.rooms().stream())
                .flatMap(r -> r.getCurrentEvents().stream())
                .toList();
    }

    /**
     * Looks up rooms by name and returns them as {@link SearchResultDTO}s
     * suitable for inclusion in a paginated search result.
     *
     * @param roomNames the room names to look up
     * @return list of DTOs; rooms not found in the current building list are silently skipped
     */
    public List<SearchResultDTO> getSearchDTOsForRoomNames(Collection<String> roomNames) {
        Set<String> nameSet = new HashSet<>(roomNames);
        List<SearchResultDTO> results = new ArrayList<>();
        for (Building building : buildings) {
            BuildingInfo info = building.buildingInfo();
            for (Room room : building.rooms()) {
                if (nameSet.contains(room.getName())) {
                    results.add(new SearchResultDTO(info, room));
                }
            }
        }
        return results;
    }

    /**
     * Paginates an already-assembled flat list of {@link SearchResultDTO}s.
     * Delegates to the internal {@link #createPaginatedSearchResult} helper.
     *
     * @param allResults all results (will be sliced according to {@code pageIndex} / {@code pageSize})
     * @param pageIndex  zero-based page number
     * @param pageSize   results per page
     * @return paginated result record
     */
    public PaginatedSearchResult paginateSearchResults(
            List<SearchResultDTO> allResults, int pageIndex, int pageSize) {
        return createPaginatedSearchResult(allResults, pageIndex, pageSize, allResults.size());
    }

    /**
     * Adds an event to the specified room.
     * Overlapping events and same-name events are allowed, matching the production
     * database behaviour where every persisted event has a unique identity.
     *
     * @param roomName the name of the room
     * @param event    the event to add (must not be null)
     * @return {@code true} if the event was successfully added,
     *         {@code false} if the room was not found
     * @throws NullPointerException if roomName or event is null
     */
    public boolean addEventToRoom(String roomName, Event event) {
        Objects.requireNonNull(roomName, "Room name must not be null");
        Objects.requireNonNull(event, "Event must not be null");

        synchronized (this) {
            Optional<Room> found = buildings.stream()
                    .flatMap(b -> b.rooms().stream())
                    .filter(r -> r.getName().equals(roomName))
                    .findFirst();

            if (found.isEmpty()) {
                return false;
            }

            Room room = found.get();
            room.addEvent(event);
            persistBuildings();
            return true;
        }
    }

    /**
     * Removes an event from the specified room.
     *
     * @param roomName the name of the room
     * @param event    the event to remove (must not be null)
     * @return {@code true} if the event was present and removed
     * @throws NullPointerException if roomName or event is null
     */
    public boolean removeEventFromRoom(String roomName, Event event) {
        Objects.requireNonNull(roomName, "Room name must not be null");
        Objects.requireNonNull(event, "Event must not be null");

        synchronized (this) {
            Optional<Room> found = buildings.stream()
                    .flatMap(b -> b.rooms().stream())
                    .filter(r -> r.getName().equals(roomName))
                    .findFirst();

            if (found.isEmpty()) {
                return false;
            }

            Room room = found.get();
            int before = room.getCurrentEvents().size();
            room.removeEvent(event);
            boolean removed = room.getCurrentEvents().size() < before;

            if (removed) {
                persistBuildings();
            }

            return removed;
        }
    }

    /**
     * Searches for rooms based on the given filter criteria with pagination support.
     *
     * @param criteria  The filter criteria to search rooms.
     * @param pageIndex The page number to retrieve (0-based).
     * @param pageSize  The number of results per page.
     * @return PaginatedSearchResult containing the search results with pagination metadata.
     */
    public PaginatedSearchResult searchRoomsPaginated(FilterCriteriaDTO criteria, int pageIndex, int pageSize) {
        Objects.requireNonNull(criteria);

        String query = criteria.searchQuery();
        List<Building> matchedBuildings = new ArrayList<>(buildings.stream()
                .filter(building -> building.matchesCriteria(criteria))
                .toList());
        List<SearchResultDTO> searchResultDTOList = new ArrayList<>();


        // Include all rooms from buildings that match the search query in the results
        if (Search.isNotBlank(query)) {
            List<Building> matchedQueryBuildings = buildings.stream()
                    .filter(building -> building.matchesQuery(query))
                    .filter(building -> building.matchesCriteria(criteria))
                    .toList();

            for (Building building : matchedQueryBuildings) {
                BuildingInfo buildingInfo = building.buildingInfo();
                for (Room room : building.rooms()) {
                    searchResultDTOList.add(new SearchResultDTO(buildingInfo, room));
                }
            }
            matchedBuildings.removeAll(matchedQueryBuildings);
        }

        // If any criteria aside from search are set, filter the matched rooms again.
        // Keep building/location query matches valid while applying only room-level filters here.
        if(Search.containsCriteriaNoQuery(criteria)){
            FilterCriteriaDTO criteriaWithoutQuery = withoutSearchQuery(criteria);
            searchResultDTOList = new ArrayList<>(searchResultDTOList.stream()
                    .filter((dto -> dto.room().matchesCriteria(criteriaWithoutQuery)))
                    .toList());
        }

        for (Building building : matchedBuildings) {
            BuildingInfo buildingInfo = building.buildingInfo();
            List<Room> matchingRooms = building.getMatchingRooms(criteria);

            for (Room room : matchingRooms) {
                searchResultDTOList.add(new SearchResultDTO(buildingInfo, room));
            }
        }
        int totalResults = searchResultDTOList.size();

        return createPaginatedSearchResult(searchResultDTOList, pageIndex, pageSize, totalResults);
    }

    private FilterCriteriaDTO withoutSearchQuery(FilterCriteriaDTO criteria) {
        return new FilterCriteriaDTO(
                "",
                criteria.city(),
                criteria.building(),
                criteria.roomType(),
                criteria.floor(),
                criteria.capacity(),
                criteria.infrastructure()
        );
    }

    /**
     * Creates a PaginatedSearchResult from the list of SearchResultDTOs.
     *
     * @param searchResultDTOList List of SearchResultDTOs.
     * @param pageIndex           The page number to retrieve (0-based).
     * @param pageSize            The number of results per page.
     * @param totalResults        The total number of results.
     * @return PaginatedSearchResult containing the paginated search results.
     */
    @SuppressWarnings("NumericCastThatLosesPrecision")
    private PaginatedSearchResult createPaginatedSearchResult(List<SearchResultDTO> searchResultDTOList, int pageIndex, int pageSize, int totalResults) {
        int totalPages = (int) Math.ceil((double) totalResults / pageSize);
        int safePageIndex = totalPages == 0 ? 0 : Math.max(0, Math.min(pageIndex, totalPages - 1));

        int startIndex = safePageIndex * pageSize;
        int endIndex = Math.min(startIndex + pageSize, totalResults);

        List<SearchResultDTO> pageResults = searchResultDTOList.subList(startIndex, endIndex);
        Map<BuildingInfo, List<Room>> groupedResults = new HashMap<>();

        for (SearchResultDTO searchResult : pageResults) {
            BuildingInfo buildingInfo = searchResult.buildingInfo();
            Room room = searchResult.room();

            groupedResults
                    .computeIfAbsent(buildingInfo, key -> new ArrayList<>())
                    .add(room);
        }

        return new PaginatedSearchResult(groupedResults, safePageIndex, totalPages, totalResults, pageSize);
    }

    /**
     * Retrieves a set of all available locations from the buildings.
     *
     * @return A set of city names.
     */
    public Set<String> getLocations() {
        Set<String> locations = new TreeSet<>();
        for (Building building : buildings) {
            locations.add(building.buildingInfo().city());
        }
        return locations;
    }

    /**
     * Retrieves a set of all building names.
     *
     * @return A set of building names.
     */
    public Set<String> getBuildingNames() {
        Set<String> names = new TreeSet<>();
        for (Building building : buildings) {
            names.add(building.buildingInfo().fullName());
        }
        return names;
    }

    /**
     * Retrieves a building by its name.
     *
     * @param name the name of the building to search for
     * @return Optional containing the building if found, or empty Optional if not found
     * @throws NullPointerException if name is null
     */
    public Optional<Building> getBuildingByName(String name) {
        Objects.requireNonNull(name);
        Optional<Building> requiredBuilding = Optional.empty();

        for (Building building : buildings) {
            BuildingInfo buildingInfo = building.buildingInfo();
            if (buildingInfo.fullName().equals(name)) {
                requiredBuilding = Optional.of(building);
                break;
            }
        }
        return requiredBuilding;
    }

    /**
     * Adds an observer to the building controller.
     *
     * @param observer the observer to add
     * @throws NullPointerException if observer is null
     */
    public void addObserver(BuildingObserver observer) {
        Objects.requireNonNull(observer, "Observer cannot be null");
        observers.add(observer);
    }

    /**
     * Returns the current data refresh status snapshot.
     *
     * @return the latest refresh status
     */
    public DataRefreshStatus getDataRefreshStatus() {
        return dataRefreshStatus.get();
    }

    /**
     * Shutdown the controller and its background executor. Call this when the
     * controller is no longer needed (e.g., application shutdown) to free threads.
     */
    public void shutdown() {
        if (executorService != null) {
            executorService.shutdownNow();
        }
    }

    /**
     * Returns the configured refresh period in seconds between consecutive data updates.
     *
     * @return the refresh interval in seconds
     */
    public int getRefreshPeriodSeconds() {
        return REFRESH_PERIOD;
    }

    /**
     * Returns the timestamp at which the most recent background update was started.
     *
     * @return the start time of the last update attempt, or {@code null} if no update has run yet
     */
    public Instant getLastUpdateStartedAt() {
        return lastUpdateStartedAt;
    }

    /**
     * Returns the timestamp at which the most recent background update completed successfully.
     *
     * @return the completion time of the last successful update, or {@code null} if none has succeeded yet
     */
    public Instant getLastUpdateSucceededAt() {
        return lastUpdateSucceededAt;
    }

    /**
     * Returns the error message from the most recent failed background update.
     *
     * @return the error message, or {@code null} if the last update was successful
     */
    public String getLastUpdateError() {
        return lastUpdateError;
    }

    /**
     * Performs an update of room occupancies and states.
     * This method is called periodically by the scheduled executor.
     */
public void performUpdate() {
    lastUpdateStartedAt = Instant.now();
    lastUpdateError = null;
    LocalDateTime refreshAttempt = LocalDateTime.now(clock);

    try {
        // If buildings were not loaded at startup (e.g. DB was empty when the seeder hadn't run yet),
        // reload from storage now so a full delete+insert doesn't wipe freshly seeded data.
        synchronized (this) {
            if (buildings.isEmpty()) {
                List<Building> loaded = buildingStorageAPI.getBuildings();
                buildings.addAll(loaded);
            }
        }

        List<String> refreshErrors = refreshDataSources();
        List<String> reservedRooms = toRoomName(reservationAPI.getReservations());

        for (Building building : buildings) {
            for (Room room : building.rooms()) {
                updateRoomOccupancy(room);
                deletePastEvents(room);
                updateRoomState(room, reservedRooms);
            }
        }

        persistBuildings();

        updateDataRefreshStatus(refreshAttempt, refreshErrors);
        lastUpdateSucceededAt = Instant.now();

    } catch (Exception exception) {
        lastUpdateError = formatUpdateError(exception);
        updateFailedRefreshStatus(refreshAttempt, "Refresh failed: " + formatErrorMessage(exception));
        throw exception;
    } finally {
        observers.forEach(BuildingObserver::notifyBuildingUpdate);
    }
}

private String formatUpdateError(Exception exception) {
    String message = exception.getMessage();
    if (message == null || message.isBlank()) {
        return exception.getClass().getSimpleName();
    }
    return exception.getClass().getSimpleName() + ": " + message;
}

private void persistBuildings() {
    if (buildings.isEmpty()) {
        return;
    }
    try {
        buildingStorageAPI.saveBuildings(buildings);
    } catch (Exception e) {
        LOG.warn("Failed to save buildings: {}", e.getMessage());
    }
}


    /**
     * Gets the number of people in a room from the sensors and updates the value and {@link RoomState}
     *
     * @param room room to update
     */
    private void updateRoomOccupancy(Room room) {
        Optional<RoomOccupancy> occupancy = sensorAPI.getOccupancy(room.getName());

        synchronized (this) {
            occupancy.ifPresent(o -> room.setOccupancy(o.peopleInRoom()));
        }
    }

    /**
     * Removes events from a room that have finished
     *
     * @param room room to delete events from
     */
    private void deletePastEvents(Room room) {
        synchronized (this) {
            List<Event> eventsInRoom = room.getCurrentEvents();

            // Get all events that ended before the current date
            List<Event> oldEvents = eventsInRoom.stream()
                    .filter(e -> e.endDate().isBefore(LocalDateTime.now(clock)))
                    .toList();
            oldEvents.forEach(room::removeEvent);
        }
    }

    /**
     * Updates the state of a room based on its occupancy and reservations
     *
     * @param room room to update
     */
    private void updateRoomState(Room room, List<String> reservedRooms) {
        synchronized (this) {
            if (reservedRooms.contains(room.getName())) {
                room.setStatus(RoomState.RESERVED);
            } else if (!room.getCurrentEvents().isEmpty()) {
                room.setStatus(RoomState.EVENT);
            } else if (room.getOccupancy() >= room.getSeats()) {
                room.setStatus(RoomState.FULL);
            } else if (room.getOccupancy() > 0) {
                room.setStatus(RoomState.OCCUPIED);
            } else {
                room.setStatus(RoomState.FREE);
            }
        }
    }

    /**
     * Utility method to extract the room names from RoomReservations
     *
     * @param reservations list of reservations
     * @return list of room names
     */
    private List<String> toRoomName(List<RoomReservation> reservations) {
        return reservations.stream().map(RoomReservation::roomID).toList();
    }

    private List<String> refreshDataSources() {
        List<String> refreshErrors = new ArrayList<>();

        refreshReservations(refreshErrors);
        refreshSensors(refreshErrors);

        return refreshErrors;
    }

    private void refreshReservations(List<String> refreshErrors) {
        try {
            reservationAPI.refresh();
        } catch (IOException e) {
            refreshErrors.add("Reservation data: " + formatErrorMessage(e));
        }
    }

    private void refreshSensors(List<String> refreshErrors) {
        try {
            sensorAPI.refresh();
        } catch (IOException e) {
            refreshErrors.add("Sensor data: " + formatErrorMessage(e));
        }
    }

    private void updateDataRefreshStatus(LocalDateTime refreshAttempt, List<String> refreshErrors) {
        DataRefreshStatus previousStatus = dataRefreshStatus.get();
        LocalDateTime lastSuccessfulRefresh = refreshErrors.isEmpty()
                ? refreshAttempt
                : previousStatus.lastSuccessfulRefresh();

        dataRefreshStatus.set(new DataRefreshStatus(
                refreshAttempt,
                lastSuccessfulRefresh,
                !refreshErrors.isEmpty(),
                isStale(lastSuccessfulRefresh, refreshAttempt),
                refreshErrors.isEmpty() ? null : String.join(" | ", refreshErrors)
        ));
    }

    private void updateFailedRefreshStatus(LocalDateTime refreshAttempt, String errorSummary) {
        LocalDateTime lastSuccessfulRefresh = dataRefreshStatus.get().lastSuccessfulRefresh();
        dataRefreshStatus.set(new DataRefreshStatus(
                refreshAttempt,
                lastSuccessfulRefresh,
                true,
                isStale(lastSuccessfulRefresh, refreshAttempt),
                errorSummary
        ));
    }

    private boolean isStale(LocalDateTime lastSuccessfulRefresh, LocalDateTime referenceTime) {
        return lastSuccessfulRefresh != null
                && Duration.between(lastSuccessfulRefresh, referenceTime).compareTo(MAX_DATA_AGE) > 0;
    }

    private String formatErrorMessage(Exception e) {
        String message = e.getMessage();
        return message == null || message.isBlank() ? e.getClass().getSimpleName() : message;
    }

    /**
     * Inner class responsible for updating the room statuses and occupancy.
     * Removes old events and saves buildings after job completes.
     */
    private class UpdateJob implements Runnable {
        @Override
        public void run() {
            try {
                performUpdate();
            } catch (Exception exception) {
                LOG.warn("Background update failed: {}", formatUpdateError(exception));
            }
        }
    }
}
