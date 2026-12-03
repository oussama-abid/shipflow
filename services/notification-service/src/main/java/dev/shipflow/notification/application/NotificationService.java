package dev.shipflow.notification.application;

import dev.shipflow.notification.domain.Notification;
import dev.shipflow.notification.domain.NotificationMessages;
import dev.shipflow.notification.messaging.ProcessedEvent;
import dev.shipflow.notification.messaging.ShipmentStatusChanged;
import dev.shipflow.notification.persistence.NotificationRepository;
import dev.shipflow.notification.persistence.ProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.springframework.data.util.ClassUtils.ifPresent;


@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final ProcessedEventRepository processedEventRepository;
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);


    public NotificationService(NotificationRepository notificationRepository, ProcessedEventRepository processedEventRepository) {
        this.notificationRepository = notificationRepository;
        this.processedEventRepository = processedEventRepository;
    }


    @Transactional
    public boolean handle(ShipmentStatusChanged event) {
        if (isAlreadyProcessed(event)) {
            return false;
        }
        Instant now = Instant.now();
        NotificationMessages.forStatus(event.newStatus(), event.trackingNumber())
            .ifPresent(text -> {
                notificationRepository.save(new Notification(
                    event.eventId(),
                    event.trackingNumber(),
                    event.newStatus(),
                    text,
                    now));
                log.info("Notification created for {} with status {}", event.trackingNumber(), event.newStatus());
            });
        return true;
    }

    private boolean isAlreadyProcessed(ShipmentStatusChanged event) {
        return processedEventRepository.existsById(event.eventId());
    }


    @Transactional(readOnly = true)
    public List<Notification> getNotifications(String trackingNumber) {
        return notificationRepository.findByTrackingNumberOrderBySentAtAsc(trackingNumber);
    }
}
