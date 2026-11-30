package dev.shipflow.shipment.messaging;

import dev.shipflow.shipment.domain.ShipmentStatus;

import java.time.Instant;
import java.util.UUID;

public record ShipmentStatusChanged(
    UUID eventId,
    int eventVersion,
    Instant occurredAt,
    String correlationId,
    String trackingNumber,
    String oldStatus,
    String newStatus
) {

    public static final int CURRENT_VERSION = 1;

    public static ShipmentStatusChanged of(String trackingNumber, ShipmentStatus oldStatus,
                                           ShipmentStatus newStatus, String correlationId) {
        return new ShipmentStatusChanged(
            UUID.randomUUID(),
            CURRENT_VERSION,
            Instant.now(),
            correlationId,
            trackingNumber,
            oldStatus.name(),
            newStatus.name()
        );
    }
}
