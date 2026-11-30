package com.tx2.vehicle.service;

import com.tx2.vehicle.api.UpdateVehicleStatusRequest;
import com.tx2.vehicle.api.VehicleResponse;
import com.tx2.vehicle.exception.VehicleNotFoundException;
import com.tx2.vehicle.exception.VehicleStatusConflictException;
import com.tx2.vehicle.model.Vehicle;
import com.tx2.vehicle.model.VehicleStatus;
import com.tx2.vehicle.repository.VehicleRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;

    public VehicleService(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> findAll() {
        return vehicleRepository.findAll().stream()
                .map(VehicleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleResponse findById(Long id) {
        return VehicleResponse.from(getVehicle(id));
    }

    @Transactional
    public VehicleResponse updateStatus(Long id, UpdateVehicleStatusRequest request) {
        Vehicle vehicle = getVehicle(id);
        if (request.status() == VehicleStatus.RENTED && vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new VehicleStatusConflictException(id);
        }

        vehicle.setStatus(request.status());
        try {
            return VehicleResponse.from(vehicleRepository.saveAndFlush(vehicle));
        } catch (OptimisticLockingFailureException exception) {
            throw new VehicleStatusConflictException(id);
        }
    }

    private Vehicle getVehicle(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException(id));
    }
}
