# Class Diagrams — Package Overview

This folder contains UML class diagrams for every Java package in the Occupi backend.  
Each diagram is written in **Mermaid** syntax and lives inside a Markdown file alongside the package it describes.

---

## Folder Structure

```
packages/
├── module-dependencies/        # High-level module dependency diagram
├── core-service/               # Spring Boot main application
│   ├── api/                    # REST controllers (exposed HTTP endpoints)
│   ├── auth/                   # JWT auth, user entity, roles, seeder
│   ├── config/                 # Spring Security, CORS, simulation wiring
│   ├── controllers/            # BuildingController + domain logic
│   ├── database/               # DB-backed API implementations + JPA layer
│   ├── favorite/               # User favourite rooms
│   ├── feedback/               # Feedback endpoint + email dispatch
│   ├── health/                 # Readiness / health check service
│   ├── history/                # HistoryAPI interface + file simulation
│   ├── model/                  # Domain model (Building, Room, Event, …)
│   ├── persistence/            # DatabaseConnectionProbe
│   ├── prediction/             # Room occupancy prediction
│   ├── reservation/            # ReservationAPI interface + file simulation
│   ├── search/                 # Search / filter DTOs and pagination
│   ├── sensors/                # FileSensorAPI (simulation mode)
│   ├── storage/                # BuildingStorageAPI interface + file impl
│   └── util/                   # JsonReader, FileValidator, Weekdays
├── sensor-contract/
│   └── sensors.api/            # SensorAPI interface + RoomOccupancy record
└── sensor-service/             # Standalone sensor ingestion service
    ├── api/                    # SensorController
    ├── database/               # SensorReadingService (DB-backed SensorAPI)
    └── sensors/                # RaspberryPiSensorWatcher + FileSensorAPI
```

---

## Diagrams at a Glance

| Diagram | File |
|---------|------|
| Module dependencies | [module-dependencies/classdiagram_module_dependencies.md](module-dependencies/classdiagram_module_dependencies.md) |
| api | [core-service/api/classdiagram_api.md](core-service/api/classdiagram_api.md) |
| auth | [core-service/auth/classdiagram_auth.md](core-service/auth/classdiagram_auth.md) |
| config | [core-service/config/classdiagram_config.md](core-service/config/classdiagram_config.md) |
| controllers | [core-service/controllers/classdiagram_controllers.md](core-service/controllers/classdiagram_controllers.md) |
| database | [core-service/database/classdiagram_database.md](core-service/database/classdiagram_database.md) |
| favorite | [core-service/favorite/classdiagram_favorite.md](core-service/favorite/classdiagram_favorite.md) |
| feedback | [core-service/feedback/classdiagram_feedback.md](core-service/feedback/classdiagram_feedback.md) |
| health | [core-service/health/classdiagram_health.md](core-service/health/classdiagram_health.md) |
| history | [core-service/history/classdiagram_history.md](core-service/history/classdiagram_history.md) |
| model | [core-service/model/classdiagram_model.md](core-service/model/classdiagram_model.md) |
| persistence | [core-service/persistence/classdiagram_persistence.md](core-service/persistence/classdiagram_persistence.md) |
| prediction | [core-service/prediction/classdiagram_prediction.md](core-service/prediction/classdiagram_prediction.md) |
| reservation | [core-service/reservation/classdiagram_reservation.md](core-service/reservation/classdiagram_reservation.md) |
| search | [core-service/search/classdiagram_search.md](core-service/search/classdiagram_search.md) |
| sensors (core-service) | [core-service/sensors/classdiagram_sensors.md](core-service/sensors/classdiagram_sensors.md) |
| storage | [core-service/storage/classdiagram_storage.md](core-service/storage/classdiagram_storage.md) |
| util | [core-service/util/classdiagram_util.md](core-service/util/classdiagram_util.md) |
| sensors.api (sensor-contract) | [sensor-contract/sensors.api/classdiagram_sensors_api.md](sensor-contract/sensors.api/classdiagram_sensors_api.md) |
| sensor-service/api | [sensor-service/api/classdiagram_api.md](sensor-service/api/classdiagram_api.md) |
| sensor-service/database | [sensor-service/database/classdiagram_database.md](sensor-service/database/classdiagram_database.md) |
| sensor-service/sensors | [sensor-service/sensors/classdiagram_sensors.md](sensor-service/sensors/classdiagram_sensors.md) |

---

## How to View the Diagrams

The diagrams use [Mermaid](https://mermaid.js.org/) syntax embedded in Markdown fences (` ```mermaid `).  
Several tools render them natively:

### VS Code (recommended for local development)
Install one of these extensions:

- **[Markdown Preview Mermaid Support](https://marketplace.visualstudio.com/items?itemName=bierner.markdown-mermaid)** — adds Mermaid rendering to the built-in Markdown preview.  
  Open any `.md` file → `Ctrl+Shift+V` (or the preview icon) to see the diagram.
- **[Mermaid Preview](https://marketplace.visualstudio.com/items?itemName=vstirbu.vscode-mermaid-preview)** — dedicated preview panel for `.mmd` and `.md` files.

### GitHub
GitHub renders Mermaid diagrams natively in Markdown files (no extensions needed).  
Just push the files and view them in the repository browser.

### Online editor
Paste any diagram block into **[mermaid.live](https://mermaid.live)** for instant rendering and export.

### IntelliJ IDEA
Install the **[Mermaid](https://plugins.jetbrains.com/plugin/20146-mermaid)** plugin.  
The Markdown preview will then render `mermaid` blocks inline.

---

## Diagram Format

All diagrams use the `classDiagram` diagram type. Notation used:

| Symbol | Meaning |
|--------|---------|
| `<<Interface>>` | Java interface |
| `<<Record>>` | Java record |
| `<<enumeration>>` | Java enum |
| `<<Entity>>` | JPA entity class |
| `<<Exception>>` | Exception class |
| `+` / `-` | public / private member |
| `$` suffix | static method |
| `~T~` | generic type parameter |
| `-->` | association / dependency field |
| `..|>` | implements interface |
| `--|>` | extends class |
| `*--` | composition |
| `..>` | uses / returns type |
