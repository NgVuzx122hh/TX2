package com.tx2.rental.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateRentalRequest(
        @NotBlank(message = "Tên khách hàng không được để trống")
        @Size(max = 100, message = "Tên khách hàng tối đa 100 ký tự")
        String customerName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(regexp = "^[+0-9][0-9() .-]{6,19}$", message = "Số điện thoại không hợp lệ")
        String customerPhone,

        @NotNull(message = "vehicleId không được để trống")
        @Positive(message = "vehicleId phải lớn hơn 0")
        Long vehicleId,

        @NotNull(message = "rentalDays không được để trống")
        @Min(value = 1, message = "Số ngày thuê phải ít nhất là 1")
        @Max(value = 365, message = "Số ngày thuê không được vượt quá 365")
        Integer rentalDays
) {
}
