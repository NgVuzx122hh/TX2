package com.tx2.rental.service;

import com.tx2.rental.api.CreateRentalRequest;
import com.tx2.rental.api.VehicleResponse;
import com.tx2.rental.client.VehicleApiClient;
import com.tx2.rental.exception.InvalidProviderResponseException;
import com.tx2.rental.exception.VehicleUnavailableException;
import com.tx2.rental.model.RentalOrder;
import com.tx2.rental.model.RentalStatus;
import com.tx2.rental.repository.RentalOrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RentalServiceTest {

    @Mock
    private RentalOrderRepository rentalOrderRepository;

    @Mock
    private VehicleApiClient vehicleApiClient;

    @InjectMocks
    private RentalService rentalService;

    @Test
    void createsRentalOnlyAfterProviderConfirmsVehicleIsRented() {
        when(vehicleApiClient.getVehicle(1L)).thenReturn(vehicle("AVAILABLE"));
        when(vehicleApiClient.updateVehicleStatus(1L, "RENTED")).thenReturn(vehicle("RENTED"));
        when(rentalOrderRepository.saveAndFlush(any(RentalOrder.class))).thenAnswer(invocation -> {
            RentalOrder order = invocation.getArgument(0);
            order.setId(10L);
            return order;
        });

        var response = rentalService.createRental(
                new CreateRentalRequest(" Nguyen Van A ", "0901234567", 1L, 3));

        assertEquals(10L, response.id());
        assertEquals(new BigDecimal("2100000"), response.totalPrice());
        assertEquals(RentalStatus.CONFIRMED, response.status());
        ArgumentCaptor<RentalOrder> orderCaptor = ArgumentCaptor.forClass(RentalOrder.class);
        verify(rentalOrderRepository).saveAndFlush(orderCaptor.capture());
        assertEquals("Nguyen Van A", orderCaptor.getValue().getCustomerName());
    }

    @Test
    void rejectsVehicleThatIsNotAvailableWithoutCreatingOrder() {
        when(vehicleApiClient.getVehicle(1L)).thenReturn(vehicle("MAINTENANCE"));

        assertThrows(VehicleUnavailableException.class, () -> rentalService.createRental(
                new CreateRentalRequest("Nguyen Van A", "0901234567", 1L, 3)));

        verify(rentalOrderRepository, never()).saveAndFlush(any());
        verify(vehicleApiClient, never()).updateVehicleStatus(1L, "RENTED");
    }

    @Test
    void doesNotPersistIfProviderReturnsNotFound() {
        when(vehicleApiClient.getVehicle(999L)).thenThrow(HttpClientErrorException.NotFound.class);

        assertThrows(HttpClientErrorException.NotFound.class, () -> rentalService.createRental(
                new CreateRentalRequest("Nguyen Van A", "0901234567", 999L, 2)));

        verify(rentalOrderRepository, never()).saveAndFlush(any());
    }

    @Test
    void doesNotPersistIfProviderCannotBeReached() {
        when(vehicleApiClient.getVehicle(1L)).thenThrow(new ResourceAccessException("connection refused"));

        assertThrows(ResourceAccessException.class, () -> rentalService.createRental(
                new CreateRentalRequest("Nguyen Van A", "0901234567", 1L, 2)));

        verify(rentalOrderRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsInvalidProviderPayload() {
        when(vehicleApiClient.getVehicle(1L)).thenReturn(
                new VehicleResponse(2L, "51A-123.45", "Toyota", "Vios",
                        new BigDecimal("700000"), "AVAILABLE"));

        assertThrows(InvalidProviderResponseException.class, () -> rentalService.createRental(
                new CreateRentalRequest("Nguyen Van A", "0901234567", 1L, 2)));

        verify(rentalOrderRepository, never()).saveAndFlush(any());
    }

    @Test
    void compensatesVehicleStatusIfOrderPersistenceFails() {
        when(vehicleApiClient.getVehicle(1L)).thenReturn(vehicle("AVAILABLE"));
        when(vehicleApiClient.updateVehicleStatus(1L, "RENTED")).thenReturn(vehicle("RENTED"));
        when(rentalOrderRepository.saveAndFlush(any(RentalOrder.class)))
                .thenThrow(new DataIntegrityViolationException("test failure"));
        when(vehicleApiClient.updateVehicleStatus(1L, "AVAILABLE")).thenReturn(vehicle("AVAILABLE"));

        assertThrows(DataIntegrityViolationException.class, () -> rentalService.createRental(
                new CreateRentalRequest("Nguyen Van A", "0901234567", 1L, 2)));

        verify(vehicleApiClient).updateVehicleStatus(1L, "AVAILABLE");
    }

    private VehicleResponse vehicle(String status) {
        return new VehicleResponse(
                1L, "51A-123.45", "Toyota", "Vios", new BigDecimal("700000"), status);
    }
}
