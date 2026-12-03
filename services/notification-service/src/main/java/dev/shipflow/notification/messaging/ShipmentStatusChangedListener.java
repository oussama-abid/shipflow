package dev.shipflow.notification.messaging;

import dev.shipflow.notification.application.NotificationService;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ShipmentStatusChangedListener {

    private final NotificationService notificationService;
    private static final String MDC_KEY = "correlationId";

    public ShipmentStatusChangedListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_NAME)
    public void onStatusChanged(ShipmentStatusChanged event) {
        if (event.correlationId() != null) {
            MDC.put(MDC_KEY, event.correlationId());
        }
        try {
            notificationService.handle(event);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }


}
