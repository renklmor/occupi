```mermaid
classDiagram
direction BT

class RoomPredictionService {
    - BuildingController buildingController
    - HistoryAPI historyAPI
    - Clock clock
    + getRoomPrediction(String, String) RoomPredictionResponse
}

class RoomPredictionResponse {
    <<Record>>
    + buildingName: String
    + roomName: String
    + seats: int
    + method: String
    + generatedAt: LocalDateTime
    + historyAvailable: boolean
    + predictions: List~PredictionSlot~
}

class PredictionSlot {
    <<Record>>
    + slotStart: LocalDateTime
    + predictedOccupancy: int
    + predictedUtilizationPercent: int
    + utilizationLevel: UtilizationLevel
    + sampleSize: int
}

class UtilizationLevel {
    <<enumeration>>
    + LOW
    + MEDIUM
    + HIGH
}

class PredictionTargetNotFoundException {
    <<Exception>>
}

RoomPredictionService --> BuildingController
RoomPredictionService --> HistoryAPI
RoomPredictionService ..> RoomPredictionResponse
RoomPredictionResponse *-- PredictionSlot
PredictionSlot --> UtilizationLevel
```
