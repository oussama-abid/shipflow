package dev.shipflow.shipment.api;

import dev.shipflow.shipment.CorrelationId;
import dev.shipflow.shipment.application.ShipmentNotFoundException;
import dev.shipflow.shipment.application.ShipmentService;
import dev.shipflow.shipment.domain.InvalidStatusTransitionException;
import dev.shipflow.shipment.domain.Shipment;
import dev.shipflow.shipment.domain.ShipmentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@WebMvcTest(ShipmentController.class)
class ShipmentControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ShipmentService shipmentService;

    private final Shipment shipment = new Shipment("Alice", "Bob", "Hauptstr. 1, Bremen");

    @Test
    void createsShipment() {
        given(shipmentService.createShipment("Alice", "Bob", "Hauptstr. 1, Bremen")).willReturn(shipment);

        var result = mvc.post().uri("/shipments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"sender": "Alice", "recipient": "Bob", "destinationAddress": "Hauptstr. 1, Bremen"}
                """);

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().containsHeader(HttpHeaders.LOCATION);
        assertThat(result).bodyJson().extractingPath("$.trackingNumber").isEqualTo(shipment.getTrackingNumber());
    }
    @Test
    void rejectsCreateRequestWithBlankSender() {
        var result = mvc.post().uri("/shipments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
            {"sender": "", "recipient": "Bob", "destinationAddress": "Hauptstr. 1, Bremen"}
            """);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Validation failed");
        assertThat(result).bodyJson().hasPath("$.errors.sender");
        assertThat(result).bodyJson().doesNotHavePath("$.errors.recipient");
        then(shipmentService).shouldHaveNoInteractions();
    }

    @Test
    void reportsEveryInvalidField() {
        var result = mvc.post().uri("/shipments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
            {"sender": "", "recipient": "", "destinationAddress": ""}
            """);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().hasPath("$.errors.sender");
        assertThat(result).bodyJson().hasPath("$.errors.recipient");
        assertThat(result).bodyJson().hasPath("$.errors.destinationAddress");
    }


    @Test
    void returnsShipmentByTrackingNumber() {
        given(shipmentService.getShipment(shipment.getTrackingNumber())).willReturn(shipment);

        var result = mvc.get().uri("/shipments/{trackingNumber}", shipment.getTrackingNumber());

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("CREATED");
        assertThat(result).bodyJson().extractingPath("$.nextStatuses").asArray()
            .containsExactly("PICKED_UP", "CANCELLED");
    }

    @Test
    void returns404ForUnknownShipment() {
        given(shipmentService.getShipment("SF-UNKNOWN1"))
            .willThrow(new ShipmentNotFoundException("SF-UNKNOWN1"));

        var result = mvc.get().uri("/shipments/SF-UNKNOWN1");

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Shipment not found");
    }

    @Test
    void listsShipments() {
        given(shipmentService.listShipments(isNull(), any(Pageable.class)))
            .willReturn(new PageImpl<>(List.of(shipment)));

        var result = mvc.get().uri("/shipments");

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.content[0].trackingNumber")
            .isEqualTo(shipment.getTrackingNumber());
        assertThat(result).bodyJson().extractingPath("$.page.totalElements").isEqualTo(1);
    }

    @Test
    void returns409ForInvalidStatusTransition() {
        given(shipmentService.changeStatus("SF-TEST0001", ShipmentStatus.DELIVERED, 0L))
            .willThrow(new InvalidStatusTransitionException("Cannot change status from CREATED to DELIVERED"));

        var result = mvc.post().uri("/shipments/SF-TEST0001/status")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"status": "DELIVERED", "expectedVersion": 0}
                """);

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Invalid status transition");
    }

    @Test
    void returns409ForVersionConflict() {
        given(shipmentService.changeStatus("SF-TEST0001", ShipmentStatus.PICKED_UP, 0L))
            .willThrow(new OptimisticLockingFailureException("stale version"));

        var result = mvc.post().uri("/shipments/SF-TEST0001/status")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"status": "PICKED_UP", "expectedVersion": 0}
                """);

        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Version conflict");
    }

    @Test
    void returns400ForUnsupportedSortField() {
        var result = mvc.get().uri("/shipments?sort=version");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Unsupported sort field");
        then(shipmentService).shouldHaveNoInteractions();
    }

    @Test
    void generatesCorrelationIdWhenHeaderIsMissing() {
        given(shipmentService.getShipment(shipment.getTrackingNumber())).willReturn(shipment);

        var result = mvc.get().uri("/shipments/{trackingNumber}", shipment.getTrackingNumber());

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).headers().containsHeader(CorrelationId.HEADER);
    }

    @Test
    void returnsGivenCorrelationId() {
        given(shipmentService.getShipment(shipment.getTrackingNumber())).willReturn(shipment);

        var result = mvc.get().uri("/shipments/{trackingNumber}", shipment.getTrackingNumber())
            .header(CorrelationId.HEADER, "test-correlation-id");

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).headers().hasValue(CorrelationId.HEADER, "test-correlation-id");
    }

    @Test
    void replacesInvalidCorrelationId() {
        given(shipmentService.getShipment(shipment.getTrackingNumber())).willReturn(shipment);
        String tooLong = "a".repeat(101);

        var result = mvc.get().uri("/shipments/{trackingNumber}", shipment.getTrackingNumber())
            .header(CorrelationId.HEADER, tooLong)
            .exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result.getResponse().getHeader(CorrelationId.HEADER))
            .isNotNull()
            .isNotEqualTo(tooLong);
    }


}
