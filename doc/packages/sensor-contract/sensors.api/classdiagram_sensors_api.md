```mermaid
classDiagram
direction BT

namespace api {
    class SensorAPI {
        <<Interface>>
        + getOccupancy(String) Optional~RoomOccupancy~
        + getKnownRoomIds() List~String~
        + refresh() void
    }

    class RoomOccupancy {
        <<Record>>
        + roomID: String
        + peopleInRoom: int
    }
}

SensorAPI ..> RoomOccupancy
```
