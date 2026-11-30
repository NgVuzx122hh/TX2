package com.tx2.rental.service;

import com.tx2.rental.api.CreateRentalRequest;
import com.tx2.rental.api.RentalOrderResponse;
import com.tx2.rental.api.VehicleResponse;
import com.tx2.rental.client.VehicleApiClient;
import com.tx2.rental.exception.InvalidProviderResponseException;
import com.tx2.rental.exception.VehicleUnavailableException;
import com.tx2.rental.model.RentalOrder;
import com.tx2.rental.model.RentalStatus;
import com.tx2.rental.model.VehicleStatus;
import com.tx2.rental.repository.RentalOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

@Service
public class RentalService {

    private static final Logger log = LoggerFactory.getLogger(RentalService.class);

    private final RentalOrderRepository rentalOrderRepository;
    private final VehicleApiClient vehicleApiClient;

    public RentalService(RentalOrderRepository rentalOrderRepository, VehicleApiClient vehicleApiClient) {
        this.rentalOrderRepository = rentalOrderRepository;
        this.vehicleApiClient = vehicleApiClient;
    }

    public RentalOrderResponse createRental(CreateRentalRequest request) {
        VehicleResponse vehicle = vehicleApiClient.getVehicle(request.vehicleId());
        validateProviderVehicle(vehicle, request.vehicleId());

        VehicleStatus status = VehicleStatus.valueOf(vehicle.status());
        if (status != VehicleStatus.AVAILABLE) {
            throw new VehicleUnavailableException(request.vehicleId());
        }

        BigDecimal totalPrice = vehicle.pricePerDay().multiply(BigDecimal.valueOf(request.rentalDays()));
        VehicleResponse updatedVehicle = vehicleApiClient.updateVehicleStatus(
                request.vehicleId(), VehicleStatus.RENTED.name());
        validateProviderVehicle(updatedVehicle, request.vehicleId());
        if (!VehicleStatus.RENTED.name().equals(updatedVehicle.status())) {
            throw new InvalidProviderResponseException(
                    "Vehicle Service không xác nhận trạng thái RENTED sau khi cập nhật");
        }

        RentalOrder order = new RentalOrder(
                request.customerName().trim(),
                request.customerPhone().trim(),
                request.vehicleId(),
                request.rentalDays(),
                totalPrice,
                RentalStatus.CONFIRMED
        );
        try {
            return RentalOrderResponse.from(rentalOrderRepository.saveAndFlush(order));
        } catch (DataAccessException persistenceFailure) {
            try {
                vehicleApiClient.updateVehicleStatus(request.vehicleId(), VehicleStatus.AVAILABLE.name());
            } catch (RestClientException compensationFailure) {
                persistenceFailure.addSuppressed(compensationFailure);
                log.error("Failed to restore vehicle {} after rental persistence failure",
                        request.vehicleId(), compensationFailure);
            }
            throw persistenceFailure;
        }
    }

    private void validateProviderVehicle(VehicleResponse vehicle, Long requestedId) {
        if (vehicle == null
                || vehicle.id() == null
                || !requestedId.equals(vehicle.id())
                || vehicle.status() == null
                || vehicle.pricePerDay() == null
                || vehicle.pricePerDay().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidProviderResponseException("Vehicle Service trả về dữ liệu xe không hợp lệ");
        }
        try {
            VehicleStatus.valueOf(vehicle.status());
        } catch (IllegalArgumentException exception) {
            throw new InvalidProviderResponseException("Vehicle Service trả về trạng thái xe không hợp lệ");
        }
    }
}
