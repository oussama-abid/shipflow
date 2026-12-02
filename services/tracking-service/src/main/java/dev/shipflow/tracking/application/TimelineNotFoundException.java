package dev.shipflow.tracking.application;

public class TimelineNotFoundException extends RuntimeException {

    public TimelineNotFoundException(String trackingNumber) {
        super("No timeline found for Shipment " + trackingNumber );
    }
}
