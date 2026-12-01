# Deployment — Occupi

This folder contains everything needed to build, deploy, and monitor Occupi on the production server (`<server-ip>`).

---

## Overview of Files

| File / Folder | Purpose |
|---|---|
| `deploy.ps1` | Manual deployment from a Windows machine (build + SCP + SSH) |
| `deploy-on-runner.sh` | Deployment script executed by the self-hosted GitHub Actions runner on the server |
| `setup-server.sh` | One-time server provisioning (Java 21, `occupi` user, directories, optional Nginx) |
| `health-check.sh` | Manual and CI health check (liveness + readiness probe, systemd service checks) |
| `monitor-occupi.sh` | Periodic health monitor called by the systemd timer; sends alert emails on failures |
| `occupi.service` | systemd unit for the core-service (Spring Boot) |
| `occupi-sensor.service` | systemd unit for the sensor-service (Spring Boot) |
| `occupi-health-monitor.service` | systemd oneshot unit that runs `monitor-occupi.sh` |
| `occupi-health-monitor.timer` | systemd timer — triggers the health monitor every 5 minutes |
| `.env.example` | Template for `/opt/occupi/.env` — copy to server, never commit real values |
| `github-runner-setup.md` | Step-by-step guide to register the self-hosted runner on the VM |
| `sonarqube/` | Local SonarQube instance via Docker Compose for static analysis |

---

## Server Layout

After a successful deployment, the server contains:

```
/opt/occupi/
├── occupi.jar          # core-service fat JAR
├── occupi-sensor.jar   # sensor-service fat JAR
├── occupi.jar.bak      # previous core-service JAR (rollback)
├── occupi-sensor.jar.bak
├── health-check.sh
├── monitor-occupi.sh
├── .env                # runtime secrets (never committed)
└── data/
    ├── BuildingData.json
    ├── ReservationData.json
    ├── SensorData.json
    └── HistoryData.json
```

---

## How Deployment Works

### Automated (CI/CD — recommended)

Every push to `main` triggers the GitHub Actions workflow:

1. Gradle builds both JARs (`core-service` + `sensor-service`).
2. The self-hosted runner (on the production server) executes `deploy-on-runner.sh`.
3. The script backs up the current JARs, copies the new ones, reloads systemd, and restarts both services.
4. `health-check.sh` runs to verify liveness and readiness before the pipeline succeeds.

To set up the runner for the first time, follow [github-runner-setup.md](github-runner-setup.md).

### Manual (Windows — `deploy.ps1`)

```powershell
# Build and deploy
.\deploy\deploy.ps1 -ServerIP <server-ip> -ServerUser ubuntu

# Build only (no upload)
.\deploy\deploy.ps1 -BuildOnly

# With explicit SSH key
.\deploy\deploy.ps1 -SshKeyPath "C:\path\to\key.pem"
```

The script:
1. Builds the React frontend (`npm run build:spring`).
2. Builds the Spring Boot JAR (`gradlew :backend:core-service:bootJar`).
3. Assembles a deployment package under `deploy/package/`.
4. Uploads the package to `/tmp/occupi/` on the server via SCP.
5. Runs `setup-server.sh` and starts the service over SSH.

---

## First-Time Server Setup

Run once on a fresh Ubuntu 24.04 VM:

```bash
# Basic setup (Java 21, occupi user, directories)
sudo ./setup-server.sh

# With Nginx reverse proxy
sudo ./setup-server.sh --with-nginx --server-name occupi.example.com
```

Then place the secrets file:

```bash
sudo cp /tmp/occupi/.env.example /opt/occupi/.env
sudo nano /opt/occupi/.env   # fill in DB password, JWT secret, etc.
```

---

## Environment Variables (`.env`)

See `.env.example` for the full template. Key variables:

| Variable | Description |
|---|---|
| `SPRING_DATASOURCE_URL` | JDBC URL for PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | Database user |
| `SPRING_DATASOURCE_PASSWORD` | Database password |
| `JWT_SECRET` | HMAC-SHA256 signing secret (generate with `openssl rand -hex 64`) |
| `JWT_EXPIRATION_MS` | Token lifetime in ms (default `86400000` = 24 h) |
| `APP_BASE_URL` | Public application URL used for generated links |
| `APP_CORS_ALLOWED_ORIGINS` | Comma-separated browser origins allowed to call the API |
| `SENSOR_WATCH_DIR` | Directory the sensor-service watches for incoming CSV/JSON files |
| `SENSOR_API_TOKEN` | Optional bearer token protecting the sensor REST API |

---

## systemd Services

| Service | Command |
|---|---|
| Start core-service | `sudo systemctl start occupi` |
| Start sensor-service | `sudo systemctl start occupi-sensor` |
| Check logs | `sudo journalctl -u occupi -f` |
| Check sensor logs | `sudo journalctl -u occupi-sensor -f` |

Both services run as the unprivileged `occupi` user with `NoNewPrivileges` and `PrivateTmp` hardening.

---

## Health Monitoring

### Manual check

```bash
# Against localhost
./health-check.sh

# Against a custom backend URL
./health-check.sh http://127.0.0.1:8080 https://occupi.example.com
```

The script checks liveness (`/api/health`), readiness (`/api/health/ready`), systemd service status, and optionally Nginx and the GitHub Actions runner.

### Periodic monitor (systemd timer)

Enable once after deployment:

```bash
sudo systemctl enable --now occupi-health-monitor.timer
```

- Runs every 5 minutes.
- Logs to the journal (`journalctl -u occupi-health-monitor`).
- Sends an alert email on first failure if `OCCUPI_ALERT_EMAIL` is set in `/opt/occupi/.env.monitor`.
- Optionally sends a recovery email when checks pass again (`OCCUPI_ALERT_ON_RECOVERY=true`).

---

## Static Analysis (SonarQube)

See [sonarqube/README.md](sonarqube/README.md).
