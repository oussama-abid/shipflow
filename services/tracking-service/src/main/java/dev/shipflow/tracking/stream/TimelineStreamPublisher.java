package dev.shipflow.tracking.stream;

import dev.shipflow.tracking.application.TimelineEntryRecorded;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class TimelineStreamPublisher {

    private final TimelineStream timelineStream;

    public TimelineStreamPublisher(TimelineStream timelineStream) {
        this.timelineStream = timelineStream;
    }

    @TransactionalEventListener
    public void onRecorded(TimelineEntryRecorded recorded) {
        timelineStream.broadcast(recorded);
    }
}
