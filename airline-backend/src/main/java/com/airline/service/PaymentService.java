package com.airline.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.airline.dto.PaymentDetailsResponse;
import com.airline.dto.PaymentRequest;
import com.airline.entity.Booking;
import com.airline.entity.CancellationRefund;
import com.airline.entity.Payment;
import com.airline.repository.BookingRepository;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.PaymentRepository;
import com.airline.repository.TicketRepository;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final BookingRepository bookings;
    private final CancellationRefundRepository refunds;
    private final TicketRepository tickets;
    private final BookingPassengerRepository bookingPassengers;

    public PaymentService(PaymentRepository payments, BookingRepository bookings, CancellationRefundRepository refunds,
            TicketRepository tickets, BookingPassengerRepository bookingPassengers) {
        this.payments = payments; this.bookings = bookings; this.refunds = refunds;
        this.tickets = tickets; this.bookingPassengers = bookingPassengers;
    }

    @Transactional
    public PaymentDetailsResponse initiate(PaymentRequest request, Long ownerUserId) {
        Booking booking = bookings.findByIdForUpdate(request.bookingId()).orElseThrow(() -> notFound("Booking not found."));
        verifyOwner(booking, ownerUserId);
        if (!"Confirmed".equalsIgnoreCase(booking.bookingStatus)) throw bad("Payment is only available for confirmed bookings.");
        long passengerCount = bookingPassengers.countByBooking_BookingId(booking.bookingId);
        long ticketCount = tickets.countByBooking_BookingId(booking.bookingId);
        if (passengerCount == 0 || ticketCount != passengerCount)
            throw bad("Complete the booking and issue tickets for every passenger before payment.");
        if (booking.totalAmount == null || booking.totalAmount.signum() <= 0) throw bad("Booking has no payable amount.");
        if (payments.existsByBooking_BookingIdAndPaymentStatusInIgnoreCase(booking.bookingId, List.of("SUCCESS", "Successful")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking already has a successful payment.");
        Payment payment = new Payment();
        payment.booking = booking; payment.paymentDate = LocalDateTime.now(); payment.paymentAmount = booking.totalAmount;
        payment.paymentMethod = request.paymentMethod(); payment.paymentStatus = request.simulatedOutcome();
        payment.transactionReference = "AVPAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 18).toUpperCase();
        return response(payments.saveAndFlush(payment));
    }

    @Transactional(readOnly = true)
    public List<PaymentDetailsResponse> history() { return payments.findAll().stream().map(this::response).toList(); }

    @Transactional(readOnly = true)
    public List<PaymentDetailsResponse> byOwner(Long userId) {
        return payments.findByBooking_OwnerUser_UserIdOrderByPaymentDateDesc(userId).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentDetailsResponse> byBooking(Long bookingId, Long ownerUserId) {
        Booking booking=bookings.findById(bookingId).orElseThrow(() -> notFound("Booking not found."));
        verifyOwner(booking, ownerUserId);
        return payments.findByBooking_BookingIdOrderByPaymentDateDesc(bookingId).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentDetailsResponse> byPnr(String pnr, Long ownerUserId) {
        Booking booking = bookings.findByPnrCodeIgnoreCase(pnr == null ? "" : pnr.trim()).orElseThrow(() -> notFound("No booking was found for that PNR."));
        verifyOwner(booking, ownerUserId);
        return payments.findByBooking_BookingIdOrderByPaymentDateDesc(booking.bookingId).stream().map(this::response).toList();
    }

    /** Demo policy: refund 85% of the sole successful payment; 15% is retained. */
    @Transactional
    public void refundOnCancellation(Booking booking, CancellationRefund cancellation) {
        List<Payment> successful = payments.findSuccessfulForUpdate(booking.bookingId);
        if (successful.isEmpty()) return;
        if (refunds.existsByBooking_BookingId(booking.bookingId)) throw new ResponseStatusException(HttpStatus.CONFLICT, "A refund already exists for this booking.");
        Payment payment = successful.getFirst();
        BigDecimal amount = payment.paymentAmount.multiply(new BigDecimal("0.85")).setScale(2, RoundingMode.HALF_UP);
        cancellation.refundAmount = amount; cancellation.refundStatus = "Completed";
        payment.paymentStatus = "REFUNDED";
        payments.save(payment);
        refunds.save(cancellation);
    }

    private PaymentDetailsResponse response(Payment p) {
        CancellationRefund refund = refunds.findByBooking_BookingId(p.booking.bookingId).orElse(null);
        return new PaymentDetailsResponse(p.paymentId, p.booking.bookingId, p.booking.pnrCode, p.paymentAmount,
                p.paymentMethod, p.paymentStatus, p.transactionReference, p.paymentDate,
                refund == null ? null : refund.refundAmount, refund == null ? null : refund.refundStatus,
                refund == null || p.paymentStatus == null || !p.paymentStatus.equalsIgnoreCase("REFUNDED") ? null : "AVRF-" + p.transactionReference);
    }
    private ResponseStatusException notFound(String m) { return new ResponseStatusException(HttpStatus.NOT_FOUND, m); }
    private ResponseStatusException bad(String m) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, m); }
    private void verifyOwner(Booking booking, Long ownerUserId) {
        if (ownerUserId != null && (booking.ownerUser == null || !ownerUserId.equals(booking.ownerUser.userId)))
            throw notFound("Booking not found.");
    }
}
