# Test Documentation for Class `DatabaseHistoryAPI.java`

## 1. Introduction

`DatabaseHistoryAPI` implements `HistoryAPI`. It exposes room usage history backed by `SensorReadingRepository`
and persists new usage snapshots via `UsageHistoryRepository`.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `SensorReadingRepository`, `UsageHistoryRepository`
- **Test Goals:** Verify correct mapping of sensor readings to the history map, empty history, and persistence delegation.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getRoomUsageHistory(String roomId)` | Returns a `Map<LocalDateTime, Integer>` of occupancy readings for the room |
| `addUsageEntry(String roomId, LocalDateTime timestamp, int count)` | Persists a new `UsageHistoryEntity` |

### 3.2 Equivalence Classes & Test Cases

#### `getRoomUsageHistory(String roomId)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Room with 2 readings | Repository returns 2 `SensorReadingEntity` rows | Map contains 2 entries; timestamps and counts match |
| Empty repository | Repository returns `[]` | Returns empty map |

#### `addUsageEntry(...)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Valid entry | `"R1"`, `2025-06-02T10:00`, `11` | `usageHistoryRepository.save(...)` called once |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

History read-mapping, empty history, and persistence are all covered.
