package com.airline.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.airline.entity.Baggage;
import com.airline.entity.Booking;
import com.airline.entity.CheckIn;
import com.airline.entity.CancellationRefund;
import com.airline.entity.Passenger;
import com.airline.entity.Payment;
import com.airline.entity.Ticket;
import com.airline.repository.BaggageRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.CheckInRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.PaymentRepository;
import com.airline.repository.TicketRepository;

@Service
@Transactional(readOnly = true)
public class AdminReportService {
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final CancellationRefundRepository refunds;
    private final TicketRepository tickets;
    private final BaggageRepository baggage;
    private final CheckInRepository checkIns;

    public AdminReportService(BookingRepository bookings, PaymentRepository payments,
            CancellationRefundRepository refunds, TicketRepository tickets,
            BaggageRepository baggage, CheckInRepository checkIns) {
        this.bookings = bookings; this.payments = payments; this.refunds = refunds;
        this.tickets = tickets; this.baggage = baggage; this.checkIns = checkIns;
    }

    public String bookings(AnalyticsWindow window) {
        List<? extends List<?>> rows = bookings.findByBookingDateGreaterThanEqualAndBookingDateLessThanOrderByBookingDateDesc(window.from(), window.toExclusive())
                .stream().map(booking -> row(booking.bookingId, booking.pnrCode, booking.bookingDate,
                        blank(booking.bookingStatus), booking.totalAmount == null ? "" : booking.totalAmount)).toList();
        return csv(List.of("booking_id", "pnr", "booking_date", "status", "total_amount"), rows);
    }

    public String payments(AnalyticsWindow window) {
        List<? extends List<?>> rows = payments.findByPaymentDateGreaterThanEqualAndPaymentDateLessThanOrderByPaymentDateDesc(window.from(), window.toExclusive())
                .stream().map(payment -> (List<?>) paymentRow(payment)).toList();
        return csv(List.of("payment_id", "booking_id", "pnr", "payment_date", "amount", "method", "status", "refund_amount", "refund_status"), rows);
    }

    public String flightManifest(AnalyticsWindow window, Long flightId) {
        List<Ticket> rows = tickets.findByFlight_DepartureDatetimeGreaterThanEqualAndFlight_DepartureDatetimeLessThanOrderByFlight_FlightNumberAsc(
                window.from(), window.toExclusive()).stream()
                .filter(ticket -> flightId == null || Objects.equals(ticket.flight.flightId, flightId))
                .filter(ticket -> ticket.booking.bookingStatus == null || !ticket.booking.bookingStatus.equalsIgnoreCase("CANCELLED"))
                .filter(ticket -> ticket.ticketStatus == null || !ticket.ticketStatus.equalsIgnoreCase("CANCELLED"))
                .toList();
        List<? extends List<?>> data = rows.stream().map(ticket -> row(
                ticket.flight.flightId, ticket.flight.flightNumber, route(ticket), ticket.flight.departureDatetime,
                ticket.booking.pnrCode, blank(ticket.ticketNumber), passengerName(ticket.passenger),
                ticket.seat == null ? blank(ticket.seatNumberSnapshot) : blank(ticket.seat.seatNumber),
                blank(ticket.ticketStatus))).toList();
        return csv(List.of("flight_id", "flight_number", "route", "departure", "pnr", "ticket_number", "passenger_name", "seat", "ticket_status"), data);
    }

    public String baggage(AnalyticsWindow window) {
        List<? extends List<?>> rows = baggage.findByRegisteredAtGreaterThanEqualAndRegisteredAtLessThanOrderByRegisteredAtDesc(window.from(), window.toExclusive())
                .stream().map(this::baggageRow).toList();
        return csv(List.of("baggage_id", "baggage_tag", "pnr", "flight_number", "passenger_name", "type", "weight_kg", "status", "excess_fee", "registered_at"), rows);
    }

    public String checkIns(AnalyticsWindow window) {
        List<? extends List<?>> rows = checkIns.findByCheckinDatetimeGreaterThanEqualAndCheckinDatetimeLessThanOrderByCheckinDatetimeDesc(window.from(), window.toExclusive())
                .stream().map(this::checkInRow).toList();
        return csv(List.of("checkin_id", "pnr", "flight_number", "route", "ticket_number", "passenger_name", "checkin_datetime", "method", "status", "boarding_group"), rows);
    }

    private List<?> paymentRow(Payment payment) {
        CancellationRefund refund = refunds.findByBooking_BookingId(payment.booking.bookingId).orElse(null);
        boolean refundedPayment = payment.paymentStatus != null && payment.paymentStatus.equalsIgnoreCase("REFUNDED");
        return row(payment.paymentId, payment.booking.bookingId, payment.booking.pnrCode,
                payment.paymentDate, payment.paymentAmount, blank(payment.paymentMethod), blank(payment.paymentStatus),
                refundedPayment && refund != null && refund.refundAmount != null ? refund.refundAmount : "",
                refundedPayment && refund != null ? blank(refund.refundStatus) : "");
    }

    private List<?> baggageRow(Baggage record) {
        Ticket ticket = record.ticket;
        return row(record.baggageId, blank(record.baggageTag), ticket.booking.pnrCode,
                ticket.flight.flightNumber, passengerName(ticket.passenger), blank(record.baggageType),
                record.totalWeight == null ? "" : record.totalWeight, blank(record.baggageStatus),
                record.excessFeeAmount == null ? "" : record.excessFeeAmount,
                record.registeredAt == null ? "" : record.registeredAt);
    }

    private List<?> checkInRow(CheckIn record) {
        Ticket ticket = record.ticket;
        return row(record.checkinId, ticket.booking.pnrCode, ticket.flight.flightNumber,
                route(ticket), blank(ticket.ticketNumber), passengerName(ticket.passenger),
                record.checkinDatetime == null ? "" : record.checkinDatetime, blank(record.checkinMethod),
                blank(record.checkinStatus), blank(record.boardingGroup));
    }

    private static String route(Ticket ticket) {
        return ticket.flight.departureAirport.airportCode + "-" + ticket.flight.arrivalAirport.airportCode;
    }
    private static String passengerName(Passenger passenger) {
        return java.util.stream.Stream.of(passenger.firstName, passenger.middleName, passenger.lastName)
                .filter(Objects::nonNull).map(String::trim).filter(value -> !value.isEmpty()).collect(Collectors.joining(" "));
    }
    private static String blank(String value) { return value == null ? "" : value; }
    private static List<?> row(Object... values) { return java.util.Arrays.asList(values); }

    private static String csv(List<String> headings, List<? extends List<?>> rows) {
        StringBuilder result = new StringBuilder();
        appendRow(result, headings);
        rows.forEach(row -> appendRow(result, row));
        return result.toString();
    }
    private static void appendRow(StringBuilder result, List<?> row) {
        result.append(row.stream().map(AdminReportService::escape).collect(Collectors.joining(","))).append("\r\n");
    }
    private static String escape(Object value) {
        if (value == null) return "";
        String text = value.toString().replace("\r", " ").replace("\n", " ");
        if (text.contains(",") || text.contains("\"") || text.startsWith(" ") || text.endsWith(" "))
            return "\"" + text.replace("\"", "\"\"") + "\"";
        return text;
    }
}
