```mermaid
classDiagram
direction BT

class BuildingController {
    - ReservationAPI reservationAPI
    - SensorAPI sensorAPI
    - BuildingStorageAPI buildingStorageAPI
    - HistoryAPI historyAPI
    - Clock clock
    - List~Building~ buildings
    - List~BuildingObserver~ observers
    - ScheduledExecutorService executorService
    - Instant lastUpdateStartedAt
    - Instant lastUpdateSucceededAt
    - String lastUpdateError
    - AtomicReference~DataRefreshStatus~ dataRefreshStatus
    + addObserver(BuildingObserver) void
    + getHistoryAPI() HistoryAPI
    + getDataRefreshStatus() DataRefreshStatus
    + searchRoomsPaginated(FilterCriteriaDTO, int, int) PaginatedSearchResult
    + paginateSearchResults(List~SearchResultDTO~, int, int) PaginatedSearchResult
    + getBuildingByName(String) Optional~Building~
    + getBuildingNames() Set~String~
    + getLocations() Set~String~
    + getEventsForRoom(String) List~Event~
    + getAllEvents() List~Event~
    + addEventToRoom(String, Event) boolean
    + getSearchDTOsForRoomNames(Collection) List~SearchResultDTO~
    + shutdown() void
}

class BuildingObserver {
    <<Interface>>
    + notifyBuildingUpdate() void
}

class DataRefreshStatus {
    <<Record>>
    + lastRefreshAttempt: LocalDateTime
    + lastSuccessfulRefresh: LocalDateTime
    + offline: boolean
    + stale: boolean
    + lastErrorSummary: String
    + initial()$ DataRefreshStatus
    + hasRefreshAttempt() boolean
}

BuildingController --> Building
BuildingController --> SensorAPI
BuildingController --> ReservationAPI
BuildingController --> BuildingStorageAPI
BuildingController --> HistoryAPI
BuildingController --> BuildingObserver
BuildingController ..> DataRefreshStatus
```
