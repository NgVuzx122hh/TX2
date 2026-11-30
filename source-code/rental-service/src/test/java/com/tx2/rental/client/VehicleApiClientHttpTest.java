package com.tx2.rental.client;

import com.tx2.rental.config.VehicleServiceProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VehicleApiClientHttpTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void deserializesVehicleFromHttpResponse() throws IOException {
        startServer(200, "{\"id\":1,\"licensePlate\":\"51A-123.45\",\"brand\":\"Toyota\","
                + "\"model\":\"Vios\",\"pricePerDay\":700000,\"status\":\"AVAILABLE\"}", 0);

        var response = client(Duration.ofSeconds(1)).getVehicle(1L);

        assertEquals(1L, response.id());
        assertEquals("AVAILABLE", response.status());
    }

    @Test
    void propagatesProviderNotFound() throws IOException {
        startServer(404, "{\"message\":\"not found\"}", 0);

        assertThrows(HttpClientErrorException.NotFound.class,
                () -> client(Duration.ofSeconds(1)).getVehicle(999L));
    }

    @Test
    void supportsPatchForProviderStatusUpdates() throws IOException {
        startServer(200, "{\"id\":1,\"licensePlate\":\"51A-123.45\",\"brand\":\"Toyota\","
                + "\"model\":\"Vios\",\"pricePerDay\":700000,\"status\":\"RENTED\"}", 0);

        var response = client(Duration.ofSeconds(1)).updateVehicleStatus(1L, "RENTED");

        assertEquals("RENTED", response.status());
    }

    @Test
    void mapsOtherProviderHttpErrorsToHttpServerErrorException() throws IOException {
        startServer(500, "{\"message\":\"failure\"}", 0);

        assertThrows(HttpServerErrorException.class,
                () -> client(Duration.ofSeconds(1)).getVehicle(1L));
    }

    @Test
    void readTimeoutBecomesResourceAccessException() throws IOException {
        startServer(200, "{\"id\":1}", 300);

        assertThrows(ResourceAccessException.class,
                () -> client(Duration.ofMillis(50)).getVehicle(1L));
    }

    @Test
    void mapsNoDiscoveredInstancesToResourceAccessException() {
        ClientHttpRequestFactory requestFactory = (uri, method) -> {
            throw new IllegalStateException("No instances available for vehicle-service");
        };
        RestClient restClient = RestClient.builder()
                .baseUrl("http://vehicle-service")
                .requestFactory(requestFactory)
                .build();
        VehicleApiClient client = new VehicleApiClient(restClient, properties());

        ResourceAccessException exception = assertThrows(
                ResourceAccessException.class, () -> client.getVehicle(1L));
        assertEquals(
                "No instances available for Vehicle Service with service ID vehicle-service",
                exception.getMessage()
        );
    }

    private VehicleApiClient client(Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(1))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);
        RestClient restClient = RestClient.builder()
                .baseUrl("http://localhost:" + server.getAddress().getPort())
                .requestFactory(requestFactory)
                .build();
        return new VehicleApiClient(restClient, properties());
    }

    private VehicleServiceProperties properties() {
        return new VehicleServiceProperties(
                "vehicle-service", Duration.ofSeconds(1), Duration.ofSeconds(1));
    }

    private void startServer(int status, String body, long delayMillis) throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/v1/vehicles", exchange -> {
            if (delayMillis > 0) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    exchange.close();
                    return;
                }
            }
            byte[] response = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
    }
}
