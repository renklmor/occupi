-- Clear any stale rows from the real sensor table.
-- The Raspberry Pi SCP pipeline is the only writer; data present before that
-- pipeline was active is unreliable and must be removed.
TRUNCATE TABLE sensor_readings_real_test;
