package dev.shipflow.tracking.application;

import dev.shipflow.tracking.domain.TimelineEntry;

import java.time.Instant;

public record TimelineEntryRecorded(
    long sequence,
    String trackingNumber,
    String oldStatus,
    String newStatus,
    Instant occurredAt
) {
    public static TimelineEntryRecorded from(TimelineEntry entry) {
        return new TimelineEntryRecorded(
            entry.getSequence(),
            entry.getTrackingNumber(),
            entry.getOldStatus(),
            entry.getNewStatus(),
            entry.getOccurredAt());
    }
}
