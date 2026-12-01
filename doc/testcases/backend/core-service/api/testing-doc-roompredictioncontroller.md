# Test Documentation for Class `RoomPredictionController.java`

## 1. Introduction

`RoomPredictionController` exposes `GET /api/rooms/{buildingName}/{roomId}/prediction`. It delegates directly
to `RoomPredictionService` and returns the service response unchanged.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `RoomPredictionService`
- **Test Goals:** Verify correct delegation and pass-through of the service response.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getRoomPrediction(String buildingName, String roomId)` | Delegates to `RoomPredictionService` and returns result |

### 3.2 Equivalence Classes & Test Cases

#### `getRoomPrediction(String buildingName, String roomId)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Delegates to service | `"Gebäude O"`, `"O6.16"` | `predictionService.getRoomPrediction("Gebäude O","O6.16")` called; result returned as-is |
| Passes correct arguments | `"BuildingX"`, `"RoomY"` | Service called with exact same building and room name |
| Response with prediction slots | Service returns response with `PredictionSlot` list | Slots returned unchanged in the response |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

The controller is a thin delegate; tests confirm correct argument forwarding and response pass-through.
