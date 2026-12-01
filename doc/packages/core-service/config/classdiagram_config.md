```mermaid
classDiagram
direction BT

class SecurityConfig {
    - JwtAuthFilter jwtAuthFilter
    + securityFilterChain(HttpSecurity) SecurityFilterChain
}

class CorsConfig {
    + corsConfigurationSource() CorsConfigurationSource
}

class PasswordEncoderConfig {
    + passwordEncoder() PasswordEncoder
}

class SimulationConfig {
    + reservationAPI(JsonReader) ReservationAPI
    + sensorAPI(JsonReader) SensorAPI
    + historyAPI(JsonReader, Clock) HistoryAPI
    + buildingStorageAPI() BuildingStorageAPI
}

class SpaController {
    + forwardToIndex(HttpServletRequest) String
}

SecurityConfig --> JwtAuthFilter
SimulationConfig --> ReservationAPI
SimulationConfig --> SensorAPI
SimulationConfig --> HistoryAPI
SimulationConfig --> BuildingStorageAPI
```
