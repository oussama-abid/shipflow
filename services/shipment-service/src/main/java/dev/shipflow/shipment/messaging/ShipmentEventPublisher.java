package dev.shipflow.shipment.messaging;

import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import static dev.shipflow.shipment.messaging.RabbitConfig.EXCHANGE;

@Component
public class ShipmentEventPublisher {

    public static final String STATUS_CHANGED_ROUTING_KEY = "shipment.status.changed";

    private final OutboxRepository outboxRepository;
    private final JsonMapper jsonMapper;

    public ShipmentEventPublisher(OutboxRepository outboxRepository, JsonMapper jsonMapper) {
        this.outboxRepository = outboxRepository;
        this.jsonMapper = jsonMapper;
    }

    public void publish(ShipmentStatusChanged event) {
        outboxRepository.save(new OutboxEvent(
            event.eventId(),
            "ShipmentStatusChanged",
            EXCHANGE,
            STATUS_CHANGED_ROUTING_KEY,
            event.correlationId(),
            jsonMapper.writeValueAsString(event),
            event.occurredAt()
        ));
    }
}
