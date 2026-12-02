package dev.shipflow.notification.application;

public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException(String trackingNumber) {
        super("No Notifications found for Shipment " + trackingNumber);
    }
}
