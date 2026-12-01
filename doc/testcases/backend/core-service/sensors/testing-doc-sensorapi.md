# Test Documentation for Class `FileSensorAPI.java`

## 1. Introduction

`FileSensorAPI` is an implementation of the `SensorAPI` interface that simulates the sensor data using a file.

## 2. Test Strategy

- **Test Level:** Unit Test
- **Test Tool:** JUnit Jupiter
- **Test Automation:** Yes

## 3. Test Scope

### 3.1 Methods to be Tested

| Method                         | Description                                                                                      |
|--------------------------------|--------------------------------------------------------------------------------------------------|
| `FileSensorAPI(Path)`          | constructor that validates the file path and caches sensor data                                  |
| `getOccupancy(String)`         | returns an `Optional<RoomOccupancy>` containing the room name and number of people in the room   |
| `getKnownRoomIds()`            | returns a sorted list of all room IDs present in the sensor data file                            |
| `refresh()`                    | reloads sensor data from the file into the cache                                                 |

> Note: This class is implemented using the Jackson Library.
> The tests assume that the used library functions work correctly.

### 3.2 Equivalence Classes & Tests

### Constructor: `FileSensorAPI(Path)`

| Equivalence Class | Input                  | Expected Outcome                                    |
|-------------------|------------------------|-----------------------------------------------------|
| valid values      | valid JSON file path   | `FileSensorAPI` created with all fields set         |
| empty file        | empty file             | `FileSensorAPI` created with all fields set         |
| null file         | `null`                 | `NullPointerException` thrown                       |
| file not found    | non-existing file path | `FileNotFoundException` thrown                      |



### Method: `getOccupancy(String roomId)`

| Equivalence Class   | Input                       | Expected Outcome                    |
|---------------------|-----------------------------|-------------------------------------|
| valid roomId        | valid room name in the file | `RoomOccupancy` returned            |
| non existing roomId | `"ZL O7.01"`                | empty `Optional` returned           |
| null id             | `null`                      | empty `Optional` returned           |
| blank id            | `"  "` (whitespace only)    | empty `Optional` returned           |

## 4. Test Coverage

Test coverage was last updated on 01.12.2025.

- Method Coverage: `100%`
- Branch Coverage: `83%`
- Line Coverage: `95%`

## 5. Conclusion

This class has been thoroughly tested for all specified equivalence classes. The tests ensure that the `FileSensorAPI` behaves as expected under various conditions.