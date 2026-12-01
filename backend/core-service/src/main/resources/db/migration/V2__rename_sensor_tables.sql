-- ============================================================
-- Rename legacy sensor tables and introduce real sensor tables
-- ============================================================

-- JSON migration snapshot data (from SensorData.json)
ALTER TABLE sensor_readings_test RENAME TO sensor_readings_json;

-- Future school sensor (data source TBD)
ALTER TABLE sensor_readings_school RENAME TO sensor_readings_real_school;

-- Real test sensor (Raspberry Pi via SCP)
CREATE TABLE sensor_readings_real_test (
    id             INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id        VARCHAR(255) NOT NULL,
    people_in_room INT          NOT NULL,
    recorded_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);
