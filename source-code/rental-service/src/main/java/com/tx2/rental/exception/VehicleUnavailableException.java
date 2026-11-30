package com.tx2.rental.exception;

public class VehicleUnavailableException extends RuntimeException {

    public VehicleUnavailableException(Long vehicleId) {
        super("Xe với mã ID " + vehicleId + " đã được thuê hoặc đang bảo trì");
    }
}
