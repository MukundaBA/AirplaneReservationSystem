package com.airline.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import jakarta.persistence.EntityManager;

import com.airline.entity.Aircraft;
import com.airline.entity.Airport;
import com.airline.entity.Baggage;
import com.airline.entity.Booking;
import com.airline.entity.BookingPassenger;
import com.airline.entity.CancellationRefund;
import com.airline.entity.CheckIn;
import com.airline.entity.Flight;
import com.airline.entity.Passenger;
import com.airline.entity.Payment;
import com.airline.entity.Seat;
import com.airline.entity.Ticket;
import com.airline.repository.AircraftRepository;
import com.airline.repository.AirportRepository;
import com.airline.repository.BaggageItemRepository;
import com.airline.repository.BaggageRepository;
import com.airline.repository.BaggageStatusHistoryRepository;
import com.airline.repository.BoardingPassRepository;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.CheckInRepository;
import com.airline.repository.FlightRepository;
import com.airline.repository.PassengerRepository;
import com.airline.repository.PaymentRepository;
import com.airline.repository.SeatRepository;
import com.airline.repository.TicketRepository;
import com.airline.security.JwtService;
import com.airline.security.UserPrincipal;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:airline-analytics-tests;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "security.jwt.secret-base64=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdEZW1vU2VjcmV0S2V5Rm9ySFRlc3Rpbmc="
})
@AutoConfigureMockMvc
class AdminAnalyticsIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private EntityManager entityManager;
    @Autowired private JwtService jwt;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private BookingRepository bookings;
    @Autowired private BookingPassengerRepository bookingPassengers;
    @Autowired private FlightRepository flights;
    @Autowired private PassengerRepository passengers;
    @Autowired private PaymentRepository payments;
    @Autowired private CancellationRefundRepository refunds;
    @Autowired private TicketRepository tickets;
    @Autowired private BaggageRepository baggage;
    @Autowired private BaggageItemRepository baggageItems;
    @Autowired private BaggageStatusHistoryRepository baggageHistory;
    @Autowired private CheckInRepository checkIns;
    @Autowired private BoardingPassRepository boardingPasses;
    @Autowired private SeatRepository seats;
    @Autowired private AircraftRepository aircraft;
    @Autowired private AirportRepository airports;

    private String adminToken;
    private String customerToken;

    @BeforeEach
    void cleanDatabase() {
        entityManager.clear();
        jdbc.update("delete from boarding_pass");
        jdbc.update("delete from check_in");
        baggageHistory.deleteAll();
        baggageItems.deleteAll();
        baggage.deleteAll();
        payments.deleteAll();
        jdbc.update("delete from cancellation_refund");
        tickets.deleteAll();
        jdbc.update("delete from booking_passenger");
        bookings.deleteAll();
        passengers.deleteAll();
        flights.deleteAll();
        seats.deleteAll();
        aircraft.deleteAll();
        airports.deleteAll();
        entityManager.clear();
        adminToken = jwt.issue(new UserPrincipal(900L, "Demo Admin", "admin@example.test", "ADMIN"));
        customerToken = jwt.issue(new UserPrincipal(901L, "Demo Customer", "customer@example.test", "CUSTOMER"));
    }

    @Test
    void overviewUsesDateFilteredRowsAndSubtractsCompletedRefunds() throws Exception {
        Dataset data = seedRecentRows();
        createOldBooking(data, LocalDateTime.now().minusDays(40));

        mvc.perform(get("/api/admin/analytics/overview").param("period", "last7days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFlights").value(1))
                .andExpect(jsonPath("$.totalPassengers").value(1))
                .andExpect(jsonPath("$.totalBookings").value(1))
                .andExpect(jsonPath("$.confirmedBookings").value(1))
                .andExpect(jsonPath("$.cancelledBookings").value(0))
                .andExpect(jsonPath("$.totalTickets").value(1))
                .andExpect(jsonPath("$.successfulPayments").value(1))
                .andExpect(jsonPath("$.grossRevenue").value(100.0))
                .andExpect(jsonPath("$.totalRefunds").value(85.0))
                .andExpect(jsonPath("$.netRevenue").value(15.0))
                .andExpect(jsonPath("$.totalBaggageRegistrations").value(1))
                .andExpect(jsonPath("$.totalCheckedInPassengers").value(1));
    }

    @Test
    void bookingAndRevenueAnalyticsAggregateRealDatabaseRows() throws Exception {
        seedRecentRows();
        mvc.perform(get("/api/admin/analytics/bookings").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daily[0].count").value(1))
                .andExpect(jsonPath("$.statuses[0].label").value("CONFIRMED"))
                .andExpect(jsonPath("$.mostBookedFlights[0].flightNumber").value("AI 600"));
        mvc.perform(get("/api/admin/analytics/revenue").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grossSuccessfulPayments").value(100.0))
                .andExpect(jsonPath("$.totalRefunds").value(85.0))
                .andExpect(jsonPath("$.netRevenue").value(15.0))
                .andExpect(jsonPath("$.paymentMethods[0].label").value("CREDIT CARD"))
                .andExpect(jsonPath("$.paymentStatuses[0].label").value("FAILED"))
                .andExpect(jsonPath("$.paymentStatuses[1].label").value("PENDING"))
                .andExpect(jsonPath("$.paymentStatuses[2].label").value("REFUNDED"))
                .andExpect(jsonPath("$.monthly[0].gross").value(100.0))
                .andExpect(jsonPath("$.monthly[0].refunds").value(85.0))
                .andExpect(jsonPath("$.monthly[0].net").value(15.0));
        mvc.perform(get("/api/admin/analytics/flights").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFlights").value(1))
                .andExpect(jsonPath("$.occupancy[0].occupiedSeats").value(1))
                .andExpect(jsonPath("$.popularRoutes[0].route").value("BLR-BOM"));
        mvc.perform(get("/api/admin/analytics/passengers").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPassengers").value(1))
                .andExpect(jsonPath("$.bookingTrends[0].count").value(1));
        mvc.perform(get("/api/admin/analytics/baggage").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRegistrations").value(1))
                .andExpect(jsonPath("$.byType[0].label").value("CABIN"))
                .andExpect(jsonPath("$.lostBags").value(1))
                .andExpect(jsonPath("$.excessFees").value(100.0));
        mvc.perform(get("/api/admin/reports/flights/manifest").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Asha Rao")));
    }

    @Test
    void emptyDatabaseReturnsZeroTotalsAndEmptySeries() throws Exception {
        mvc.perform(get("/api/admin/analytics/overview").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFlights").value(0))
                .andExpect(jsonPath("$.totalPassengers").value(0))
                .andExpect(jsonPath("$.grossRevenue").value(0.0))
                .andExpect(jsonPath("$.netRevenue").value(0.0));
        mvc.perform(get("/api/admin/analytics/bookings").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.daily").isEmpty());
        mvc.perform(get("/api/admin/analytics/revenue").param("period", "last30days")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grossSuccessfulPayments").value(0.0))
                .andExpect(jsonPath("$.totalRefunds").value(0.0))
                .andExpect(jsonPath("$.netRevenue").value(0.0))
                .andExpect(jsonPath("$.monthly").isEmpty())
                .andExpect(jsonPath("$.paymentMethods").isEmpty());
        for (String period : java.util.List.of("today", "last7days", "last30days", "last12months")) {
            mvc.perform(get("/api/admin/analytics/revenue").param("period", period)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/api/admin/analytics/revenue").param("period", "custom")
                        .param("from", LocalDate.now().minusDays(2).toString())
                        .param("to", LocalDate.now().toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/reports/payments").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.startsWith("payment_id,booking_id,pnr,")));
        mvc.perform(get("/api/admin/reports/flights/manifest").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.startsWith("flight_id,flight_number,route,")));
        mvc.perform(get("/api/admin/reports/baggage").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.startsWith("baggage_id,baggage_tag,pnr,")));
        mvc.perform(get("/api/admin/reports/check-ins").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.startsWith("checkin_id,pnr,flight_number,")));
    }

    @Test
    void analyticsAndCsvExportsAreAdminOnlyAndCsvHasHeadingsWhenEmpty() throws Exception {
        mvc.perform(get("/api/admin/analytics/overview")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/analytics/overview").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/reports/bookings").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/reports/bookings").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(org.hamcrest.Matchers.startsWith("booking_id,pnr,booking_date,status,total_amount\r\n")));
    }

    @Test
    void customDateFilterRequiresValidInclusiveDateRange() throws Exception {
        mvc.perform(get("/api/admin/analytics/overview").param("period", "custom")
                        .param("from", "2026-04-02").param("to", "2026-04-01")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
    }

    private Dataset seedRecentRows() {
        LocalDateTime now = LocalDateTime.now();
        Airport departure = new Airport(); departure.airportCode = "BLR"; departure.airportName = "Bengaluru"; departure.city = "Bengaluru"; departure.country = "India";
        departure = airports.saveAndFlush(departure);
        Airport arrival = new Airport(); arrival.airportCode = "BOM"; arrival.airportName = "Mumbai"; arrival.city = "Mumbai"; arrival.country = "India";
        arrival = airports.saveAndFlush(arrival);
        Aircraft plane = new Aircraft(); plane.registrationNumber = "VT-ANA-01"; plane.aircraftModel = "A320"; plane.seatingCapacity = 2;
        plane = aircraft.saveAndFlush(plane);
        Seat seat = new Seat(); seat.aircraft = plane; seat.seatNumber = "1A"; seat.seatClass = "Economy"; seat.seatType = "Window";
        seat = seats.saveAndFlush(seat);
        Seat seat2 = new Seat(); seat2.aircraft = plane; seat2.seatNumber = "1B"; seat2.seatClass = "Economy"; seat2.seatType = "Aisle";
        seats.saveAndFlush(seat2);
        Flight flight = new Flight(); flight.aircraft = plane; flight.departureAirport = departure; flight.arrivalAirport = arrival;
        flight.flightNumber = "AI 600"; flight.flightStatus = "Scheduled"; flight.departureDatetime = now.minusHours(2); flight.arrivalDatetime = now.minusHours(1);
        flight = flights.saveAndFlush(flight);
        Passenger passenger = new Passenger(); passenger.firstName = "Asha"; passenger.lastName = "Rao"; passenger.gender = "Female";
        passenger = passengers.saveAndFlush(passenger);
        Booking booking = new Booking(); booking.pnrCode = "AVANALYTICS1"; booking.bookingStatus = "Confirmed";
        booking.bookingDate = now.minusDays(1); booking.totalAmount = new BigDecimal("100.00");
        booking = bookings.saveAndFlush(booking);
        BookingPassenger link = new BookingPassenger(); link.booking = booking; link.passenger = passenger;
        link.passengerSequence = 1; link.passengerType = "Adult"; bookingPassengers.saveAndFlush(link);
        Ticket ticket = new Ticket(); ticket.booking = booking; ticket.passenger = passenger; ticket.flight = flight;
        ticket.seat = seat; ticket.ticketNumber = "AVT-ANALYTICS-1"; ticket.ticketStatus = "Issued";
        ticket.issueDate = now.minusHours(20); ticket.fareAmount = new BigDecimal("100.00");
        ticket = tickets.saveAndFlush(ticket);
        Payment payment = new Payment(); payment.booking = booking; payment.paymentDate = now.minusHours(19);
        payment.paymentAmount = new BigDecimal("100.00"); payment.paymentMethod = "UPI"; payment.paymentStatus = "REFUNDED";
        payment.transactionReference = "ANALYTICS-PAY-1"; payments.saveAndFlush(payment);
        Payment failed = new Payment(); failed.booking = booking; failed.paymentDate = now.minusHours(18);
        failed.paymentAmount = new BigDecimal("1000.00"); failed.paymentMethod = "Credit Card"; failed.paymentStatus = "FAILED";
        failed.transactionReference = "ANALYTICS-PAY-FAILED"; payments.saveAndFlush(failed);
        Payment pending = new Payment(); pending.booking = booking; pending.paymentDate = now.minusHours(17);
        pending.paymentAmount = new BigDecimal("500.00"); pending.paymentMethod = null; pending.paymentStatus = "PENDING";
        pending.transactionReference = "ANALYTICS-PAY-PENDING"; payments.saveAndFlush(pending);
        CancellationRefund refund = new CancellationRefund(); refund.booking = booking; refund.cancellationDate = now.minusHours(1);
        refund.cancellationReason = "Demo refund"; refund.refundAmount = new BigDecimal("85.00"); refund.refundStatus = "Completed";
        refunds.saveAndFlush(refund);
        CheckIn checkIn = new CheckIn(); checkIn.ticket = ticket; checkIn.checkinDatetime = now.minusMinutes(20);
        checkIn.checkinMethod = "Web"; checkIn.checkinStatus = "Completed"; checkIns.saveAndFlush(checkIn);
        Baggage bag = new Baggage(); bag.ticket = ticket; bag.baggageTag = "AVBG-ANALYTICS-1"; bag.baggageType = "Cabin";
        bag.totalWeight = new BigDecimal("9.00"); bag.baggageStatus = "LOST"; bag.registeredAt = now.minusMinutes(30);
        bag.excessFeeAmount = new BigDecimal("100.00"); baggage.saveAndFlush(bag);
        return new Dataset(flight, passenger, booking);
    }

    private void createOldBooking(Dataset data, LocalDateTime date) {
        Booking old = new Booking(); old.pnrCode = "AVANALYTICS2"; old.bookingStatus = "Cancelled";
        old.bookingDate = date; old.totalAmount = new BigDecimal("50.00"); bookings.saveAndFlush(old);
    }

    private record Dataset(Flight flight, Passenger passenger, Booking booking) {}
}
