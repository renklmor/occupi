# Test Documentation for Class `RoomPredictionService.java`

## 1. Introduction

`RoomPredictionService` generates utilisation predictions for a specific room based on historical occupancy data.
It uses a `Clock` for reproducible time-based tests, `BuildingController` to look up room capacity, and
`HistoryAPI` (file- or DB-backed) to retrieve past readings. Predictions are grouped by weekday and time slot.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `BuildingController`, `HistoryAPI`
- **Test Goals:** Verify prediction algorithm, weekday preference, fallback strategy, history-unavailable handling, and sensor-backed history source.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getRoomPrediction(String buildingName, String roomId)` | Returns a `RoomPredictionResponse` with up to 3 prediction slots |
| `predictSlot(Room, Map<LocalDateTime,Integer>, LocalDateTime)` | Computes a single `PredictionSlot` for a given target time |

### 3.2 Equivalence Classes & Test Cases

#### `getRoomPrediction(String buildingName, String roomId)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| History available | 3 history entries across 2 weekdays | `historyAvailable=true`; 3 chronological predictions returned |
| Sensor-backed history | `DatabaseHistoryAPI` backed by `SensorReadingRepository` | Predictions use sensor readings; occupancy values match repository data |
| Building not found | `buildingController.getBuildingByName` returns `Optional.empty()` | `PredictionTargetNotFoundException` thrown |
| Room not found in building | Building found, room name not in building | `PredictionTargetNotFoundException` thrown |

#### `predictSlot(Room, Map<LocalDateTime,Integer>, LocalDateTime)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Same-weekday preference | History has entries for target weekday and other weekdays | Average is computed from same-weekday entries only |
| Fallback to all days | No history entry for the target weekday | Average computed across all days with matching time |
| Utilization level MEDIUM | Predicted occupancy 40% of capacity | `utilizationLevel = MEDIUM` |
| Correct sample size | 2 same-weekday entries used | `sampleSize = 2` |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `~90%`
- Line Coverage: `~95%`

## 5. Conclusion

The prediction algorithm is fully tested including the weekday preference, fallback, and DB-backed history source.
