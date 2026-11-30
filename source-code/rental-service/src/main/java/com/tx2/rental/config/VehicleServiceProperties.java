package com.tx2.rental.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "vehicle.service")
public record VehicleServiceProperties(
        String serviceId,
        Duration connectTimeout,
        Duration readTimeout
) {
}
