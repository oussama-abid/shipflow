package dev.shipflow.notification;

import dev.shipflow.notification.domain.Notification;
import dev.shipflow.notification.messaging.RabbitConfig;
import dev.shipflow.notification.messaging.ShipmentStatusChanged;
import dev.shipflow.notification.persistence.NotificationRepository;
import dev.shipflow.notification.persistence.ProcessedEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class NotificationIT {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @Test
    void relevantStatusCreatesNotification() {
        String trackingNumber = "SF-NT000001";
        ShipmentStatusChanged event = event(trackingNumber, "IN_TRANSIT", "OUT_FOR_DELIVERY");

        publish(event);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            List<Notification> notifications = notificationRepository.findByTrackingNumberOrderBySentAtAsc(trackingNumber);
            assertThat(notifications).hasSize(1);
            Notification notification = notifications.getFirst();
            assertThat(notification.getEventId()).isEqualTo(event.eventId());
            assertThat(notification.getStatus()).isEqualTo("OUT_FOR_DELIVERY");
            assertThat(notification.getMessage()).isEqualTo("Your shipment SF-NT000001 is out for delivery today.");
        });
    }

    @Test
    void ignoredStatusCreatesNoNotificationButIsMarkedProcessed() {
        String trackingNumber = "SF-NT000002";
        ShipmentStatusChanged event = event(trackingNumber, "PICKED_UP", "IN_TRANSIT");

        publish(event);

        await().atMost(Duration.ofSeconds(10))
            .untilAsserted(() -> assertThat(processedEventRepository.existsById(event.eventId())).isTrue());
        assertThat(notificationRepository.findByTrackingNumberOrderBySentAtAsc(trackingNumber)).isEmpty();
    }

    @Test
    void sameEventDeliveredTwiceCreatesOneNotification() {
        String trackingNumber = "SF-NT000003";
        ShipmentStatusChanged event = event(trackingNumber, "OUT_FOR_DELIVERY", "DELIVERED");

        publish(event);
        publish(event);

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(notificationRepository.findByTrackingNumberOrderBySentAtAsc(trackingNumber)).hasSize(1);
            assertThat(processedEventRepository.existsById(event.eventId())).isTrue();
        });
    }

    private void publish(ShipmentStatusChanged event) {
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);
    }

    private static ShipmentStatusChanged event(String trackingNumber, String oldStatus, String newStatus) {
        return new ShipmentStatusChanged(UUID.randomUUID(), 1, Instant.parse("2026-12-01T10:00:00Z"), null,
            trackingNumber, oldStatus, newStatus);
    }
}
