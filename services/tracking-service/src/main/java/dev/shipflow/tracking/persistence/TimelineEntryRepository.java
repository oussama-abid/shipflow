package dev.shipflow.tracking.persistence;

import dev.shipflow.tracking.domain.TimelineEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TimelineEntryRepository extends JpaRepository<TimelineEntry, UUID> {

    List<TimelineEntry> findByTrackingNumberOrderByOccurredAtAsc(String trackingNumber);
    List<TimelineEntry> findBySequenceGreaterThanOrderBySequenceAsc(Long sequence);
}
