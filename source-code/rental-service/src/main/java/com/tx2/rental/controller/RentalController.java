package com.tx2.rental.controller;

import com.tx2.rental.api.CreateRentalRequest;
import com.tx2.rental.api.RentalOrderResponse;
import com.tx2.rental.service.RentalService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rentals")
public class RentalController {

    private final RentalService rentalService;

    public RentalController(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    @PostMapping
    public ResponseEntity<RentalOrderResponse> createRental(
            @Valid @RequestBody CreateRentalRequest request
    ) {
        return ResponseEntity.status(201).body(rentalService.createRental(request));
    }
}
