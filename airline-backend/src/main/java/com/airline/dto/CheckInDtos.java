package com.airline.dto;

import java.time.LocalDateTime;
import java.util.List;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public final class CheckInDtos {
    private CheckInDtos() {}
    public record CheckInRequest(@NotEmpty List<@NotNull Long> ticketIds) {}
    public record BoardingPassView(Long boardingPassId,String boardingPassNumber,String pnr,String ticketNumber,
            String passengerName,String flightNumber,String departureAirport,String departureCity,
            String arrivalAirport,String arrivalCity,LocalDateTime departureDatetime,String seatNumber,
            String terminal,String boardingGate,String checkInStatus,LocalDateTime issuedAt) {}
    public record PassengerCheckInView(Long ticketId,String passengerName,String ticketNumber,String seatNumber,
            boolean eligible,boolean checkedIn,BoardingPassView boardingPass) {}
    public record BookingCheckInView(Long bookingId,String pnr,String bookingStatus,Long flightId,String flightNumber,
            String departureAirport,String departureCity,String arrivalAirport,String arrivalCity,
            LocalDateTime departureDatetime,boolean paid,boolean eligible,String eligibilityMessage,
            List<PassengerCheckInView> passengers) {}
    public record GateUpdateRequest(String boardingGate) {}
    public record AdminCheckInRecord(Long checkInId,Long boardingPassId,String pnr,String ticketNumber,
            String passengerName,String flightNumber,String departureAirport,String departureCity,
            String arrivalAirport,String arrivalCity,LocalDateTime departureDatetime,String seatNumber,
            String terminal,String boardingGate,String checkInStatus,LocalDateTime checkInDatetime,
            String boardingPassNumber,LocalDateTime issuedAt) {}
    public record AdminManifestRow(Long ticketId,String pnr,String passengerName,String ticketNumber,String seatNumber,
            String checkInStatus,String boardingPassNumber,String boardingGate) {}
}
