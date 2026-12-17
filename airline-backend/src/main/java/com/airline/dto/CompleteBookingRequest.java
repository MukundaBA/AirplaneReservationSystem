package com.airline.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CompleteBookingRequest(
        @NotNull @Positive Long flightId,
        @NotEmpty @Size(max = 9) List<@NotNull @Valid PassengerSeatSelection> passengers) {

    public record PassengerSeatSelection(
            @NotNull @Positive Long passengerId,
            @NotNull @Positive Long seatId) {
    }
}
