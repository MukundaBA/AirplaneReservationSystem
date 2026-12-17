package com.airline.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Write contract for a booking-passenger link. Composite key values are required only on create. */
public record BookingPassengerRequest(
        @Positive Long bookingId,
        @Positive Long passengerId,
        @NotNull @Positive @Max(9) Integer passengerSequence,
        @NotBlank @Pattern(regexp = "Adult|Child|Infant", message = "must be Adult, Child, or Infant") String passengerType,
        @Size(max = 255) String specialRequest) {
}
