```mermaid
classDiagram
direction BT

class SensorReadingService {
    - SensorReadingRepository sensorReadingRepository
    + getOccupancy(String) Optional~RoomOccupancy~
    + getKnownRoomIds() List~String~
    + refresh() void
    + insertReading(String, int, LocalDateTime) void
}

SensorReadingService ..|> SensorAPI
SensorReadingService --> SensorReadingRepository
```
