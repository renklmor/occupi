# Test Documentation for Class `DatabaseSensorAPI.java`

## 1. Introduction

`DatabaseSensorAPI` implements `SensorAPI` by querying `SensorReadingRepository` for the most recent occupancy
reading per room. It is used when the application runs with a live database instead of the file-based sensor API.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `SensorReadingRepository`
- **Test Goals:** Verify correct read delegation, empty/unknown room handling, and null/blank guard.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getOccupancy(String roomId)` | Returns the latest `RoomOccupancy` for the given room, or `Optional.empty()` |

### 3.2 Equivalence Classes & Test Cases

#### `getOccupancy(String roomId)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Known room with reading | `"R1"` — repository returns `SensorReadingEntity("R1", 15)` | `Optional` present; `roomID()="R1"`, `peopleInRoom()=15` |
| Unknown room | `"UNKNOWN"` — repository returns `Optional.empty()` | `Optional.empty()` |
| Null room ID | `null` | `Optional.empty()` |
| Blank room ID | `"  "` | `Optional.empty()` |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All occupancy read paths including boundary inputs are covered.
