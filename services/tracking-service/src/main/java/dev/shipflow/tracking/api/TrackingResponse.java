package dev.shipflow.tracking.api;

import java.time.Instant;
import java.util.List;

public record TrackingResponse(
 String trackingNumber,
 List<TimelineEntryResponse> timeline

) {
}
