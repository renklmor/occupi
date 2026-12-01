```mermaid
classDiagram
direction BT

%% SensorAPI and RoomOccupancy are defined in the sensor-contract module (sensors.api package)

namespace simulation {
    class FileSensorAPI {
        - List~SensorEntry~ cachedEntries
        - JsonReader~SensorEntry~ jsonReader
        - Path filePath
        + getOccupancy(String) Optional~RoomOccupancy~
        + getKnownRoomIds() List~String~
        + refresh() void
    }

    class SensorEntry {
        <<Record>>
        + roomID: String
        + peopleInRoom: int
    }
}

FileSensorAPI --> JsonReader
FileSensorAPI ..> RoomOccupancy
SensorAPI <|.. FileSensorAPI
FileSensorAPI *-- SensorEntry
```
