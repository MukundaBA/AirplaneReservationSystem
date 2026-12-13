package com.airline.service;

import static com.airline.dto.AnalyticsDtos.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.airline.entity.Flight;
import com.airline.repository.BaggageRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.CheckInRepository;
import com.airline.repository.FlightRepository;
import com.airline.repository.PassengerRepository;
import com.airline.repository.PaymentRepository;
import com.airline.repository.SeatRepository;
import com.airline.repository.TicketRepository;

@Service
@Transactional(readOnly = true)
public class AdminAnalyticsService {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");

    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final CancellationRefundRepository refunds;
    private final FlightRepository flights;
    private final TicketRepository tickets;
    private final PassengerRepository passengers;
    private final BaggageRepository baggage;
    private final CheckInRepository checkIns;
    private final SeatRepository seats;

    public AdminAnalyticsService(BookingRepository bookings, PaymentRepository payments,
            CancellationRefundRepository refunds, FlightRepository flights, TicketRepository tickets,
            PassengerRepository passengers, BaggageRepository baggage, CheckInRepository checkIns,
            SeatRepository seats) {
        this.bookings = bookings;
        this.payments = payments;
        this.refunds = refunds;
        this.flights = flights;
        this.tickets = tickets;
        this.passengers = passengers;
        this.baggage = baggage;
        this.checkIns = checkIns;
        this.seats = seats;
    }

    public Overview overview(AnalyticsWindow window) {
        LocalDateTime from = window.from(), to = window.toExclusive();
        Map<String, Long> bookingStatuses = countMap(bookings.analyticsStatusCounts(from, to));
        Map<String, Long> paymentStatuses = countMap(payments.analyticsStatusCounts(from, to));
        long totalBookings = bookingStatuses.values().stream().mapToLong(Long::longValue).sum();
        long successfulCount = value(paymentStatuses, "SUCCESS") + value(paymentStatuses, "SUCCESSFUL") + value(paymentStatuses, "REFUNDED");
        BigDecimal gross = money(payments.analyticsGrossRevenue(from, to));
        BigDecimal refund = money(refunds.analyticsRefundTotal(from, to));
        return new Overview(
                flights.analyticsStatusCounts(from, to).stream().mapToLong(row -> number(row[1])).sum(),
                passengers.count(), totalBookings,
                value(bookingStatuses, "CONFIRMED"), value(bookingStatuses, "CANCELLED") + value(bookingStatuses, "CANCELED"),
                tickets.analyticsTicketCount(from, to), successfulCount,
                value(paymentStatuses, "FAILED") + value(paymentStatuses, "FAILURE"),
                value(paymentStatuses, "PENDING") + value(paymentStatuses, "PROCESSING"),
                gross, refund, gross.subtract(refund), baggage.analyticsRegistrationCount(from, to),
                checkIns.analyticsCount(from, to));
    }

    public BookingAnalytics bookings(AnalyticsWindow window) {
        LocalDateTime from = window.from(), to = window.toExclusive();
        Map<String, Long> daily = new TreeMap<>();
        Map<String, Long> monthly = new TreeMap<>();
        for (Object[] row : bookings.analyticsBookingDates(from, to)) {
            LocalDate date = ((LocalDateTime) row[0]).toLocalDate();
            add(daily, date.format(DAY), number(row[1]));
            add(monthly, YearMonth.from(date).format(MONTH), number(row[1]));
        }
        List<BookingFlight> byFlight = bookings.analyticsBookingsByFlight(from, to).stream()
                .map(row -> new BookingFlight((String) row[0], (String) row[1], number(row[2]), number(row[3])))
                .limit(10).toList();
        return new BookingAnalytics(points(daily), points(monthly), points(countMap(bookings.analyticsStatusCounts(from, to))),
                byFlight, byFlight);
    }

    public RevenueAnalytics revenue(AnalyticsWindow window) {
        LocalDateTime from = window.from(), to = window.toExclusive();
        BigDecimal gross = money(payments.analyticsGrossRevenue(from, to));
        BigDecimal refund = money(refunds.analyticsRefundTotal(from, to));
        Map<YearMonth, BigDecimal> grossMonths = moneyByMonth(payments.analyticsGrossByMonth(from, to));
        Map<YearMonth, BigDecimal> refundMonths = moneyByMonth(refunds.analyticsRefundsByMonth(from, to));
        Map<YearMonth, BigDecimal> months = new TreeMap<>();
        grossMonths.forEach((month, amount) -> months.merge(month, amount, BigDecimal::add));
        refundMonths.forEach((month, amount) -> months.merge(month, BigDecimal.ZERO, BigDecimal::add));
        List<RevenueMonth> monthly = months.entrySet().stream().map(entry -> {
            BigDecimal monthGross = grossMonths.getOrDefault(entry.getKey(), ZERO);
            BigDecimal monthRefund = refundMonths.getOrDefault(entry.getKey(), ZERO);
            return new RevenueMonth(entry.getKey().format(MONTH), monthGross, monthRefund, monthGross.subtract(monthRefund));
        }).toList();
        return new RevenueAnalytics(gross, refund, gross.subtract(refund), monthly,
                points(countMap(payments.analyticsMethodCounts(from, to))),
                points(countMap(payments.analyticsStatusCounts(from, to))));
    }

    public FlightAnalytics flights(AnalyticsWindow window) {
        LocalDateTime from = window.from(), to = window.toExclusive();
        Map<Long, long[]> occupiedByFlight = new HashMap<>();
        for (Object[] row : tickets.analyticsOccupancy(from, to))
            occupiedByFlight.put(number(row[0]), new long[] {number(row[1]), number(row[2])});
        Map<Long, Long> seatsByAircraft = new HashMap<>();
        for (Object[] row : seats.analyticsSeatsByAircraft()) seatsByAircraft.put(number(row[0]), number(row[1]));

        List<FlightOccupancy> occupancy = new ArrayList<>();
        for (Object[] row : flights.analyticsFlightRows(from, to)) {
            Long flightId = number(row[0]);
            Long aircraftId = number(row[5]);
            long[] assigned = occupiedByFlight.getOrDefault(flightId, new long[] {0, 0});
            long capacity = seatsByAircraft.getOrDefault(aircraftId, 0L);
            BigDecimal percentage = capacity == 0 ? null : BigDecimal.valueOf(assigned[1] * 100.0 / capacity).setScale(1, RoundingMode.HALF_UP);
            occupancy.add(new FlightOccupancy(flightId, (String) row[1], (String) row[2],
                    (String) row[3], (LocalDateTime) row[4], assigned[0], assigned[1],
                    Math.max(0, capacity - assigned[1]), percentage));
        }

        Map<String, long[]> routeTotals = new HashMap<>();
        for (Object[] row : bookings.analyticsBookingsByFlight(from, to)) {
            String route = (String) row[1];
            long[] totals = routeTotals.computeIfAbsent(route, ignored -> new long[2]);
            totals[0] += number(row[2]); totals[1] += number(row[3]);
        }
        List<RouteMetric> routes = routeTotals.entrySet().stream()
                .map(entry -> new RouteMetric(entry.getKey(), entry.getValue()[0], entry.getValue()[1]))
                .sorted(Comparator.comparingLong(RouteMetric::bookings).reversed().thenComparing(RouteMetric::route))
                .limit(10).toList();

        List<AircraftUtilization> aircraftUtilization = flights.analyticsAircraftUtilization(from, to).stream()
                .map(row -> new AircraftUtilization((String) row[1], (String) row[2], number(row[3]),
                        seatsByAircraft.getOrDefault(number(row[0]), 0L))).toList();
        LocalDateTime upcomingFrom = LocalDateTime.now().isAfter(from) ? LocalDateTime.now() : from;
        List<UpcomingFlight> upcoming = flights.findByDepartureDatetimeGreaterThanEqualAndDepartureDatetimeLessThanOrderByDepartureDatetimeAsc(
                upcomingFrom, to, PageRequest.of(0, 10)).stream().map(this::upcoming).toList();
        List<CountPoint> statuses = points(countMap(flights.analyticsStatusCounts(from, to)));
        return new FlightAnalytics(statuses.stream().mapToLong(CountPoint::count).sum(), statuses, routes,
                occupancy, aircraftUtilization, upcoming);
    }

    public PassengerAnalytics passengers(AnalyticsWindow window) {
        LocalDateTime from = window.from(), to = window.toExclusive();
        Map<String, Long> daily = new TreeMap<>();
        for (Object[] row : bookings.analyticsPassengerBookingDates(from, to)) {
            LocalDate date = ((LocalDateTime) row[0]).toLocalDate();
            add(daily, date.format(DAY), number(row[1]));
        }
        List<BookingFlight> distribution = bookings.analyticsBookingsByFlight(from, to).stream()
                .map(row -> new BookingFlight((String) row[0], (String) row[1], number(row[2]), number(row[3])))
                .toList();
        return new PassengerAnalytics(passengers.count(), points(daily), distribution);
    }

    public BaggageAnalytics baggage(AnalyticsWindow window) {
        LocalDateTime from = window.from(), to = window.toExclusive();
        Map<String, Long> types = new TreeMap<>();
        for (Object[] row : baggage.analyticsTypeCounts(from, to)) {
            String type = row[0] == null ? "UNKNOWN" : String.valueOf(row[0]).toUpperCase(java.util.Locale.ROOT);
            String normalized = type.contains("CABIN") ? "CABIN" : type.contains("CHECK") ? "CHECKED" : type;
            add(types, normalized, number(row[1]));
        }
        return new BaggageAnalytics(baggage.analyticsRegistrationCount(from, to), points(types),
                points(countMap(baggage.analyticsStatusCounts(from, to))), money(baggage.analyticsExcessFees(from, to)),
                baggage.analyticsLostCount(from, to));
    }

    private UpcomingFlight upcoming(Flight flight) {
        String route = flight.departureAirport.airportCode + "-" + flight.arrivalAirport.airportCode;
        return new UpcomingFlight(flight.flightId, flight.flightNumber, route, flight.departureDatetime, flight.flightStatus);
    }

    private static Map<String, Long> countMap(List<Object[]> rows) {
        Map<String, Long> values = new TreeMap<>();
        for (Object[] row : rows) add(values, row[0] == null ? "UNKNOWN" : String.valueOf(row[0]), number(row[1]));
        return values;
    }

    private static List<CountPoint> points(Map<String, Long> values) {
        return values.entrySet().stream().map(entry -> new CountPoint(entry.getKey(), entry.getValue())).toList();
    }

    private static Map<YearMonth, BigDecimal> moneyByMonth(List<Object[]> rows) {
        Map<YearMonth, BigDecimal> values = new TreeMap<>();
        for (Object[] row : rows) {
            YearMonth month = YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue());
            values.put(month, money((BigDecimal) row[2]));
        }
        return values;
    }

    private static void add(Map<String, Long> values, String key, long count) { values.merge(key, count, Long::sum); }
    private static long value(Map<String, Long> values, String key) { return values.getOrDefault(key, 0L); }
    private static long number(Object value) { return value == null ? 0 : ((Number) value).longValue(); }
    private static BigDecimal money(BigDecimal value) { return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP); }
}
