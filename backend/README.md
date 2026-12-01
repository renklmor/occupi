# Backend Modules

This backend is split into four modules to keep responsibilities clear, reduce coupling, and make refactoring/deployment safer.

## Why this split exists

- `core-service` should focus on business features for rooms/search/auth and not own sensor ingestion details.
- `sensor-service` should focus on receiving sensor data and exposing occupancy data.
- `sensor-contract` provides a stable interface between both services.
- `db-connector` centralizes shared JPA persistence types so entity/repository code is not duplicated.

In short: **contract-first integration + shared persistence building blocks + isolated runtime responsibilities**.

## Module overview

### `core-service`

Main application backend for end-user features.

**Owns:**
- room search and filtering APIs
- business logic for buildings/rooms/history/auth
- frontend static asset packaging for Spring Boot

**Depends on:**
- `sensor-contract` (to call sensor data via shared interface)
- `db-connector` (to reuse database entities/repositories)

**Does not own:**
- sensor ingestion pipeline and sensor runtime concerns

### `db-connector`

Shared persistence module (`java-library`) with JPA-related types.

**Owns:**
- shared entities/repositories used by backend modules
- JPA dependency baseline for consumers

**Why it exists:**
- avoids duplicating DB model code in multiple services
- keeps persistence model versioned in one place

### `sensor-contract`

Small, dependency-light contract module (`java-library`).

**Owns:**
- `SensorAPI` interface
- `RoomOccupancy` DTO (and related sensor API contract types)

**Why it exists:**
- both services compile against the same API contract
- implementation can change without changing consumers
- prevents direct tight coupling between service internals

### `sensor-service`

Dedicated sensor backend runtime.

**Owns:**
- ingestion from simulated/real sensor sources
- persistence of sensor readings
- HTTP endpoints that expose occupancy information
- sensor-specific security/runtime configuration

**Depends on:**
- `sensor-contract` (shared sensor API types)
- `db-connector` (shared JPA model)

## Dependency direction (important)

Target direction is:

`core-service` -> `sensor-contract` <- `sensor-service`

and shared persistence:

`core-service` -> `db-connector` <- `sensor-service`

This prevents circular dependencies and keeps contracts stable.

## Typical data flow

1. Sensors (or simulation) feed data into `sensor-service`.
2. `sensor-service` stores readings (via `db-connector` model) and exposes occupancy APIs.
3. `core-service` reads latest occupancy from the shared DB (via `DatabaseSensorAPI`) and combines it with room/business features.

## Where to put new code

- Add/adjust business endpoints for app users -> `core-service`
- Add sensor ingestion/source adapters/security for sensor runtime -> `sensor-service`
- Add shared sensor DTO/interface used by both -> `sensor-contract`
- Add shared JPA entity/repository used by multiple modules -> `db-connector`

If a change would force `core-service` to import internals from `sensor-service`, move that shared piece to `sensor-contract` (API types) or `db-connector` (persistence types).

## Current runtime communication model

- `core-service` and `sensor-service` do not call each other directly over HTTP.
- Both services communicate indirectly through the shared database.
- `sensor-contract` remains a shared compile-time contract module for common sensor types.

