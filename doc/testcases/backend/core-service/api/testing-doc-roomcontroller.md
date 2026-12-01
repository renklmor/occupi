# Test Documentation for Class `RoomController.java`

## 1. Introduction

`RoomController` exposes `GET /api/rooms` for paginated, filtered room search and
`GET /api/rooms/sensor-ids` for listing real sensor room IDs. It delegates search to
`BuildingController` and sensor ID retrieval to `SensorAPI`.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `BuildingController`, `SensorAPI`, `ObjectProvider<EventRepository>`
- **Test Goals:** Verify correct mapping of HTTP query parameters into `FilterCriteriaDTO` and correct delegation.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getRooms(String query, String city, String building, RoomType, String floor, int capacity, List<RoomInfrastructure>, int page, int size)` | Maps params to `FilterCriteriaDTO` and delegates to `BuildingController` |
| `getRealSensorRoomIds()` | Returns list of room IDs known to the sensor system |

### 3.2 Equivalence Classes & Test Cases

#### `getRooms(...)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| No filters | All params null / 0 | `FilterCriteriaDTO` with empty query, all other fields null/zero |
| Search query provided | `query="meeting"` | `filterCriteria.searchQuery()` equals `"meeting"` |
| All filters provided | City, building, roomType, floor, capacity, infrastructure set | All fields set correctly in `FilterCriteriaDTO` |
| Blank string filters | City=`"  "`, building=`""`, floor=`" "` | Corresponding criteria fields are `null` (blank-to-null conversion) |
| Negative capacity | `capacity=-5` | Capacity clamped to `0` in criteria |
| Empty infrastructure list | `infrastructure=List.of()` | `criteria.infrastructure()` is an empty `EnumSet` |

#### `getRealSensorRoomIds()`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Sensor IDs available | `sensorAPI.getKnownRoomIds()` returns `["O6.16","O6.17"]` | Returns `["O6.16","O6.17"]` |
| No sensor IDs | `sensorAPI.getKnownRoomIds()` returns empty list | Returns empty list |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All parameter-mapping paths including boundary and blank-input cases are covered.
