package com.tx2.vehicle.service;

import com.tx2.vehicle.api.UpdateVehicleStatusRequest;
import com.tx2.vehicle.exception.VehicleNotFoundException;
import com.tx2.vehicle.exception.VehicleStatusConflictException;
import com.tx2.vehicle.model.Vehicle;
import com.tx2.vehicle.model.VehicleStatus;
import com.tx2.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository repository;

    @InjectMocks
    private VehicleService service;

    @Test
    void updatesAvailableVehicleToRented() {
        Vehicle vehicle = new Vehicle("51A-123.45", "Toyota", "Vios",
                new BigDecimal("700000"), VehicleStatus.AVAILABLE);
        when(repository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(repository.saveAndFlush(vehicle)).thenReturn(vehicle);

        var response = service.updateStatus(1L, new UpdateVehicleStatusRequest(VehicleStatus.RENTED));

        assertEquals(VehicleStatus.RENTED, response.status());
        verify(repository).saveAndFlush(vehicle);
    }

    @Test
    void throwsNotFoundForUnknownVehicle() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(VehicleNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void rejectsRentingVehicleNotAvailable() {
        Vehicle vehicle = new Vehicle("51A-123.45", "Toyota", "Vios",
                new BigDecimal("700000"), VehicleStatus.MAINTENANCE);
        when(repository.findById(1L)).thenReturn(Optional.of(vehicle));

        assertThrows(VehicleStatusConflictException.class,
                () -> service.updateStatus(1L, new UpdateVehicleStatusRequest(VehicleStatus.RENTED)));
    }
}
