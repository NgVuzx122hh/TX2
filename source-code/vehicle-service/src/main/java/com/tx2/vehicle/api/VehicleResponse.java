package com.tx2.vehicle.api;

import com.tx2.vehicle.model.Vehicle;
import com.tx2.vehicle.model.VehicleStatus;

import java.math.BigDecimal;

public record VehicleResponse(
        Long id,
        String licensePlate,
        String brand,
        String model,
        BigDecimal pricePerDay,
        VehicleStatus status
) {
    public static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getLicensePlate(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getPricePerDay(),
                vehicle.getStatus()
        );
    }
}
