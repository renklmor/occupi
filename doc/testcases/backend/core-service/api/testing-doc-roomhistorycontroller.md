# Test Documentation for Class `RoomHistoryController.java`

## 1. Introduction

`RoomHistoryController` exposes `GET /api/rooms/{roomId}/history`. It retrieves timestamped occupancy
history for a specific room from `HistoryAPI` (accessed via `BuildingController`) and returns it as a list of DTOs.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `BuildingController`, `HistoryAPI`
- **Test Goals:** Verify correct response structure, empty history handling, and correct delegation.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getRoomHistory(String roomId)` | Returns sorted occupancy history entries for the given room |

### 3.2 Equivalence Classes & Test Cases

#### `getRoomHistory(String roomId)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Room has history entries | `roomId` with 2 history entries | `200 OK`; response body contains 2 entries with correct timestamp and occupancy |
| Empty history | `roomId` with no history | `200 OK`; response body is an empty list |
| Correct delegation | `roomId="O6.16"` | `buildingController.getHistoryAPI()` called first, then `historyAPI.getRoomUsageHistory("O6.16")` |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

History retrieval and delegation order are fully tested.
