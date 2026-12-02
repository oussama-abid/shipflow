package dev.shipflow.notification.messaging;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "processed_events")
public class ProcessedEvent {
    @Id
    private UUID eventId;

    private Instant processedAt;


    public ProcessedEvent(UUID eventId, Instant processedAt) {
        this.eventId = Objects.requireNonNull(eventId);
        this.processedAt = Objects.requireNonNull(processedAt);
    }

    protected ProcessedEvent() {

    }

    public UUID getEventId() {
        return eventId;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
