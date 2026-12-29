CREATE TABLE IF NOT EXISTS uploads (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    filename      TEXT    NOT NULL,
    uploaded_at   TEXT    NOT NULL,
    columns_json  TEXT    NOT NULL,
    total_count   INTEGER NOT NULL,
    valid_count   INTEGER NOT NULL,
    invalid_count INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS validation_records (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    upload_id  INTEGER NOT NULL,
    seq        INTEGER NOT NULL,
    name       TEXT    NOT NULL DEFAULT '',
    email      TEXT    NOT NULL DEFAULT '',
    department TEXT    NOT NULL DEFAULT '',
    is_valid   INTEGER NOT NULL,
    errors     TEXT    NOT NULL DEFAULT '[]',
    FOREIGN KEY (upload_id) REFERENCES uploads (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_records_upload_seq
    ON validation_records (upload_id, seq);
