# Module Dependency Diagram

```mermaid
classDiagram
direction LR

class Frontend
class CoreService
class SensorService
class SensorContract
class DbConnector
class Database

Frontend --> CoreService : HTTP API
CoreService --> SensorContract : SensorAPI interface
SensorService --> SensorContract : SensorAPI implementation
CoreService --> DbConnector : JPA model
SensorService --> DbConnector : JPA model
DbConnector --> Database : schema/tables
CoreService --> Database : reads/writes
SensorService --> Database : reads/writes
```
