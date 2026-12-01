```mermaid
classDiagram
direction BT

class DatabaseConnectionProbe {
    - Environment environment
    - ObjectProvider~DataSource~ dataSourceProvider
    + status() Map~String,Object~
}
```
