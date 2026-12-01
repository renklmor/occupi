#!/bin/bash
# Deploy script executed by the self-hosted GitHub runner.
# This script expects to run on the same server where Occupi is hosted.

set -euo pipefail

APP_DIR="/opt/occupi"
SERVICE_NAME="occupi"
SENSOR_SERVICE_NAME="occupi-sensor"
JAR_SOURCE=""
SENSOR_JAR_SOURCE=""

for jar in backend/core-service/build/libs/*.jar; do
    if [[ "$jar" != *"-plain.jar" ]]; then
        JAR_SOURCE="$jar"
        break
    fi
done

for jar in backend/sensor-service/build/libs/*.jar; do
    if [[ "$jar" != *"-plain.jar" ]]; then
        SENSOR_JAR_SOURCE="$jar"
        break
    fi
done

if [[ -z "${JAR_SOURCE}" ]]; then
    echo "No bootable jar found in backend/core-service/build/libs."
    exit 1
fi

if [[ -z "${SENSOR_JAR_SOURCE}" ]]; then
    echo "No bootable jar found in backend/sensor-service/build/libs."
    exit 1
fi

echo "Deploying ${JAR_SOURCE} to ${APP_DIR}..."
echo "Deploying ${SENSOR_JAR_SOURCE} to ${APP_DIR}..."
sudo mkdir -p "${APP_DIR}/data" "${APP_DIR}/logs"

# Keep a backup of the current JARs so the CD pipeline can roll back on failure
if sudo test -f "${APP_DIR}/occupi.jar"; then
    sudo cp "${APP_DIR}/occupi.jar" "${APP_DIR}/occupi.jar.bak"
    echo "Backup of previous core JAR saved to ${APP_DIR}/occupi.jar.bak"
fi
if sudo test -f "${APP_DIR}/occupi-sensor.jar"; then
    sudo cp "${APP_DIR}/occupi-sensor.jar" "${APP_DIR}/occupi-sensor.jar.bak"
    echo "Backup of previous sensor JAR saved to ${APP_DIR}/occupi-sensor.jar.bak"
fi

sudo cp "${JAR_SOURCE}" "${APP_DIR}/occupi.jar"
sudo cp "${SENSOR_JAR_SOURCE}" "${APP_DIR}/occupi-sensor.jar"
sudo cp deploy/occupi.service "/etc/systemd/system/${SERVICE_NAME}.service"
sudo cp deploy/occupi-sensor.service "/etc/systemd/system/${SENSOR_SERVICE_NAME}.service"
sudo cp deploy/occupi-health-monitor.service deploy/occupi-health-monitor.timer /etc/systemd/system/
sudo cp deploy/health-check.sh deploy/monitor-occupi.sh "${APP_DIR}/"
sudo chmod 755 "${APP_DIR}/health-check.sh" "${APP_DIR}/monitor-occupi.sh"
sudo mkdir -p /var/lib/occupi-health-monitor

if [[ -d "backend/core-service/src/main/resources/jsonData" ]]; then
    sudo mkdir -p "${APP_DIR}/data"
    sudo cp backend/core-service/src/main/resources/jsonData/buildingData/BuildingData.json "${APP_DIR}/data/BuildingData.json"
    sudo cp backend/core-service/src/main/resources/jsonData/reservationData/ReservationData.json "${APP_DIR}/data/ReservationData.json"
    sudo cp backend/core-service/src/main/resources/jsonData/sensorData/SensorData.json "${APP_DIR}/data/SensorData.json"
    sudo cp backend/core-service/src/main/resources/jsonData/historyData/HistoryData.json "${APP_DIR}/data/HistoryData.json"
fi

sudo chown -R occupi:occupi "${APP_DIR}"
sudo chmod 755 "${APP_DIR}"
sudo chmod 755 "${APP_DIR}/data" "${APP_DIR}/logs"

sudo systemctl daemon-reload
sudo systemctl enable "${SERVICE_NAME}" "${SENSOR_SERVICE_NAME}"
sudo systemctl restart "${SERVICE_NAME}"
sudo systemctl restart "${SENSOR_SERVICE_NAME}"

# Give the JVM a moment to attempt startup before checking status
sleep 5

echo "--- ${SERVICE_NAME} status ---"
sudo systemctl --no-pager --full status "${SERVICE_NAME}" || true
echo "--- ${SENSOR_SERVICE_NAME} status ---"
sudo systemctl --no-pager --full status "${SENSOR_SERVICE_NAME}" || true

# If either service already failed, print the journal so the CI log shows the root cause
if ! sudo systemctl is-active --quiet "${SERVICE_NAME}"; then
    echo ""
    echo "!!! ${SERVICE_NAME} is NOT active — printing last 60 journal lines for diagnosis:"
    sudo journalctl -u "${SERVICE_NAME}" -n 60 --no-pager
    echo "!!! Deploy step will continue, but health check will fail below."
fi
if ! sudo systemctl is-active --quiet "${SENSOR_SERVICE_NAME}"; then
    echo ""
    echo "!!! ${SENSOR_SERVICE_NAME} is NOT active — printing last 60 journal lines for diagnosis:"
    sudo journalctl -u "${SENSOR_SERVICE_NAME}" -n 60 --no-pager
    echo "!!! Deploy step will continue, but health check will fail below."
fi

echo "Deployment finished."
echo "Run: sudo systemctl enable --now occupi-health-monitor.timer to start the health monitor"