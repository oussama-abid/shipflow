CREATE TABLE notifications
(
    event_id        UUID PRIMARY KEY,
    tracking_number VARCHAR(20)  NOT NULL,
    status          VARCHAR(30)  NOT NULL,
    message         VARCHAR(255) NOT NULL,
    sent_at         TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_notifications_tracking_number
    ON notifications (tracking_number, sent_at);
