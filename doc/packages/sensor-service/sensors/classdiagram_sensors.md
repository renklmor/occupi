```mermaid
classDiagram
direction BT

namespace raspberry {
    class RaspberryPiSensorWatcher {
        - SensorReadingService sensorReadingService
        - JsonReader~SensorPayload~ jsonReader
        - Path incomingDir
        + watchAndProcess() void
    }

    class SensorPayload {
        <<Record>>
        + roomID: String
        + peopleInRoom: int
        + timestamp: LocalDateTime
    }
}

namespace simulation {
    class FileSensorAPI {
        - List~SensorEntry~ cachedEntries
        - JsonReader~SensorEntry~ jsonReader
        - Path filePath
        + getOccupancy(String) Optional~RoomOccupancy~
        + getKnownRoomIds() List~String~
        + refresh() void
    }
}

RaspberryPiSensorWatcher --> SensorReadingService
RaspberryPiSensorWatcher ..> SensorPayload
FileSensorAPI ..|> SensorAPI
```
