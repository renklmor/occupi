# Raspberry Pi Sensor Client

The Pi runs **independently of the Spring backend**. It collects room occupancy data and sends it every 10 minutes as a JSON file via SCP to the server. The backend polls the target directory and processes the files automatically.

---

## Architecture Overview

```
Raspberry Pi                              Server (<server-ip>)
    │                                             │
    │  reverse-ssh.service (on boot)              │
    │  autossh -R 2222:localhost:22 ─────────────► │  port 2222 → Pi:22
    │                                             │  (server can reach Pi via SSH)
    │                                             │
    │  occupi-sensor.service (every 10 min)       │
    │  read_sensor() → JSON                       │
    │  SCP → /var/occupi/sensor-data/incoming/ ──► │
    │                                             │  RaspberryPiSensorWatcher
    │                                             │  polls incoming/
    │                                             │  → parses JSON
    │                                             │  → DatabaseSensorAPI.insertReading()
    │                                             │  → sensor_readings (PostgreSQL)
    │                                             │  → moves file → processed/
```

---

## Prerequisites

- Python 3.9+
- SSH key `/home/pi/.ssh/PM4_key` already registered on the server (for SCP)
- `openssh-client` installed on the Pi

---

## JSON Format

The Pi sends a JSON array — a single file may contain readings for multiple rooms.

```json
[
  {
    "roomID": "ZL O3.01",
    "peopleInRoom": 12,
    "timestamp": "2026-04-13T14:30:00"
  }
]
```

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `roomID` | String | yes | Room ID — must match an ID in the database |
| `peopleInRoom` | Integer (≥ 0) | yes | Number of people currently in the room |
| `timestamp` | ISO-8601 String | no | Measurement time on the Pi; if omitted, the server uses its own current time |

---

## Python Client

### `/home/pi/occupi/sensor_client.py`

```python
#!/usr/bin/env python3
"""
Occupi Raspberry Pi Sensor Client
Reads sensor data and sends it every 10 minutes via SCP to the server.
"""

import json
import os
import subprocess
from datetime import datetime

# ── Configuration ──────────────────────────────────────────────────────────────
ROOM_ID          = "ZL O3.01"              # Room ID (must exist in the DB)
SERVER_USER      = "ubuntu"                # SSH user on the server
SERVER_HOST      = "<server-ip>"         # Server IP
SERVER_DIR       = "/var/occupi/sensor-data/incoming"
SSH_KEY_PATH     = "/home/pi/.ssh/PM4_key" # SSH key for SCP
# ──────────────────────────────────────────────────────────────────────────────


def read_sensor() -> int:
    """
    Returns the current number of people in the room.
    Replace with real sensor logic, for example:
      - GPIO pin (PIR / IR light barrier)
      - USB camera with OpenCV people counter
      - I2C sensor (e.g. Omron D6T)
    """
    # TODO: implement real sensor logic
    return 0


def build_payload(room_id: str, people_in_room: int) -> list[dict]:
    return [
        {
            "roomID": room_id,
            "peopleInRoom": people_in_room,
            "timestamp": datetime.now().strftime("%Y-%m-%dT%H:%M:%S"),
        }
    ]


def send_to_server(payload: list[dict]) -> bool:
    """Writes the payload as a JSON file and sends it to the server via SCP."""
    ts       = datetime.now().strftime("%Y%m%d_%H%M%S")
    filename = f"sensor_{ROOM_ID.replace(' ', '_')}_{ts}.json"
    tmp_path = f"/tmp/{filename}"

    with open(tmp_path, "w") as f:
        json.dump(payload, f)

    scp_cmd = [
        "scp",
        "-i", SSH_KEY_PATH,
        "-o", "StrictHostKeyChecking=no",
        "-o", "BatchMode=yes",
        tmp_path,
        f"{SERVER_USER}@{SERVER_HOST}:{SERVER_DIR}/{filename}",
    ]

    try:
        result = subprocess.run(scp_cmd, capture_output=True, text=True, timeout=30)
        if result.returncode == 0:
            print(f"[{datetime.now()}] Sent: {filename}")
            return True
        print(f"[{datetime.now()}] SCP error: {result.stderr.strip()}")
        return False
    except subprocess.TimeoutExpired:
        print(f"[{datetime.now()}] SCP timeout")
        return False
    finally:
        if os.path.exists(tmp_path):
            os.remove(tmp_path)


def main() -> None:
    print(f"Occupi Sensor Client started – room: {ROOM_ID}")
    people = read_sensor()
    payload = build_payload(ROOM_ID, people)
    send_to_server(payload)


if __name__ == "__main__":
    main()
```

> The client does **not** run in its own loop — the interval is controlled by the systemd timer (see below).

---

## Setup on the Pi

### 1. Place the script

```bash
mkdir -p /home/pi/occupi
# copy sensor_client.py to /home/pi/occupi/
chmod +x /home/pi/occupi/sensor_client.py
```

### 2. Manual test (single run)

```bash
python3 /home/pi/occupi/sensor_client.py
```

Verify the file arrived on the server:

```bash
ssh -i /home/pi/.ssh/PM4_key ubuntu@<server-ip> "ls /var/occupi/sensor-data/incoming/"
```

---

## Systemd Service (Autostart, every 10 minutes)

Two files are required: a **service** (runs the script) and a **timer** (triggers it every 10 minutes).

### `/etc/systemd/system/occupi-sensor.service`

```ini
[Unit]
Description=Occupi Sensor Client – single run
After=network-online.target
Wants=network-online.target

[Service]
Type=oneshot
User=pi
ExecStart=/usr/bin/python3 /home/pi/occupi/sensor_client.py
StandardOutput=journal
StandardError=journal
```

### `/etc/systemd/system/occupi-sensor.timer`

```ini
[Unit]
Description=Occupi Sensor Client – every 10 minutes
Requires=occupi-sensor.service

[Timer]
OnBootSec=1min
OnUnitActiveSec=10min
Unit=occupi-sensor.service

[Install]
WantedBy=timers.target
```

### Enable

```bash
sudo systemctl daemon-reload
sudo systemctl enable occupi-sensor.timer
sudo systemctl start occupi-sensor.timer

# Check status
sudo systemctl status occupi-sensor.timer
sudo systemctl list-timers occupi-sensor.timer

# View logs
journalctl -u occupi-sensor.service -f
```

---

## Server Configuration

The target directory must be owned by and writable to the `ubuntu` SSH user:

```bash
sudo mkdir -p /var/occupi/sensor-data/incoming
sudo chown ubuntu:ubuntu /var/occupi/sensor-data/incoming
```

Start the Spring backend (it will automatically poll the incoming directory):

```bash
java -jar occupi.jar --spring.profiles.active=prod
```
