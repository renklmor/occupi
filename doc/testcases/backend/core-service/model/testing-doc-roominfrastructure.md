# Test Documentation for Enum `RoomInfrastructure.java`

## 1. Introduction

`RoomInfrastructure` is an enum for the physical infrastructure items available in a room:
`BLACKBOARD`, `WHITEBOARD`, `FLIPCHART`, `PROJECTOR`, `AIR_CONDITIONER`.
Each constant has a localized display name. A static `getByName(String)` method provides case-insensitive lookup.

## 2. Test Strategy

- **Test Level:** Unit Test
- **Test Tool:** JUnit Jupiter
- **Test Automation:** Yes

## 3. Test Scope

### 3.1 Methods to be Tested

| Method | Description |
|---|---|
| `getName()` | Returns the localized display name for the enum constant |
| `getByName(String name)` | Returns the enum constant matching the display name (case-insensitive); `null` if not found |

### 3.2 Equivalence Classes & Tests

#### Method: `getName()`

| Equivalence Class | Input | Expected Output |
|---|---|---|
| `BLACKBOARD` | — | `"Wandtafel"` |
| `WHITEBOARD` | — | `"Whiteboard"` |
| `FLIPCHART` | — | `"Flipchart"` |
| `PROJECTOR` | — | `"Beamer"` |
| `AIR_CONDITIONER` | — | `"Klimaanlage"` |

#### Method: `getByName(String name)`

| Equivalence Class | Input | Expected Output |
|---|---|---|
| Exact match | `"Whiteboard"`, `"Beamer"` | Correct enum constant |
| Case-insensitive match | `"klimaanlage"`, `"WANdtafEL"` | Correct enum constant |
| Unknown name | `"UnknownInfra"` | `null` |
| Null input | `null` | `NullPointerException` thrown |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All constants and lookup paths are tested including case-insensitive matching and null guard.
