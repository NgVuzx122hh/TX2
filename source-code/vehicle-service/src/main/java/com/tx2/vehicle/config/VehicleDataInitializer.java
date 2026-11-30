package com.tx2.vehicle.config;

import com.tx2.vehicle.model.Vehicle;
import com.tx2.vehicle.model.VehicleStatus;
import com.tx2.vehicle.repository.VehicleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class VehicleDataInitializer {

    @Bean
    CommandLineRunner seedVehicles(VehicleRepository vehicleRepository) {
        return args -> {
            if (vehicleRepository.count() == 0) {
                vehicleRepository.saveAll(List.of(
                        new Vehicle("51A-123.45", "Toyota", "Vios",
                                new BigDecimal("700000"), VehicleStatus.AVAILABLE),
                        new Vehicle("51B-234.56", "Honda", "City",
                                new BigDecimal("800000"), VehicleStatus.AVAILABLE),
                        new Vehicle("51C-345.67", "Mazda", "3",
                                new BigDecimal("950000"), VehicleStatus.AVAILABLE),
                        new Vehicle("51D-456.78", "Hyundai", "Accent",
                                new BigDecimal("750000"), VehicleStatus.AVAILABLE)
                ));
            }
        };
    }
}
