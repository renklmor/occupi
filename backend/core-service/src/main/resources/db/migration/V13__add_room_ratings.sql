-- Multi-criteria room ratings: one row per (user, room), upserted on re-rate.
-- Each criterion is scored 1-5; the application aggregates per-criterion
-- averages and an overall score. A rating is removed when its user or room
-- is deleted. The UNIQUE(room_id, user_id) constraint enforces one rating
-- per user and room and backs the find-then-update upsert in RatingController.
CREATE TABLE room_ratings (
    id          INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id     INT      NOT NULL REFERENCES rooms(id) ON DELETE CASCADE,
    user_id     INT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    quietness   SMALLINT NOT NULL CHECK (quietness   BETWEEN 1 AND 5),
    comfort     SMALLINT NOT NULL CHECK (comfort     BETWEEN 1 AND 5),
    brightness  SMALLINT NOT NULL CHECK (brightness  BETWEEN 1 AND 5),
    air_quality SMALLINT NOT NULL CHECK (air_quality BETWEEN 1 AND 5),
    temperature SMALLINT NOT NULL CHECK (temperature BETWEEN 1 AND 5),
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_room_ratings_room_user UNIQUE (room_id, user_id)
);

CREATE INDEX idx_room_ratings_room_id ON room_ratings(room_id);