package dev.shipflow.shipment.application;

import dev.shipflow.shipment.api.CorrelationIdFilter;
import dev.shipflow.shipment.domain.Shipment;
import dev.shipflow.shipment.domain.ShipmentStatus;
import dev.shipflow.shipment.messaging.ShipmentEventPublisher;
import dev.shipflow.shipment.messaging.ShipmentStatusChanged;
import dev.shipflow.shipment.persistence.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShipmentService {

    private final ShipmentRepository repository;
    private final ShipmentEventPublisher eventPublisher;
    private static final Logger log = LoggerFactory.getLogger(ShipmentService.class);

    public ShipmentService(ShipmentRepository repository, ShipmentEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Shipment createShipment(String sender, String recipient, String destinationAddress) {
        return repository.save(new Shipment(sender, recipient, destinationAddress));
    }

    @Transactional(readOnly = true)
    public Shipment getShipment(String trackingNumber) {
        return repository.findByTrackingNumber(trackingNumber)
            .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
    }

    @Transactional(readOnly = true)
    public Page<Shipment> listShipments(ShipmentStatus status, Pageable pageable) {
        if (status == null) {
            return repository.findAll(pageable);
        }
        return repository.findByStatus(status, pageable);
    }

    @Transactional
    public Shipment changeStatus(String trackingNumber, ShipmentStatus next, long expectedVersion) {
        Shipment shipment = getShipment(trackingNumber);
        if (shipment.getVersion() != expectedVersion) {
            throw new OptimisticLockingFailureException(
                "Shipment " + trackingNumber + " was modified: expected version "
                    + expectedVersion + " but current version is " + shipment.getVersion());
        }
        ShipmentStatus oldStatus = shipment.getStatus();
        shipment.changeStatus(next);
        Shipment saved = repository.saveAndFlush(shipment);
        eventPublisher.publish(ShipmentStatusChanged.of(trackingNumber, oldStatus, next, MDC.get(CorrelationIdFilter.MDC_KEY)));
        log.info("Status of {} changed from {} to {}", trackingNumber, oldStatus, next);
        return saved;
    }
}
