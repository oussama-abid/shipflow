package dev.shipflow.tracking.messaging;

import dev.shipflow.tracking.application.TimelineService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ShipmentStatusChangedListener {

    private final TimelineService timelineService;

    public ShipmentStatusChangedListener(TimelineService timelineService, TimelineService timelineService1) {
        this.timelineService = timelineService1;
    }
    @RabbitListener(queues = RabbitConfig.QUEUE_NAME)
    public void onStatusChanged(ShipmentStatusChanged event) {
        timelineService.record(event);
    }

}
