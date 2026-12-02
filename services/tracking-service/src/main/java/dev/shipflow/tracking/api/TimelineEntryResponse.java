package dev.shipflow.tracking.api;

import dev.shipflow.tracking.domain.TimelineEntry;

import java.time.Instant;

public record TimelineEntryResponse(
    String oldStatus,
    String newStatus,
    Instant occurredAt
) {
    public static TimelineEntryResponse from(TimelineEntry timelineEntry) {
        return new TimelineEntryResponse(
            timelineEntry.getOldStatus(),
            timelineEntry.getNewStatus(),
            timelineEntry.getOccurredAt()
        );
    }
}

