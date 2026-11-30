package com.tx2.vehicle.api;

import com.tx2.vehicle.model.VehicleStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateVehicleStatusRequest(
        @NotNull(message = "status không được để trống")
        VehicleStatus status
) {
}
