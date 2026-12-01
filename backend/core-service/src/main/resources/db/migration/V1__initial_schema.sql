-- ============================================================
-- Occupi Database Schema – V1 Initial
-- ============================================================

CREATE TABLE IF NOT EXISTS buildings (
    id          INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    short_name  VARCHAR(50)  NOT NULL,
    full_name   VARCHAR(255) NOT NULL,
    street      VARCHAR(255),
    postcode    VARCHAR(20),
    city        VARCHAR(100),
    department  VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS building_floors (
    building_id INT         NOT NULL,
    floor       VARCHAR(50) NOT NULL,
    PRIMARY KEY (building_id, floor),
    FOREIGN KEY (building_id) REFERENCES buildings(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rooms (
    id           INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    building_id  INT          NOT NULL,
    name         VARCHAR(255) NOT NULL UNIQUE,
    floor        VARCHAR(50),
    occupancy    INT          DEFAULT 0,
    seats        INT          DEFAULT 0,
    accessible   BOOLEAN      DEFAULT FALSE,
    status       VARCHAR(50),
    wallplugs    INT          DEFAULT 0,
    wifi_quality INT          DEFAULT 0,
    description  TEXT,
    room_type    VARCHAR(50),
    FOREIGN KEY (building_id) REFERENCES buildings(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS room_infrastructure (
    room_id        INT          NOT NULL,
    infrastructure VARCHAR(100) NOT NULL,
    PRIMARY KEY (room_id, infrastructure),
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS events (
    id          INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id     INT          NOT NULL,
    title       VARCHAR(255),
    description TEXT,
    start_date  TIMESTAMP,
    end_date    TIMESTAMP,
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS event_tags (
    event_id INT          NOT NULL,
    tag      VARCHAR(255) NOT NULL,
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS reservations (
    id         INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id    VARCHAR(255) NOT NULL,
    start_time TIMESTAMP    NOT NULL,
    end_time   TIMESTAMP    NOT NULL
);

CREATE TABLE IF NOT EXISTS usage_history (
    id        INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id   VARCHAR(255) NOT NULL,
    date      TIMESTAMP    NOT NULL,
    occupancy INT          NOT NULL
);

CREATE TABLE IF NOT EXISTS sensor_readings_test (
    id             INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id        VARCHAR(255) NOT NULL,
    people_in_room INT         NOT NULL,
    recorded_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sensor_readings_school (
    id             INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id        VARCHAR(255) NOT NULL,
    people_in_room INT         NOT NULL,
    recorded_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);
