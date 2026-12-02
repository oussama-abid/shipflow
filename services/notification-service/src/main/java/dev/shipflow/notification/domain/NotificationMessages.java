package dev.shipflow.notification.domain;

import java.util.Optional;

public final class NotificationMessages {

    private NotificationMessages() {
    }

    public static Optional<String> forStatus(String status, String trackingNumber) {
        return switch (status) {
            case "PICKED_UP" -> Optional.of("Your shipment " + trackingNumber + " has been picked up.");
            case "OUT_FOR_DELIVERY" -> Optional.of("Your shipment " + trackingNumber + " is out for delivery today.");
            case "DELIVERED" -> Optional.of("Your shipment " + trackingNumber + " has been delivered.");
            default -> Optional.empty();
        };
    }
}
