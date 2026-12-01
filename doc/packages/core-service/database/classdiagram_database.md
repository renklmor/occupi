```mermaid
classDiagram
direction BT

class DatabaseBuildingStorageAPI {
    - BuildingRepository buildingRepository
    + getBuildings() List~Building~
    + saveBuildings(List~Building~) void
}

class DatabaseHistoryAPI {
    - SensorReadingJsonRepository sensorReadingJsonRepository
    - UsageHistoryRepository usageHistoryRepository
    + getRoomUsageHistory(String) Map~LocalDateTime,Integer~
    + addUsageEntry(String, LocalDateTime, int) void
}

class DatabaseManager {
    - DataSource dataSource
    + initializeSchema() void
    + isDatabaseEmpty() boolean
    + getConnection() Connection
    + close() void
}

class DatabaseReservationAPI {
    - ReservationRepository reservationRepository
    + getReservations() List~RoomReservation~
    + addReservation(String, LocalDateTime, LocalDateTime) void
}

class DatabaseSensorAPI {
    - SensorReadingJsonRepository sensorReadingJsonRepository
    + getOccupancy(String) Optional~RoomOccupancy~
    + getKnownRoomIds() List~String~
    + refresh() void
}

class JsonDataSeeder {
    - BuildingRepository buildingRepository
    - JpaDomainMapper jpaDomainMapper
    + seed(List~Building~) void
}

namespace jpa {
    class BuildingRepository {
        <<Interface>>
    }

    class EventRepository {
        <<Interface>>
    }

    class ReservationRepository {
        <<Interface>>
        + findAllByOrderByRoomIdAscStartTimeAsc() List~ReservationEntity~
    }

    class RoomRepository {
        <<Interface>>
    }

    class SensorReadingJsonRepository {
        <<Interface>>
        + findFirstByRoomIdOrderByRecordedAtDesc(String) Optional~SensorReadingJsonEntity~
        + findDistinctRoomIds() List~String~
    }

    class UsageHistoryRepository {
        <<Interface>>
        + findByRoomId(String) List~UsageHistoryEntity~
    }

    class JpaDomainMapper {
        + toEntity(Building)$ BuildingEntity
        + toDomain(BuildingEntity)$ Building
    }
}

DatabaseBuildingStorageAPI ..|> BuildingStorageAPI
DatabaseBuildingStorageAPI --> BuildingRepository
DatabaseBuildingStorageAPI ..> JpaDomainMapper

DatabaseHistoryAPI ..|> HistoryAPI
DatabaseHistoryAPI --> SensorReadingJsonRepository
DatabaseHistoryAPI --> UsageHistoryRepository

DatabaseReservationAPI ..|> ReservationAPI
DatabaseReservationAPI --> ReservationRepository

DatabaseSensorAPI ..|> SensorAPI
DatabaseSensorAPI --> SensorReadingJsonRepository

JsonDataSeeder --> BuildingRepository
JsonDataSeeder ..> JpaDomainMapper
```
