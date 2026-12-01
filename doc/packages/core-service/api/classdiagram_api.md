```mermaid
classDiagram
direction BT

class HealthController {
    - ReadinessService readinessService
    + health() Map~String,String~
    + readiness() ResponseEntity~Map~
}

class RoomController {
    - BuildingController buildingController
    - SensorAPI sensorAPI
    - ObjectProvider~EventRepository~ eventRepositoryProvider
    + getRooms(FilterCriteriaDTO, int, int) PaginatedSearchResult
    + getRealSensorRoomIds() List~String~
}

class RoomHistoryController {
    - BuildingController buildingController
    + getRoomHistory(String) ResponseEntity~List~
}

class RoomPredictionController {
    - RoomPredictionService roomPredictionService
    + getRoomPrediction(String, String) RoomPredictionResponse
}

class RoomReservationsController {
    - ReservationAPI reservationAPI
    + getRoomReservations(String) ResponseEntity~List~
}

class RoomEventsController {
    - BuildingController buildingController
    - ObjectProvider~EventRepository~ eventRepositoryProvider
    - ObjectProvider~RoomRepository~ roomRepositoryProvider
    + getEvents(String) ResponseEntity~List~
    + addEvent(String, EventRequest, Authentication) ResponseEntity~?~
    + deleteEvent(String, String, Authentication) ResponseEntity~?~
}

class SystemStatusController {
    - ObjectMapper objectMapper
    - Path filePath
    + getStatus() ResponseEntity~SystemStatusResponse~
    + setStatus(SystemStatusResponse, Authentication) ResponseEntity~?~
}

class DataRefreshStatusController {
    - BuildingController buildingController
    + dataRefreshStatus() DataRefreshStatus
}

class DatabaseStatusController {
    - DatabaseConnectionProbe databaseConnectionProbe
    + databaseStatus() Map~String,Object~
}

HealthController --> ReadinessService
RoomController --> BuildingController
RoomController --> SensorAPI
RoomHistoryController --> BuildingController
RoomPredictionController --> RoomPredictionService
RoomReservationsController --> ReservationAPI
RoomEventsController --> BuildingController
DataRefreshStatusController --> BuildingController
DatabaseStatusController --> DatabaseConnectionProbe
```
