# Test Documentation for Class `SensorReadingService.java`

## 1. Introduction

`SensorReadingService` (in `sensor-service`) implements `SensorAPI`. It reads the latest occupancy reading from
`SensorReadingRepository` and persists new readings via `insertReading()`. Unlike `DatabaseSensorAPI` in
`core-service`, this service also writes readings (the sensor ingestion side).

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `SensorReadingRepository`
- **Test Goals:** Verify correct read delegation, persistence, and null/blank guard.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getOccupancy(String roomId)` | Returns the latest `RoomOccupancy` for the given room, or `Optional.empty()` |
| `insertReading(String roomId, int count)` | Persists a new `SensorReadingEntity` |

### 3.2 Equivalence Classes & Test Cases

#### `getOccupancy(String roomId)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Known room with reading | `"R1"` — repository returns `SensorReadingEntity("R1", 15)` | `Optional` present; `roomID()="R1"`, `peopleInRoom()=15` |
| Unknown room | `"UNKNOWN"` — repository returns `Optional.empty()` | `Optional.empty()` |
| Null room ID | `null` | `Optional.empty()` |
| Blank room ID | `"  "` | `Optional.empty()` |

#### `insertReading(String roomId, int count)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Valid reading | `"R1"`, `10` | `sensorReadingRepository.save(any(SensorReadingEntity))` called once |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All read/write paths including boundary inputs are covered. The service mirrors `DatabaseSensorAPI` but adds the `insertReading` write path.
