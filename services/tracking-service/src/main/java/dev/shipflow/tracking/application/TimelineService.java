package dev.shipflow.tracking.application;

import dev.shipflow.tracking.domain.TimelineEntry;
import dev.shipflow.tracking.messaging.ProcessedEvent;
import dev.shipflow.tracking.messaging.ShipmentStatusChanged;
import dev.shipflow.tracking.persistence.ProcessedEventRepository;
import dev.shipflow.tracking.persistence.TimelineEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class TimelineService {

    private static final Logger log = LoggerFactory.getLogger(TimelineService.class);

    private final TimelineEntryRepository timelineEntryRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final ApplicationEventPublisher events;

    public TimelineService(TimelineEntryRepository timelineEntryRepository,
                           ProcessedEventRepository processedEventRepository,
                           ApplicationEventPublisher events) {
        this.timelineEntryRepository = timelineEntryRepository;
        this.processedEventRepository = processedEventRepository;
        this.events = events;
    }

    @Transactional
    public boolean record(ShipmentStatusChanged event) {
        if (isAlreadyProcessed(event)) {
            return false;
        }
        TimelineEntry entry = new TimelineEntry(
            event.eventId(),
            event.trackingNumber(),
            event.oldStatus(),
            event.newStatus(),
            event.occurredAt());
        TimelineEntry saved = timelineEntryRepository.saveAndFlush(entry);
        processedEventRepository.save(new ProcessedEvent(event.eventId(), Instant.now()));
        events.publishEvent(new TimelineEntryRecorded(
            saved.getSequence(),
            saved.getTrackingNumber(),
            saved.getOldStatus(),
            saved.getNewStatus(),
            saved.getOccurredAt()));
        log.info("Timeline entry saved for {}", event.trackingNumber());
        return true;
    }

    private boolean isAlreadyProcessed(ShipmentStatusChanged event) {
        return processedEventRepository.existsById(event.eventId());
    }

    @Transactional(readOnly = true)
    public List<TimelineEntry> getTimeline(String trackingNumber) {
        List<TimelineEntry> entries = timelineEntryRepository.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber);
        if (entries.isEmpty()) {
            throw new TimelineNotFoundException(trackingNumber);
        }
        return entries;
    }
}
