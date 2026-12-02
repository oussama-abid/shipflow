package dev.shipflow.tracking.application;

import dev.shipflow.tracking.domain.TimelineEntry;
import dev.shipflow.tracking.messaging.ShipmentStatusChanged;
import dev.shipflow.tracking.persistence.TimelineEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TimelineService {
    private final TimelineEntryRepository repository;

    public TimelineService(TimelineEntryRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TimelineEntry record(ShipmentStatusChanged event) {
        TimelineEntry entry = new TimelineEntry(
            event.eventId(),
            event.trackingNumber(),
            event.oldStatus(),
            event.newStatus(),
            event.occurredAt());
        return repository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<TimelineEntry> getTimeline(String trackingNumber) {
        List<TimelineEntry> entries = repository.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber);
        if (entries.isEmpty()) {
            throw new TimelineNotFoundException(trackingNumber);
        }
        return entries;
    }
}
