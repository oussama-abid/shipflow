package dev.shipflow.notification.messaging;

import java.time.Instant;
import java.util.UUID;

public record ShipmentStatusChanged(UUID eventId, int eventVersion, Instant occurredAt, String correlationId,
                                    String trackingNumber, String oldStatus, String newStatus) {


}
