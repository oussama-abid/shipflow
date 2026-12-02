package dev.shipflow.tracking;

import dev.shipflow.tracking.domain.TimelineEntry;
import dev.shipflow.tracking.messaging.RabbitConfig;
import dev.shipflow.tracking.messaging.ShipmentStatusChanged;
import dev.shipflow.tracking.persistence.ProcessedEventRepository;
import dev.shipflow.tracking.persistence.TimelineEntryRepository;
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
class TimelineIT {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private TimelineEntryRepository timelineEntryRepository;

    @Autowired
    private ProcessedEventRepository processedEventRepository;


    @Test
    void statusChangedEventIsStoredInTimeline() {
        String trackingNumber = "SF-IT000001";
        ShipmentStatusChanged event = event(trackingNumber, "CREATED", "PICKED_UP", Instant.parse("2026-12-01T10:00:00Z"));

        publish(event);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            List<TimelineEntry> entries = timelineEntryRepository.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber);
            assertThat(entries).hasSize(1);
            TimelineEntry entry = entries.getFirst();
            assertThat(entry.getEventId()).isEqualTo(event.eventId());
            assertThat(entry.getOldStatus()).isEqualTo("CREATED");
            assertThat(entry.getNewStatus()).isEqualTo("PICKED_UP");
            assertThat(entry.getOccurredAt()).isEqualTo(event.occurredAt());
        });
    }

    @Test
    void timelineIsSortedByOccurredAtEvenWhenEventsArriveOutOfOrder() {
        String trackingNumber = "SF-IT000002";
        publish(event(trackingNumber, "PICKED_UP", "IN_TRANSIT", Instant.parse("2026-12-01T12:00:00Z")));
        publish(event(trackingNumber, "CREATED", "PICKED_UP", Instant.parse("2026-12-01T10:00:00Z")));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
            assertThat(timelineEntryRepository.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber))
                .extracting(TimelineEntry::getNewStatus)
                .containsExactly("PICKED_UP", "IN_TRANSIT"));
    }
    @Test
    void sameEventDeliveredTwiceIsStoredOnlyOnce() {
        String trackingNumber = "SF-IT000003";
        ShipmentStatusChanged event = event(trackingNumber, "CREATED", "PICKED_UP", Instant.parse("2026-12-01T10:00:00Z"));

        publish(event);
        publish(event);

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(timelineEntryRepository.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber)).hasSize(1);
            assertThat(processedEventRepository.existsById(event.eventId())).isTrue();
        });
    }

    private void publish(ShipmentStatusChanged event) {
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);
    }

    private static ShipmentStatusChanged event(String trackingNumber, String oldStatus, String newStatus, Instant occurredAt) {
        return new ShipmentStatusChanged(UUID.randomUUID(), 1, occurredAt, null, trackingNumber, oldStatus, newStatus);
    }
}
