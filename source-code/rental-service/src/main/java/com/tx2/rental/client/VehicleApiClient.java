package com.tx2.rental.client;

import com.tx2.rental.api.UpdateVehicleStatusRequest;
import com.tx2.rental.api.VehicleResponse;
import com.tx2.rental.config.VehicleServiceProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.function.Supplier;

@Component
public class VehicleApiClient {

    private final RestClient restClient;
    private final String serviceId;

    public VehicleApiClient(RestClient vehicleRestClient, VehicleServiceProperties properties) {
        this.restClient = vehicleRestClient;
        this.serviceId = properties.serviceId();
    }

    public VehicleResponse getVehicle(Long id) {
        return execute(() -> restClient.get()
                .uri("/api/v1/vehicles/{id}", id)
                .retrieve()
                .body(VehicleResponse.class));
    }

    public VehicleResponse updateVehicleStatus(Long id, String status) {
        return execute(() -> restClient.patch()
                .uri("/api/v1/vehicles/{id}/status", id)
                .body(new UpdateVehicleStatusRequest(status))
                .retrieve()
                .body(VehicleResponse.class));
    }

    private <T> T execute(Supplier<T> request) {
        try {
            return request.get();
        } catch (IllegalStateException exception) {
            if (("No instances available for " + serviceId).equals(exception.getMessage())) {
                throw new ResourceAccessException(
                        "No instances available for Vehicle Service with service ID " + serviceId,
                        new IOException(exception.getMessage(), exception)
                );
            }
            throw exception;
        }
    }
}
