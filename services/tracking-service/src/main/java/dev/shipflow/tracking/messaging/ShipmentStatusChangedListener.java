package dev.shipflow.tracking.messaging;

import dev.shipflow.tracking.application.TimelineService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ShipmentStatusChangedListener {

    private final TimelineService timelineService;

    public ShipmentStatusChangedListener(TimelineService timelineService) {
        this.timelineService = timelineService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_NAME)
    public void onStatusChanged(ShipmentStatusChanged event) {
        timelineService.record(event);
    }

}
