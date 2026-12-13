package com.airline.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record BookingRequest(
        @NotNull @Positive Long flightId,
        @NotEmpty @Size(max = 9) List<@NotNull @Valid TravelerRequest> passengers) {
}
