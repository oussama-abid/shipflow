package dev.shipflow.tracking.domain;


import jakarta.persistence.*;
import org.hibernate.annotations.Generated;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "timeline_entries")
public class TimelineEntry {

    @Id
    private UUID eventId;
    private String trackingNumber;
    private String oldStatus;
    private String newStatus;
    private Instant occurredAt;

    @Column(insertable = false, updatable = false)
    @Generated
    private Long sequence;

    protected TimelineEntry() {
    }

    public TimelineEntry(UUID eventId, String trackingNumber, String oldStatus, String newStatus, Instant occurredAt) {
        this.eventId = Objects.requireNonNull(eventId);
        this.trackingNumber = Objects.requireNonNull(trackingNumber);
        this.oldStatus = Objects.requireNonNull(oldStatus);
        this.newStatus = Objects.requireNonNull(newStatus);
        this.occurredAt = Objects.requireNonNull(occurredAt);
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public String getOldStatus() {
        return oldStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Long getSequence() {
        return sequence;
    }
}
