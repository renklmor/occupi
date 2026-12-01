# Test Documentation for Enum `RoomType.java`

## 1. Introduction

`RoomType` is an enum representing the classification of a room (e.g. `CLASS_ROOM`, `MEETING_ROOM`).
Each constant carries a localized display name. The enum provides a static lookup method `getByName(String)`
that is case-insensitive.

## 2. Test Strategy

- **Test Level:** Unit Test
- **Test Tool:** JUnit Jupiter
- **Test Automation:** Yes

## 3. Test Scope

### 3.1 Methods to be Tested

| Method | Description |
|---|---|
| `getDisplayName()` | Returns the localized display name for the enum constant |
| `getByName(String displayName)` | Returns the enum constant matching the display name (case-insensitive); `null` if not found |

### 3.2 Equivalence Classes & Tests

#### Method: `getDisplayName()`

| Equivalence Class | Input | Expected Output |
|---|---|---|
| `CLASS_ROOM` | — | `"Klassenzimmer"` |
| `MEETING_ROOM` | — | `"Besprechungsraum"` |

#### Method: `getByName(String displayName)`

| Equivalence Class | Input | Expected Output |
|---|---|---|
| Exact match | `"Klassenzimmer"` | `RoomType.CLASS_ROOM` |
| Case-insensitive match | `"klassenzimmer"`, `"BESPRECHUNGSRAUM"` | Correct enum constant |
| Unknown name | `"Unknown"` | `null` |
| Null input | `null` | `NullPointerException` thrown |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All lookup paths including case-insensitive matching, unknown names, and null handling are covered.
