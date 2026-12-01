```mermaid
classDiagram
direction BT

class ReadinessService {
    - BuildingStorageAPI buildingStorageAPI
    - ReservationAPI reservationAPI
    - SensorAPI sensorAPI
    - BuildingController buildingController
    - DatabaseConnectionProbe databaseConnectionProbe
    + buildReadinessReport() Map~String,Object~
}

ReadinessService --> BuildingController
ReadinessService --> DatabaseConnectionProbe
ReadinessService --> BuildingStorageAPI
ReadinessService --> ReservationAPI
ReadinessService --> SensorAPI
```
