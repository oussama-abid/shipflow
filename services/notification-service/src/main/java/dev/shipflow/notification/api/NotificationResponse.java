package dev.shipflow.notification.api;

import dev.shipflow.notification.domain.Notification;

import java.time.Instant;

public record NotificationResponse(
    String trackingNumber,
    String status,
    String message,
    Instant sentAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
            notification.getTrackingNumber(),
            notification.getStatus(),
            notification.getMessage(),
            notification.getSentAt());
    }
}
