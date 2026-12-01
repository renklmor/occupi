-- Stores favourite rooms per user. Room names are referenced by value
-- (no FK to rooms) so favourites survive room data reloads.
CREATE TABLE user_favorites (
    user_id   INT          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    room_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (user_id, room_name)
);
