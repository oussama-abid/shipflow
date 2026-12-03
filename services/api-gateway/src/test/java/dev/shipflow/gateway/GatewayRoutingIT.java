package dev.shipflow.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRoutingIT {

    private static HttpServer backend;
    private static volatile String lastPath;
    private static volatile String lastQuery;

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @BeforeAll
    static void startBackend() throws IOException {
        backend = HttpServer.create(new InetSocketAddress(0), 0);
        backend.createContext("/", exchange -> {
            lastPath = exchange.getRequestURI().getPath();
            lastQuery = exchange.getRequestURI().getQuery();
            byte[] body = "ok".getBytes();
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        backend.start();
    }

    @AfterAll
    static void stopBackend() {
        backend.stop(0);
    }

    @DynamicPropertySource
    static void backendUrls(DynamicPropertyRegistry registry) {
        registry.add("SHIPMENT_SERVICE_URL", GatewayRoutingIT::backendUrl);
        registry.add("TRACKING_SERVICE_URL", GatewayRoutingIT::backendUrl);
        registry.add("NOTIFICATION_SERVICE_URL", GatewayRoutingIT::backendUrl);
    }

    private static String backendUrl() {
        return "http://localhost:" + backend.getAddress().getPort();
    }

    @BeforeEach
    void reset() {
        lastPath = null;
        lastQuery = null;
    }

    @Test
    void routesShipmentsWithoutApiPrefix() throws Exception {
        HttpResponse<String> response = get("/api/shipments/SF-1", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(lastPath).isEqualTo("/shipments/SF-1");
    }

    @Test
    void routesTrackingAndEventStream() throws Exception {
        get("/api/tracking/SF-1", null);
        assertThat(lastPath).isEqualTo("/tracking/SF-1");

        get("/api/events/stream", null);
        assertThat(lastPath).isEqualTo("/events/stream");
    }

    @Test
    void routesNotificationsWithQuery() throws Exception {
        HttpResponse<String> response = get("/api/notifications?trackingNumber=SF-1", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(lastPath).isEqualTo("/notifications");
        assertThat(lastQuery).isEqualTo("trackingNumber=SF-1");
    }

    @Test
    void allowsBoardOrigin() throws Exception {
        HttpResponse<String> response = get("/api/shipments", "http://localhost:4200");

        assertThat(response.headers().firstValue("Access-Control-Allow-Origin"))
            .hasValue("http://localhost:4200");
    }

    @Test
    void rejectsUnknownOrigin() throws Exception {
        HttpResponse<String> response = get("/api/shipments", "http://evil.example");

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
        assertThat(lastPath).isNull();
    }

    @Test
    void returnsNotFoundForUnknownPath() throws Exception {
        HttpResponse<String> response = get("/api/unknown", null);

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(lastPath).isNull();
    }

    private HttpResponse<String> get(String path, String origin) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (origin != null) {
            request.header("Origin", origin);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
