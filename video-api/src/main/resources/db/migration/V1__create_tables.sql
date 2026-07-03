CREATE TABLE users (

    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,

    role VARCHAR(20) NOT NULL DEFAULT 'USER',

    created_at TIMESTAMP DEFAULT NOW()


COMMENT ON TABLE users IS 'Registered users of the video streaming platform';
COMMENT ON COLUMN users.password IS 'BCrypt hash of user password - never stored in plain text';

CREATE TABLE videos (

    id BIGSERIAL PRIMARY KEY,


    title VARCHAR(255) NOT NULL,

    description TEXT,

    status VARCHAR(20) NOT NULL DEFAULT 'UPLOADING',

    manifest_url VARCHAR(500),
    duration_seconds INTEGER,

    uploader_id BIGINT NOT NULL REFERENCES users(id),

    created_at TIMESTAMP DEFAULT NOW(),

    updated_at TIMESTAMP DEFAULT NOW()


ALTER TABLE videos
    ADD CONSTRAINT chk_video_status
    CHECK (status IN ('UPLOADING', 'PROCESSING', 'READY', 'FAILED'));
CREATE INDEX idx_videos_status ON videos(status);
CREATE INDEX idx_videos_uploader ON videos(uploader_id);
COMMENT ON TABLE videos IS 'Video metadata. Actual video files stored in MinIO object storage.';
COMMENT ON COLUMN videos.manifest_url IS 'Path to HLS master playlist in MinIO. NULL until transcoding completes.';
COMMENT ON COLUMN videos.status IS 'State machine: UPLOADING → PROCESSING → READY or FAILED';
