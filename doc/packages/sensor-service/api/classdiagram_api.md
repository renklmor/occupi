```mermaid
classDiagram
direction BT

class SensorController {
    - SensorAPI sensorAPI
    + getOccupancy(String) ResponseEntity~RoomOccupancy~
    + getKnownRoomIds() List~String~
}

SensorController --> SensorAPI
SensorController ..> RoomOccupancy
```
