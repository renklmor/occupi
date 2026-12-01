# Spring Boot Backend Setup (Occupi)

> The migration from JavaFX to Spring Boot is complete. This document serves as a backend setup and operations reference.

---

## Quick Commands

### Local development (simulation mode, H2, no DB required)
```powershell
.\gradlew.bat :backend:core-service:bootRun
```

### Run with local PostgreSQL
```powershell
.\gradlew.bat :backend:core-service:bootRun --args="--spring.profiles.active=local"
```

### Run tests
```powershell
.\gradlew.bat test
```

### Check if backend is running
```powershell
netstat -ano | findstr :8080
Invoke-RestMethod -Uri "http://localhost:8080/api/health" -Method Get
Invoke-RestMethod -Uri "http://localhost:8080/api/rooms?page=0&size=5" -Method Get
```

### Kill a process by PID
```powershell
Stop-Process -Id <PID> -Force
```

### Test via browser console
```js
fetch("http://localhost:8080/api/rooms?page=0&size=5")
  .then(r => r.json())
  .then(data => console.log(data))
  .catch(err => console.error(err));
```

---

## Architecture

The backend is a Spring Boot multi-module Gradle project:

| Module | Role |
|---|---|
| `core-service` | Main backend: REST API, auth, business logic, frontend static assets |
| `sensor-service` | Sensor backend: Raspberry Pi ingestion, occupancy exposure |
| `sensor-contract` | Shared compile-time contract (`SensorAPI`, `RoomOccupancy`) |
| `db-connector` | Shared JPA entity/repository for real sensor readings |

Both services communicate **indirectly through the shared PostgreSQL database** — no direct HTTP calls between them.

---

## Spring Profiles

| Profile | DB | Use case |
|---|---|---|
| `simulation` (default) | H2 in-memory, JSON-seeded | Local dev, CI, unit tests |
| `local` | PostgreSQL on localhost | Integration testing with real DB |
| `prod` | PostgreSQL on server | Production deployment |

In `simulation` mode, file-based mock implementations are wired automatically via `SimulationConfig`.

---

## Deployment (Production)

Deployment is **native install** on a Linux VM (Ubuntu), not Docker.

- Frontend is built into `backend/core-service/src/main/resources/static/` and served by Spring Boot.
- `occupi.service` and `occupi-sensor.service` are systemd unit files in `deploy/`.
- PostgreSQL runs locally on the VM, not exposed to the internet.
- Deployment scripts: `deploy/deploy.ps1` (Windows) and `deploy/deploy-on-runner.sh` (CI runner).

See `deploy/` for all scripts and the GitHub runner setup guide.

---

## Key Endpoints

Both `/api/...` and `/api/v1/...` path prefixes are accepted for all endpoints.

| Endpoint | Description |
|---|---|
| `GET /api/health` | Liveness check |
| `GET /api/system/status` | Full readiness report (DB, sensor, reservation, storage) |
| `GET /api/rooms` | Paginated, filtered room search |
| `GET /api/rooms/{id}/events` | Events for a room |
| `GET /api/rooms/{id}/reservations` | Reservations for a room |
| `GET /api/rooms/{id}/history` | Occupancy history for a room |
| `GET /api/rooms/{id}/prediction` | Utilisation prediction for a room |
| `POST /api/auth/login` | Login (returns JWT) |
| `POST /api/auth/register` | Register (`@zhaw.ch` required, email verification sent) |
| `GET /api/auth/verify` | Email verification link handler |
| `POST /api/auth/guest` | Guest session |
| `GET /api/favorites` | List favourite rooms (authenticated) |
| `POST /api/favorites/{roomId}` | Add favourite |
| `DELETE /api/favorites/{roomId}` | Remove favourite |
| `POST /api/feedback` | Submit feedback (sent via SMTP) |
| `GET /api/admin/users` | List users (ADMIN/SUPER_ADMIN only) |

---

## Authentication

- JWT-based, stateless (no server-side sessions).
- Registration requires a `@zhaw.ch` email address and email verification before login is allowed.
- Passwords are BCrypt-hashed.
- Roles: `USER`, `ADMIN`, `SUPER_ADMIN`.
- Super-admin accounts are seeded on startup via `UserSeeder` (passwords rotated on each run).
- SWITCH edu-ID integration is not implemented; the current auth is self-contained.
