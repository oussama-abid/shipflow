package dev.shipflow.shipment.messaging;

import dev.shipflow.shipment.TestcontainersConfiguration;
import dev.shipflow.shipment.application.ShipmentService;
import dev.shipflow.shipment.domain.InvalidStatusTransitionException;
import dev.shipflow.shipment.domain.Shipment;
import dev.shipflow.shipment.domain.ShipmentStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ShipmentEventIT {

    @Autowired
    private ShipmentService shipmentService;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AmqpAdmin amqpAdmin;

    @Autowired
    private TopicExchange shipflowEventsExchange;

    @Autowired
    private OutboxRepository outboxRepository;

    @Autowired
    private JsonMapper jsonMapper;

    private String queueName;

    @BeforeEach
    void bindTestQueue() {
        queueName = "shipment-event-it-" + UUID.randomUUID();
        Queue queue = new Queue(queueName);
        amqpAdmin.declareExchange(shipflowEventsExchange);
        amqpAdmin.declareQueue(queue);
        amqpAdmin.declareBinding(BindingBuilder.bind(queue).to(shipflowEventsExchange).with("shipment.#"));
    }

    @AfterEach
    void deleteTestQueue() {
        amqpAdmin.deleteQueue(queueName);
    }

    @Test
    void publishesExactlyOneEventPerStatusChange() {
        Shipment shipment = shipmentService.createShipment("Alice", "Bob", "Hauptstr. 1, Bremen");

        shipmentService.changeStatus(shipment.getTrackingNumber(), ShipmentStatus.PICKED_UP, shipment.getVersion());

        ShipmentStatusChanged event = rabbitTemplate.receiveAndConvert(
            queueName, 5000, new ParameterizedTypeReference<>() {
            });
        assertThat(event).isNotNull();
        assertThat(event.eventId()).isNotNull();
        assertThat(event.eventVersion()).isEqualTo(ShipmentStatusChanged.CURRENT_VERSION);
        assertThat(event.trackingNumber()).isEqualTo(shipment.getTrackingNumber());
        assertThat(event.oldStatus()).isEqualTo("CREATED");
        assertThat(event.newStatus()).isEqualTo("PICKED_UP");

        assertThat(rabbitTemplate.receive(queueName, 1000)).isNull();
    }

    @Test
    void publishesNoEventForRejectedChange() {
        Shipment shipment = shipmentService.createShipment("Alice", "Bob", "Hauptstr. 1, Bremen");

        assertThatThrownBy(() -> shipmentService.changeStatus(
            shipment.getTrackingNumber(), ShipmentStatus.DELIVERED, shipment.getVersion()))
            .isInstanceOf(InvalidStatusTransitionException.class);

        assertThat(rabbitTemplate.receive(queueName, 1000)).isNull();
    }

    @Test
    void rejectedChangeWritesNothingToOutbox() {
        Shipment shipment = shipmentService.createShipment("Alice", "Bob", "Hauptstr. 1, Bremen");
        long outboxRowsBefore = outboxRepository.count();

        assertThatThrownBy(() -> shipmentService.changeStatus(
            shipment.getTrackingNumber(), ShipmentStatus.DELIVERED, shipment.getVersion()))
            .isInstanceOf(InvalidStatusTransitionException.class);

        assertThat(outboxRepository.count()).isEqualTo(outboxRowsBefore);
    }

    @Test
    void relayPublishesEventsLeftInOutbox() {
        ShipmentStatusChanged event = ShipmentStatusChanged.of(
            "SF-LEFTOVER", ShipmentStatus.CREATED, ShipmentStatus.PICKED_UP, null);
        outboxRepository.save(new OutboxEvent(
            event.eventId(), "ShipmentStatusChanged", RabbitConfig.EXCHANGE,
            ShipmentEventPublisher.STATUS_CHANGED_ROUTING_KEY,
            null,
            jsonMapper.writeValueAsString(event), event.occurredAt()));

        ShipmentStatusChanged received = rabbitTemplate.receiveAndConvert(
            queueName, 5000, new ParameterizedTypeReference<>() {
            });

        assertThat(received).isNotNull();
        assertThat(received.eventId()).isEqualTo(event.eventId());
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
            assertThat(outboxRepository.findById(event.eventId()).orElseThrow().isPublished()).isTrue());
    }
}
