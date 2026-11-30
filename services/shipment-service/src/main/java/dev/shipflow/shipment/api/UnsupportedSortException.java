package dev.shipflow.shipment.api;

import java.util.List;

public class UnsupportedSortException extends RuntimeException {

    public UnsupportedSortException(String property, List<String> allowed) {
        super("Sorting by '" + property + "' is not supported. Allowed: " + String.join(", ", allowed));
    }
}
