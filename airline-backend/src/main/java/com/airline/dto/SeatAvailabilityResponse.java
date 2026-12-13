package com.airline.dto;

public record SeatAvailabilityResponse(
        Long seatId,
        Long aircraftId,
        String seatNumber,
        String seatClass,
        String seatType,
        boolean available) {
}
