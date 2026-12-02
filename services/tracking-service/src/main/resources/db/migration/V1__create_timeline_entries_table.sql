CREATE TABLE timeline_entries
(
    event_id        UUID PRIMARY KEY,
    tracking_number VARCHAR(20) NOT NULL,
    old_status      VARCHAR(30) NOT NULL,
    new_status      VARCHAR(30) NOT NULL,
    occurred_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_timeline_entries_tracking_number
    ON timeline_entries (tracking_number, occurred_at);

