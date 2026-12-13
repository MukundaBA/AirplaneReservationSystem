package com.airline.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record PaymentRequest(
        @NotNull @Positive Long bookingId,
        @NotBlank @Pattern(regexp = "Credit Card|Debit Card|UPI|Net Banking") String paymentMethod,
        @NotBlank @Pattern(regexp = "SUCCESS|FAILED") String simulatedOutcome) {
}
