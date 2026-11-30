package com.tx2.rental.api;

import com.tx2.rental.model.RentalOrder;
import com.tx2.rental.model.RentalStatus;

import java.math.BigDecimal;

public record RentalOrderResponse(
        Long id,
        String customerName,
        String customerPhone,
        Long vehicleId,
        Integer rentalDays,
        BigDecimal totalPrice,
        RentalStatus status
) {
    public static RentalOrderResponse from(RentalOrder order) {
        return new RentalOrderResponse(
                order.getId(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getVehicleId(),
                order.getRentalDays(),
                order.getTotalPrice(),
                order.getStatus()
        );
    }
}
