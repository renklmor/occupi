# Testing Concept Occupi

## Testing Strategy

Where possible, all public methods are tested for correct functionality using unit tests. We use `JUnit Jupiter` and
`Mockito` for this. The test classes are created according to the scheme {Class name}Test and are stored in the /test
directory. All tests should have a meaningful error message and are documented in the code.

Classes that cannot be tested with unit tests because they are responsible for the UI are
tested manually. A test protocol with all relevant cases is created for this purpose.
The final product should work within a `gradle` environment.

## Responsibilities

The implementation of unit test is distributed across team members. The person that wrote a class should **NOT** be responsible for writing the tests to avoid possible testing bias. The test case documentation serves as a guideline for test implementation.

## Timeline

The test and the test protocol are written simultaneously during programming. This allows classes and methods to be
tested as soon as they are implemented. For certain classes, it is necessary to write additional suitable test cases
after implementation in order to increase test coverage. The manual tests are executed during programming if necessary.
After completion of the program, the tests are all executed again. The test protocol is then created. For found issues,
the tester will open GitHub Issues.

## Possible Problems

All methods that use the UI are difficult to check using automated tests. Here, the output must be checked for
correctness by the tester.

## Overview

By clicking on the class name, you can jump to the corresponding test class documentation. The test classes marked with
manual have to be tested manually.

All testing-doc files are located under `doc/testcases/backend/` and mirror the Java test package structure.

### core-service — `api`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [HealthController](backend/core-service/api/testing-doc-healthcontroller.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [RoomController](backend/core-service/api/testing-doc-roomcontroller.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [RoomHistoryController](backend/core-service/api/testing-doc-roomhistorycontroller.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [RoomPredictionController](backend/core-service/api/testing-doc-roompredictioncontroller.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [RoomReservationsController](backend/core-service/api/testing-doc-roomreservationscontroller.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `auth`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [AuthController](backend/core-service/auth/testing-doc-authcontroller.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [JwtAuthFilter](backend/core-service/auth/testing-doc-jwtauthfilter.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [JwtUtil](backend/core-service/auth/testing-doc-jwtutil.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [UserSeeder](backend/core-service/auth/testing-doc-userseeder.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `controllers`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [BuildingController](backend/core-service/controllers/testing-doc-buildingcontroller.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [BuildingControllerHealthState](backend/core-service/controllers/testing-doc-buildingcontrollerhealthstate.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `database`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [DatabaseBuildingStorageAPI](backend/core-service/database/testing-doc-databasebuildingstorageapi.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [DatabaseHistoryAPI](backend/core-service/database/testing-doc-databasehistoryapi.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [DatabaseManager](backend/core-service/database/testing-doc-databasemanager.md) | 100% | ~80% | ~90% | 11.05.2026 | Done |
| [DatabaseReservationAPI](backend/core-service/database/testing-doc-databasereservationapi.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [DatabaseSensorAPI](backend/core-service/database/testing-doc-databasesensorapi.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `feedback`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [FeedbackController](backend/core-service/feedback/testing-doc-feedbackcontroller.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `health`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [ReadinessService](backend/core-service/health/testing-doc-readinessservice.md) | 100% | ~80% | ~90% | 11.05.2026 | Done |

### core-service — `history.simulation`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [FileHistoryAPI](backend/core-service/history/simulation/testing-doc-historyapi.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `model`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [Building](backend/core-service/model/testing-doc-building.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [BuildingInfo](backend/core-service/model/testing-doc-buildinginfo.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [Event](backend/core-service/model/testing-doc-event.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [Room](backend/core-service/model/testing-doc-room.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [RoomEquipment](backend/core-service/model/testing-doc-roomequipment.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [RoomInfrastructure](backend/core-service/model/testing-doc-roominfrastructure.md) | 100% | 100% | 100% | 11.05.2026 | Done |
| [RoomType](backend/core-service/model/testing-doc-roomtype.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `persistence`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [DatabaseConnectionProbe](backend/core-service/persistence/testing-doc-databaseconnectionprobe.md) | ~50% | ~50% | ~50% | 11.05.2026 | Done |

### core-service — `prediction`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [RoomPredictionService](backend/core-service/prediction/testing-doc-roompredictionservice.md) | 100% | ~90% | ~95% | 11.05.2026 | Done |

### core-service — `reservation.simulation`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [FileReservationAPI](backend/core-service/reservation/simulation/testing-doc-filereservationapi.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `sensors`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [FileSensorAPI](backend/core-service/sensors/testing-doc-sensorapi.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### core-service — `storage`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [BuildingStorage](backend/core-service/storage/testing-doc-buildingstorage.md) | 100% | 100% | 100% | 11.05.2026 | Done |

### sensor-service — `database`

| Class Name | Method Coverage | Branch Coverage | Line Coverage | Last Updated | Status |
|---|---|---|---|---|---|
| [SensorReadingService](backend/sensor-service/database/testing-doc-sensorreadingservice.md) | 100% | 100% | 100% | 11.05.2026 | Done |
                    
