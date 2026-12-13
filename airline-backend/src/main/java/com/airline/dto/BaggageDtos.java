package com.airline.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class BaggageDtos {
    private BaggageDtos() {}

    public record BaggageRequest(@NotNull Long ticketId, @NotBlank String baggageType,
            @NotNull @DecimalMin("0.01") @Digits(integer = 3, fraction = 2) BigDecimal weight) {}

    public record BaggageStatusRequest(@NotBlank String status, String note) {}

    public record BaggageQuoteView(Long ticketId, String baggageType, BigDecimal weightToRegister,
            BigDecimal allowedWeight, BigDecimal registeredWeight, BigDecimal registeredAfter,
            BigDecimal excessWeightAfter, BigDecimal excessWeightCharged,
            BigDecimal feePerKg, BigDecimal previouslyCharged, BigDecimal excessFeeAmount,
            BigDecimal maxSingleBagWeight) {}

    public record BaggageHistoryView(Long historyId, String status, LocalDateTime updatedAt,
            String note, String updatedByName, String updatedByRole) {}

    public record BaggageView(Long baggageId, String baggageTag, Long bookingId, String pnr,
            String bookingStatus, Long ticketId, String ticketNumber, Long passengerId,
            String passengerName, String flightNumber, String departureAirport, String arrivalAirport,
            LocalDateTime departureDatetime, String baggageType, BigDecimal totalWeight,
            BigDecimal allowedWeight, BigDecimal registeredWeight, BigDecimal excessWeight,
            BigDecimal feePerKg, BigDecimal excessFeeAmount, String baggageStatus,
            LocalDateTime registeredAt, List<BaggageHistoryView> history) {}

    public record BaggagePassengerView(Long ticketId, Long passengerId, String passengerName,
            String ticketNumber, String ticketStatus, String seatNumber, List<BaggageView> baggage) {}

    public record BaggageBookingView(Long bookingId, String pnr, String bookingStatus,
            Long flightId, String flightNumber, String departureAirport, String arrivalAirport,
            LocalDateTime departureDatetime, BigDecimal cabinAllowanceKg,
            BigDecimal checkedAllowanceKg, BigDecimal excessFeePerKg,
            BigDecimal cabinMaxSingleBagKg, BigDecimal checkedMaxSingleBagKg,
            List<BaggagePassengerView> passengers) {}

    public record BaggageSummary(long totalBaggage, long lostBaggage, long deliveredBaggage,
            BigDecimal registeredWeightKg, BigDecimal excessFeeTotal) {}
}
