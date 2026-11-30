package com.tx2.vehicle.exception;

public class VehicleStatusConflictException extends RuntimeException {

    public VehicleStatusConflictException(Long id) {
        super("Xe với mã ID " + id + " không còn ở trạng thái AVAILABLE");
    }
}
