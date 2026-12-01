-- User comments on rooms. Linked to a room and to the author/user
-- Comments survive user deletion as anonymous
CREATE TABLE room_comments (
    id         INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id    INT          NOT NULL REFERENCES rooms(id) ON DELETE CASCADE,
    user_id    INT                   REFERENCES users(id) ON DELETE SET NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_room_comments_room_id_created_at
    ON room_comments(room_id, created_at DESC);