package com.tx2.rental.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "rental_orders")
@Getter
@Setter
@NoArgsConstructor
public class RentalOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String customerName;

    @Column(nullable = false, length = 24)
    private String customerPhone;

    @Column(nullable = false)
    private Long vehicleId;

    @Column(nullable = false)
    private Integer rentalDays;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RentalStatus status;

    public RentalOrder(String customerName, String customerPhone, Long vehicleId,
                       Integer rentalDays, BigDecimal totalPrice, RentalStatus status) {
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.vehicleId = vehicleId;
        this.rentalDays = rentalDays;
        this.totalPrice = totalPrice;
        this.status = status;
    }
}
