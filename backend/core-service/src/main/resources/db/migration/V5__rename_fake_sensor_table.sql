-- Rename the JSON-based simulation table to make clear it holds fake/simulated data.
-- Real sensor data is stored in sensor_readings_real_test (populated by the sensor-service).
ALTER TABLE sensor_readings_json RENAME TO sensor_readings_fake_json;
