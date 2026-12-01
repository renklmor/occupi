# Test Documentation for Class `ReadinessService.java`

## 1. Introduction

`ReadinessService` aggregates the health status of all runtime dependencies (building storage, reservation API,
sensor API, update loop, database connection) into a single readiness report map. The top-level `"status"` is
`"UP"` if all checks pass, `"DOWN"` otherwise.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `BuildingStorageAPI`, `ReservationAPI`, `SensorAPI`, `BuildingController`, `DatabaseConnectionProbe`
- **Test Goals:** Verify that the report correctly reflects dependency health and that the top-level status aggregates correctly.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `buildReadinessReport()` | Returns a `Map<String, Object>` containing overall status, `checkedAt` timestamp, and per-check details |

### 3.2 Equivalence Classes & Test Cases

#### `buildReadinessReport()`

| Equivalence Class | Setup | Expected Outcome |
|---|---|---|
| All dependencies healthy | Update loop succeeded, DB not applicable | `"status"="UP"`; `checkedAt` not null; `updateLoop.status="UP"`; `database.status="NOT_APPLICABLE"` |
| Update loop has error | `getLastUpdateError()` returns error message | `"status"="DOWN"`; `updateLoop.status="DOWN"`; error message referenced in update loop details |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `~80%`
- Line Coverage: `~90%`

## 5. Conclusion

Key readiness paths (all-up and update-loop-down) are tested; further branch coverage improvements possible for additional check combinations.
