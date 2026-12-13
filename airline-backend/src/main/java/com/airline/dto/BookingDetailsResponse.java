package com.airline.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingDetailsResponse(
        Long bookingId,
        String pnrCode,
        LocalDateTime bookingDate,
        String bookingStatus,
        BigDecimal totalAmount,
        FlightDetails flight,
        List<TravelerTicketDetails> passengers) {

    public record FlightDetails(
            Long flightId,
            String flightNumber,
            String departureAirportCode,
            String departureCity,
            String arrivalAirportCode,
            String arrivalCity,
            LocalDateTime departureDatetime,
            LocalDateTime arrivalDatetime,
            BigDecimal baseFare) {
    }

    public record TravelerTicketDetails(
            Long passengerId,
            String firstName,
            String middleName,
            String lastName,
            String passengerType,
            Long ticketId,
            String ticketNumber,
            String ticketStatus,
            String seatNumber,
            BigDecimal fareAmount) {
    }
}
