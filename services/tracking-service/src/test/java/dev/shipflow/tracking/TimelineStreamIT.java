package dev.shipflow.tracking;

import dev.shipflow.tracking.messaging.RabbitConfig;
import dev.shipflow.tracking.messaging.ShipmentStatusChanged;
import dev.shipflow.tracking.persistence.TimelineEntryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class TimelineStreamIT {

    @LocalServerPort
    private int port;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private TimelineEntryRepository timelineEntryRepository;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void openStreamReceivesNewTimelineEntry() throws Exception {
        String trackingNumber = "SF-ST000001";
        HttpResponse<Stream<String>> response = connect(null);

        publish(trackingNumber);

        try (Stream<String> lines = response.body()) {
            assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> assertThat(lines.anyMatch(line -> line.contains(trackingNumber))).isTrue());
        }
    }

    @Test
    void reconnectingClientReceivesMissedEntries() throws Exception {
        String trackingNumber = "SF-ST000002";
        publish(trackingNumber);
        await().atMost(Duration.ofSeconds(10))
            .until(() -> !timelineEntryRepository.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber).isEmpty());
        long sequence = timelineEntryRepository.findByTrackingNumberOrderByOccurredAtAsc(trackingNumber)
            .getFirst().getSequence();

        HttpResponse<Stream<String>> response = connect(sequence - 1);

        try (Stream<String> lines = response.body()) {
            assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> assertThat(lines.anyMatch(line -> line.equals("id:" + sequence))).isTrue());
        }
    }

    private HttpResponse<Stream<String>> connect(Long lastEventId) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/events/stream"));
        if (lastEventId != null) {
            request.header("Last-Event-ID", String.valueOf(lastEventId));
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofLines());
    }

    private void publish(String trackingNumber) {
        ShipmentStatusChanged event = new ShipmentStatusChanged(UUID.randomUUID(), 1, Instant.now(), null,
            trackingNumber, "CREATED", "PICKED_UP");
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, event);
    }
}
