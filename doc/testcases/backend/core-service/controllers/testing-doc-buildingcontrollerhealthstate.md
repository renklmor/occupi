# Test Documentation for Class `BuildingControllerHealthStateTest`

## 1. Introduction

This test class covers the health-state tracking methods of `BuildingController`:
`getLastUpdateStartedAt()`, `getLastUpdateSucceededAt()`, and `getLastUpdateError()`.
These are tested in isolation from the main `BuildingControllerTest` because they require controlling whether
`performUpdate()` succeeds or throws.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `ReservationAPI`, `SensorAPI`, `BuildingStorageAPI`, `HistoryAPI`
- **Test Goals:** Verify that `performUpdate()` correctly records timestamps and error information.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `performUpdate()` | Refreshes occupancy and reservations; records success/failure timestamps and error details |
| `getLastUpdateStartedAt()` | Returns the `Instant` when the last update began |
| `getLastUpdateSucceededAt()` | Returns the `Instant` when the last update completed successfully |
| `getLastUpdateError()` | Returns a string description of the last error, or `null` on success |

### 3.2 Equivalence Classes & Test Cases

#### `performUpdate()` — health state tracking

| Equivalence Class | Setup | Expected Outcome |
|---|---|---|
| Successful update | All mocks return valid data | `lastUpdateStartedAt` not null; `lastUpdateSucceededAt` not null; `lastUpdateError` is `null` |
| Failed update | `sensorAPI.getOccupancy` throws `IllegalStateException("sensor unavailable")` | `lastUpdateStartedAt` not null; `lastUpdateError` contains `"IllegalStateException"` and `"sensor unavailable"`; exception propagated to caller |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

Success and failure health-state paths of `performUpdate()` are both covered.
