package dev.shipflow.shipment.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import static dev.shipflow.shipment.messaging.RabbitConfig.EXCHANGE;

@Component
public class ShipmentEventPublisher {

    public static final String STATUS_CHANGED_ROUTING_KEY = "shipment.status.changed";

    private final RabbitTemplate rabbitTemplate;

    public ShipmentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(ShipmentStatusChanged event) {
        rabbitTemplate.convertAndSend(EXCHANGE, STATUS_CHANGED_ROUTING_KEY, event);
    }
}
