package com.tx2.rental.api;

import java.math.BigDecimal;

public record VehicleResponse(
        Long id,
        String licensePlate,
        String brand,
        String model,
        BigDecimal pricePerDay,
        String status
) {
}
