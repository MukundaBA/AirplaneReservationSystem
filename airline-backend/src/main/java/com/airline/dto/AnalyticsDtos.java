package com.airline.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record Overview(long totalFlights, long totalPassengers, long totalBookings,
            long confirmedBookings, long cancelledBookings, long totalTickets,
            long successfulPayments, long failedPayments, long pendingPayments,
            BigDecimal grossRevenue, BigDecimal totalRefunds, BigDecimal netRevenue,
            long totalBaggageRegistrations, long totalCheckedInPassengers) {}

    public record CountPoint(String label, long count) {}
    public record BookingFlight(String flightNumber, String route, long bookings, long passengers) {}
    public record BookingAnalytics(List<CountPoint> daily, List<CountPoint> monthly,
            List<CountPoint> statuses, List<BookingFlight> mostBookedFlights,
            List<BookingFlight> passengersByFlight) {}

    public record RevenueMonth(String month, BigDecimal gross, BigDecimal refunds, BigDecimal net) {}
    public record RevenueAnalytics(BigDecimal grossSuccessfulPayments, BigDecimal totalRefunds,
            BigDecimal netRevenue, List<RevenueMonth> monthly, List<CountPoint> paymentMethods,
            List<CountPoint> paymentStatuses) {}

    public record RouteMetric(String route, long bookings, long passengers) {}
    public record FlightOccupancy(Long flightId, String flightNumber, String route, String status,
            LocalDateTime departure, long passengers, long occupiedSeats, long availableSeats,
            BigDecimal occupancyPercent) {}
    public record AircraftUtilization(String registration, String model, long flightCount,
            long physicalSeats) {}
    public record UpcomingFlight(Long flightId, String flightNumber, String route,
            LocalDateTime departure, String status) {}
    public record FlightAnalytics(long totalFlights, List<CountPoint> statuses,
            List<RouteMetric> popularRoutes, List<FlightOccupancy> occupancy,
            List<AircraftUtilization> aircraftUtilization, List<UpcomingFlight> upcomingFlights) {}

    public record PassengerAnalytics(long totalPassengers, List<CountPoint> bookingTrends,
            List<BookingFlight> passengersByFlight) {}
    public record BaggageAnalytics(long totalRegistrations, List<CountPoint> byType,
            List<CountPoint> byStatus, BigDecimal excessFees, long lostBags) {}
}
