# SonarQube — Local Static Analysis

This folder provides a Docker Compose setup to run a local SonarQube instance for static code analysis of the Occupi backend.

---

## What Is SonarQube?

SonarQube inspects source code for bugs, code smells, security vulnerabilities, and test coverage gaps. Running it locally lets you catch issues before pushing to CI.

---

## Prerequisites

- [Docker](https://docs.docker.com/get-docker/) and Docker Compose installed
- At least **3 GB of free RAM** (SonarQube requirement)
- The host kernel parameter `vm.max_map_count` must be ≥ 262144 (see below)

---

## Quick Start

### 1. Create the environment file

```bash
cp .env.example .env
```

Edit `.env` and set:

```env
SONAR_DB_USER=sonar
SONAR_DB_PASSWORD=change_me
SONAR_DB_NAME=sonar
```

### 2. Start SonarQube

```bash
cd deploy/sonarqube
docker compose up -d
```

SonarQube is ready when you see `SonarQube is operational` in the logs:

```bash
docker compose logs -f sonarqube
```

Open **http://localhost:9000** in your browser. Default credentials: `admin` / `admin` (you will be asked to change the password on first login).

### 3. Create a project and token

1. Log in → **Create Project** → **Manually**.
2. Give it a name (e.g. `occupi`) and a project key (e.g. `occupi`).
3. Under **Administration → Security → Users → admin → Tokens**, generate a new token. Save it for the next step.

### 4. Run analysis from the project root

```bash
# From the repository root
./gradlew test jacocoTestReport sonarqube \
  -Dsonar.projectKey=occupi \
  -Dsonar.host.url=http://localhost:9000 \
  -Dsonar.token=<your-token>
```

The results appear in the SonarQube UI after the scan finishes.

---

## Docker Compose Services

| Service | Image | Port | Description |
|---|---|---|---|
| `sonarqube` | `sonarqube:lts-community` | `9000` | SonarQube web UI and analysis engine |
| `sonarqube-db` | `postgres:16-alpine` | — (internal) | PostgreSQL database for SonarQube |

All data is stored in named Docker volumes so it survives container restarts:

| Volume | Contents |
|---|---|
| `sonarqube_data` | SonarQube analysis data and projects |
| `sonarqube_logs` | SonarQube log files |
| `sonarqube_extensions` | Installed plugins |
| `sonarqube_pg_data` | PostgreSQL data directory |

---

## Common Commands

```bash
# Start in background
docker compose up -d

# Stop (keeps volumes)
docker compose down

# Stop and delete all data (full reset)
docker compose down -v

# View SonarQube logs
docker compose logs -f sonarqube

# View database logs
docker compose logs -f sonarqube-db
```

---

## Troubleshooting

### `max virtual memory areas vm.max_map_count [65530] is too low`

SonarQube's Elasticsearch requires a higher value. Apply it temporarily:

```bash
sudo sysctl -w vm.max_map_count=262144
```

To make it permanent, add to `/etc/sysctl.conf`:

```
vm.max_map_count=262144
```

### SonarQube is slow to start

First startup can take 2–3 minutes while the database schema is initialized. Watch the logs:

```bash
docker compose logs -f sonarqube
```

### Analysis fails with "project not found"

Ensure the `sonar.projectKey` in your Gradle command matches the key you entered when creating the project in the UI.
