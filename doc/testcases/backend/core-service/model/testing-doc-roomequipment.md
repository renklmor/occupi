# Test Documentation for Record `RoomEquipment.java`

## 1. Introduction

The record `RoomEquipment` represents the technical equipment available in a room, including the number of wall plugs,
WiFi quality rating, and a set of `RoomInfrastructure` items (e.g. `PROJECTOR`, `WHITEBOARD`, `FLIPCHART`,
`BLACKBOARD`, `AIR_CONDITIONING`).

## 2. Test Strategy

- **Test Level:** Unit Test
- **Test Tool:** JUnit Jupiter
- **Test Automation:** Yes

## 3. Test Scope

### 3.1 Methods to be Tested

| Method                                                            | Description                                    |
|-------------------------------------------------------------------|------------------------------------------------|
| `RoomEquipment(int wallplugs, int wifiQuality, Set<RoomInfrastructure> roomInfrastructure)` | constructor of the record |
| `wallplugs()`                                                     | returns the number of wall plugs               |
| `wifiQuality()`                                                   | returns the WiFi quality rating (0–5)          |
| `roomInfrastructure()`                                            | returns unmodifiable set of `RoomInfrastructure` items |
| `addRoomInfrastructure(RoomInfrastructure roomInfrastructure)`    | adds a `RoomInfrastructure` item to the set    |
| `removeRoomInfrastructure(RoomInfrastructure roomInfrastructure)` | removes a `RoomInfrastructure` item from the set |

### 3.2 Equivalence Classes & Tests

#### Method: `RoomEquipment(int wallplugs, int wifiQuality, Set<RoomInfrastructure> roomInfrastructure)`

| Equivalence Class          | Inputs                    | Expected Output                             |
|----------------------------|---------------------------|---------------------------------------------|
| valid fields               | all valid non-null values | `RoomEquipment` created with all fields set |
| negative wallplugs         | wallplugs < 0             | `IllegalArgumentException` thrown           |
| excessive wallplugs        | wallplugs > 50            | `IllegalArgumentException` thrown           |
| zero wallplugs             | wallplugs = 0             | `RoomEquipment` created                     |
| negative wifiQuality       | wifiQuality < 0           | `IllegalArgumentException` thrown           |
| excessive wifiQuality      | wifiQuality > 5           | `IllegalArgumentException` thrown           |
| zero wifiQuality           | wifiQuality = 0           | `RoomEquipment` created                     |
| max wifiQuality            | wifiQuality = 5           | `RoomEquipment` created                     |
| null roomInfrastructure    | `null` set                | `NullPointerException` thrown               |
| empty roomInfrastructure   | empty set                 | `RoomEquipment` created with empty set      |

#### Method: `wallplugs()`

| Equivalence Class  | Inputs  | Expected Output                 |
|--------------------|---------|---------------------------------|
| wallplugs returned | nothing | returns current wallplugs value |

#### Method: `wifiQuality()`

| Equivalence Class    | Inputs  | Expected Output                   |
|----------------------|---------|-----------------------------------|
| wifiQuality returned | nothing | returns current wifiQuality value |

#### Method: `roomInfrastructure()`

| Equivalence Class               | Inputs                         | Expected Output                                |
|---------------------------------|--------------------------------|------------------------------------------------|
| infrastructure set returned     | nothing                        | returns unmodifiable set of `RoomInfrastructure` |
| unmodifiable set                | attempt to modify returned set | `UnsupportedOperationException` thrown         |

## 4. Test Coverage

Test coverage was last updated on 10.11.2025.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

This class has been thoroughly tested to ensure that all methods function as expected, including validation of inputs and correct handling of edge cases. The tests confirm that the `RoomEquipment` record behaves correctly under various scenarios.
