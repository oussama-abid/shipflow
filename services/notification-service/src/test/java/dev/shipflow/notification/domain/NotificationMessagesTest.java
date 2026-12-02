package dev.shipflow.notification.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationMessagesTest {

    @ParameterizedTest
    @CsvSource({
        "PICKED_UP, Your shipment SF-TEST0001 has been picked up.",
        "OUT_FOR_DELIVERY, Your shipment SF-TEST0001 is out for delivery today.",
        "DELIVERED, Your shipment SF-TEST0001 has been delivered."
    })
    void relevantStatusHasMessage(String status, String expectedMessage) {
        assertThat(NotificationMessages.forStatus(status, "SF-TEST0001")).contains(expectedMessage);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CREATED", "IN_TRANSIT", "DELIVERY_FAILED", "CANCELLED", "RETURNED"})
    void otherStatusHasNoMessage(String status) {
        assertThat(NotificationMessages.forStatus(status, "SF-TEST0001")).isEmpty();
    }
}
