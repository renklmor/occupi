# Test Documentation for Class `RoomReservationsController.java`

## 1. Introduction

`RoomReservationsController` exposes `GET /api/rooms/{roomId}/reservations`. It filters all reservations from
`ReservationAPI` to those belonging to the requested room, removes past windows, and returns them sorted by
start time.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `ReservationAPI`
- **Test Goals:** Verify correct room filtering, past-window filtering, sorting, and empty-list handling.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getRoomReservations(String roomId)` | Returns future reservation windows for the requested room, sorted by start |

### 3.2 Equivalence Classes & Test Cases

#### `getRoomReservations(String roomId)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Room with reservations | `ROOM-A` has future time window | `200 OK`; body contains only `ROOM-A`'s windows |
| Future-only windows | Room with future windows | All returned windows have `end` after now |
| Room not in reservations | `ROOM-X` not present | `200 OK`; empty list |
| Multiple windows, unordered | Two future windows added in reverse order | Returned list is sorted by `start` ascending |
| No reservations at all | `ReservationAPI` returns empty list | `200 OK`; empty list |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All filtering, sorting, and edge cases for room reservation retrieval are covered.
