CREATE TABLE IF NOT EXISTS uploaded_images (
    category VARCHAR(32) NOT NULL,
    filename VARCHAR(64) PRIMARY KEY,
    content_type VARCHAR(32) NOT NULL,
    image_data BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS uploaded_images_category_created_at_idx
    ON uploaded_images (category, created_at, filename);
