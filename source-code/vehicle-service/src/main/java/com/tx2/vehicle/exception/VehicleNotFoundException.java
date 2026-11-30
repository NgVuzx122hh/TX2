package com.tx2.vehicle.exception;

public class VehicleNotFoundException extends RuntimeException {

    public VehicleNotFoundException(Long id) {
        super("Không tìm thấy xe với mã ID " + id);
    }
}
