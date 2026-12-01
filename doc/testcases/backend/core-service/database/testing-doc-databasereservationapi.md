# Test Documentation for Class `DatabaseReservationAPI.java`

## 1. Introduction

`DatabaseReservationAPI` implements `ReservationAPI` using JPA. It groups `ReservationEntity` rows by room into
`RoomReservation` objects, and persists new reservations via `ReservationRepository`.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `ReservationRepository`
- **Test Goals:** Verify correct grouping of entities, persistence delegation, and empty-repository handling.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getReservations()` | Returns a `List<RoomReservation>` grouped by room ID |
| `addReservation(String roomId, LocalDateTime start, LocalDateTime end)` | Persists a new `ReservationEntity` via the repository |

### 3.2 Equivalence Classes & Test Cases

#### `getReservations()`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Two rooms, R1 has 2 windows | `[R1/10-12, R1/12-14, R2/10-12]` | List has 2 entries; R1 has 2 time windows, R2 has 1 |
| Empty repository | Repository returns `[]` | Returns empty list |

#### `addReservation(...)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Valid arguments | `"R1"`, start, end | `reservationRepository.save(any(ReservationEntity))` called once |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

Grouping logic, persistence, and empty-list edge case are all tested.
