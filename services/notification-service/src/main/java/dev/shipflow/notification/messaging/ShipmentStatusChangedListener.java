package dev.shipflow.notification.messaging;

import dev.shipflow.notification.application.NotificationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ShipmentStatusChangedListener {

    private final NotificationService notificationService;

    public ShipmentStatusChangedListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_NAME)
    public void onStatusChanged(ShipmentStatusChanged event) {
        notificationService.handle(event);
    }

}
