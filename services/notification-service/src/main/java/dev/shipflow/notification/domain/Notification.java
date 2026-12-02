package dev.shipflow.notification.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    private UUID eventId;

    private String trackingNumber;

    private String status;

    private String message;

    private Instant sentAt;

    protected Notification() {
    }

    public Notification(UUID eventId, String trackingNumber, String status, String message, Instant sentAt) {
        this.eventId = Objects.requireNonNull(eventId);
        this.trackingNumber = Objects.requireNonNull(trackingNumber);
        this.status = Objects.requireNonNull(status);
        this.message = Objects.requireNonNull(message);
        this.sentAt = Objects.requireNonNull(sentAt);
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
