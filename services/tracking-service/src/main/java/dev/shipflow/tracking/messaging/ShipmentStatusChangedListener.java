package dev.shipflow.tracking.messaging;

import dev.shipflow.tracking.application.TimelineService;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ShipmentStatusChangedListener {

    private final TimelineService timelineService;
    private static final String MDC_KEY = "correlationId";

    public ShipmentStatusChangedListener(TimelineService timelineService) {
        this.timelineService = timelineService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_NAME)
    public void onStatusChanged(ShipmentStatusChanged event) {
        if (event.correlationId() != null) {
            MDC.put(MDC_KEY, event.correlationId());
        }
        try {
            timelineService.record(event);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

}
