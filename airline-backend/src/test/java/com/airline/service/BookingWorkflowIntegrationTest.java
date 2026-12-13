package com.airline.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.airline.dto.BookingDetailsResponse;
import com.airline.dto.BookingRequest;
import com.airline.dto.TravelerRequest;
import com.airline.entity.Aircraft;
import com.airline.entity.Airport;
import com.airline.entity.Booking;
import com.airline.entity.Flight;
import com.airline.entity.Seat;
import com.airline.entity.Payment;
import com.airline.dto.CheckInDtos.CheckInRequest;
import com.airline.repository.AircraftRepository;
import com.airline.repository.AirportRepository;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.CheckInRepository;
import com.airline.repository.BoardingPassRepository;
import com.airline.repository.FlightRepository;
import com.airline.repository.PassengerRepository;
import com.airline.repository.SeatRepository;
import com.airline.repository.TicketRepository;
import com.airline.repository.PaymentRepository;
import com.airline.dto.PaymentRequest;
import com.airline.security.JwtService;
import com.airline.security.UserPrincipal;
import com.airline.entity.AuthUser;
import com.airline.repository.AuthUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:airline-booking-tests;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "security.jwt.secret-base64=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdEZW1vU2VjcmV0S2V5Rm9ySFRlc3Rpbmc="
})
@AutoConfigureMockMvc
class BookingWorkflowIntegrationTest {

    @Autowired private BookingService bookingService;
    @Autowired private CheckInService checkInService;
    @Autowired private PaymentService paymentService;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private FlightRepository flightRepository;
    @Autowired private PassengerRepository passengerRepository;
    @Autowired private SeatRepository seatRepository;
    @Autowired private BookingPassengerRepository bookingPassengerRepository;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private CancellationRefundRepository cancellationRepository;
    @Autowired private CheckInRepository checkInRepository;
    @Autowired private BoardingPassRepository boardingPassRepository;
    @Autowired private AircraftRepository aircraftRepository;
    @Autowired private AirportRepository airportRepository;
    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private JwtService jwtService;
    @Autowired private AuthUserRepository authUsers;
    @Autowired private PasswordEncoder passwordEncoder;

    private Flight flight;
    private Seat firstSeat;
    private Seat secondSeat;

    @BeforeEach
    void cleanAndCreateFlight() {
        jdbcTemplate.update("delete from boarding_pass");
        jdbcTemplate.update("delete from check_in");
        paymentRepository.deleteAll();
        jdbcTemplate.update("delete from cancellation_refund");
        ticketRepository.deleteAll();
        bookingPassengerRepository.deleteAll();
        bookingRepository.deleteAll();
        authUsers.deleteAll();
        passengerRepository.deleteAll();
        flightRepository.deleteAll();
        seatRepository.deleteAll();
        airportRepository.deleteAll();
        aircraftRepository.deleteAll();

        Airport departure = new Airport();
        departure.airportCode = "BLR";
        departure.airportName = "Kempegowda International Airport";
        departure.city = "Bengaluru";
        departure.country = "India";
        departure = airportRepository.saveAndFlush(departure);

        Airport arrival = new Airport();
        arrival.airportCode = "BOM";
        arrival.airportName = "Chhatrapati Shivaji Maharaj International Airport";
        arrival.city = "Mumbai";
        arrival.country = "India";
        arrival = airportRepository.saveAndFlush(arrival);

        Aircraft aircraft = new Aircraft();
        aircraft.registrationNumber = "VT-TEST-01";
        aircraft.aircraftModel = "Airbus A320";
        aircraft.seatingCapacity = 2;
        aircraft = aircraftRepository.saveAndFlush(aircraft);

        firstSeat = createSeat(aircraft, "1A");
        secondSeat = createSeat(aircraft, "1B");

        flight = new Flight();
        flight.aircraft = aircraft;
        flight.departureAirport = departure;
        flight.arrivalAirport = arrival;
        flight.flightNumber = "AI 9901";
        flight.departureDatetime = LocalDateTime.now().plusDays(2);
        flight.arrivalDatetime = flight.departureDatetime.plusHours(2).plusMinutes(20);
        flight.flightStatus = "Scheduled";
        flight.baseFare = new BigDecimal("4250.00");
        flight = flightRepository.saveAndFlush(flight);
    }

    @Test
    void simulatesPaymentAttemptsAndRefundsSuccessfulPaymentOnCancellation() {
        BookingDetailsResponse booking = bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat, "pay@example.in", "Pay"))));
        PaymentService payments = paymentService;
        var failed = payments.initiate(new PaymentRequest(booking.bookingId(), "UPI", "FAILED"), null);
        assertEquals("FAILED", failed.status());
        var success = payments.initiate(new PaymentRequest(booking.bookingId(), "Credit Card", "SUCCESS"), null);
        assertEquals(new BigDecimal("4250.00"), success.amount());
        assertNotNull(success.reference());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> payments.initiate(new PaymentRequest(booking.bookingId(), "UPI", "SUCCESS"), null));

        var cancelled = bookingService.cancel(booking.bookingId(), "Test cancellation");
        assertEquals("Cancelled", cancelled.bookingStatus());
        var history = payments.byPnr(booking.pnrCode(), null);
        assertEquals(2, history.size());
        var refunded = history.stream().filter(p -> "REFUNDED".equals(p.status())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("3612.50"), refunded.refundAmount());
        assertEquals("Completed", refunded.refundStatus());
        assertNotNull(refunded.refundReference());
        assertEquals(1, ticketRepository.findByBooking_BookingId(booking.bookingId()).size());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> bookingService.cancel(booking.bookingId(), "Repeat"));
    }

    @Test
    void paymentLookupRoutesAndAngularCorsPreflightAreMapped() throws Exception {
        Booking booking = new Booking();
        booking.pnrCode = "AVCORS12345";
        booking.bookingStatus = "Confirmed";
        booking.totalAmount = new BigDecimal("4250.00");
        booking = bookingRepository.saveAndFlush(booking);

        mockMvc.perform(get("/api/payments/booking/{id}", booking.bookingId)
                        .header("Origin", "http://localhost:4200").header("Authorization", adminToken()))
                .andExpect(status().isOk()).andExpect(content().json("[]"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mockMvc.perform(get("/api/payments/pnr").param("value", booking.pnrCode)
                        .header("Origin", "http://localhost:4200").header("Authorization", adminToken()))
                .andExpect(status().isOk()).andExpect(content().json("[]"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mockMvc.perform(options("/api/payments/booking/{id}", booking.bookingId)
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void confirmsSingleAndMultiplePassengerBookingsWithServerPnrFareAndRelationships() {
        BookingDetailsResponse single = bookingService.confirm(new BookingRequest(
                flight.flightId,
                List.of(traveler(firstSeat, "asha@example.in", "Asha"))));

        assertNotNull(single.pnrCode());
        assertTrue(single.pnrCode().startsWith("AV"));
        assertEquals("Confirmed", single.bookingStatus());
        assertEquals(new BigDecimal("4250.00"), single.totalAmount());
        assertEquals("1A", single.passengers().getFirst().seatNumber());
        assertEquals(1, bookingPassengerRepository.findByBooking_BookingIdOrderByPassengerSequenceAsc(single.bookingId()).size());
        assertEquals(1, ticketRepository.findByBooking_BookingId(single.bookingId()).size());

        Flight secondFlight = new Flight();
        secondFlight.aircraft = flight.aircraft;
        secondFlight.departureAirport = flight.departureAirport;
        secondFlight.arrivalAirport = flight.arrivalAirport;
        secondFlight.flightNumber = "AI 9902";
        secondFlight.departureDatetime = flight.departureDatetime.plusDays(1);
        secondFlight.arrivalDatetime = secondFlight.departureDatetime.plusHours(2);
        secondFlight.flightStatus = "Scheduled";
        secondFlight.baseFare = flight.baseFare;
        secondFlight = flightRepository.saveAndFlush(secondFlight);
        BookingDetailsResponse multiple = bookingService.confirm(new BookingRequest(
                secondFlight.flightId,
                List.of(
                        traveler(firstSeat, "mira@example.in", "Mira"),
                        traveler(secondSeat, "rohan@example.in", "Rohan"))));
        assertNotEquals(single.pnrCode(), multiple.pnrCode());
        assertEquals(new BigDecimal("8500.00"), multiple.totalAmount());
        assertEquals(2, multiple.passengers().size());
        assertEquals(2, ticketRepository.findByBooking_BookingId(multiple.bookingId()).size());
    }

    @Test
    void rejectsOccupiedOrWrongAircraftSeatsWithoutCreatingAnotherBooking() {
        bookingService.confirm(new BookingRequest(
                flight.flightId,
                List.of(traveler(firstSeat, "first@example.in", "First"))));

        ResponseStatusException occupied = assertThrows(ResponseStatusException.class,
                () -> bookingService.confirm(new BookingRequest(
                        flight.flightId,
                        List.of(traveler(firstSeat, "second@example.in", "Second")))));
        assertEquals(409, occupied.getStatusCode().value());

        Aircraft otherAircraft = new Aircraft();
        otherAircraft.registrationNumber = "VT-TEST-02";
        otherAircraft.aircraftModel = "Boeing 737";
        otherAircraft = aircraftRepository.saveAndFlush(otherAircraft);
        Seat foreignSeat = createSeat(otherAircraft, "1A");
        ResponseStatusException wrongAircraft = assertThrows(ResponseStatusException.class,
                () -> bookingService.confirm(new BookingRequest(
                        flight.flightId,
                        List.of(traveler(foreignSeat, "third@example.in", "Third")))));
        assertEquals(400, wrongAircraft.getStatusCode().value());
        assertEquals(1, bookingRepository.count());
        assertEquals(1, ticketRepository.count());
    }

    @Test
    void serializesConcurrentAttemptsForTheSameSeat() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = workers.submit(() -> tryConfirm(ready, start, "race1@example.in", "Ravi"));
            Future<Boolean> second = workers.submit(() -> tryConfirm(ready, start, "race2@example.in", "Neha"));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, bookingRepository.count());
            assertEquals(1, ticketRepository.count());
        } finally {
            workers.shutdownNow();
        }
    }

    @Test
    void invalidFlightAndPassengerRequestsAreRejected() throws Exception {
        ResponseStatusException missingFlight = assertThrows(ResponseStatusException.class,
                () -> bookingService.confirm(new BookingRequest(999999L,
                        List.of(traveler(firstSeat, "nobody@example.in", "Nobody")))));
        assertEquals(404, missingFlight.getStatusCode().value());

        mockMvc.perform(post("/api/bookings/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", adminToken())
                        .content("""
                                {"flightId":%d,"passengers":[{"seatId":%d,"firstName":"","lastName":"Rao","dateOfBirth":"1995-01-01","email":"not-an-email","phoneNumber":"123","passengerType":"Adult"}]}
                                """.formatted(flight.flightId, firstSeat.seatId)))
                .andExpect(status().isBadRequest());
        assertEquals(0, bookingRepository.count());
        assertEquals(0, passengerRepository.count());
    }

    @Test
    void requiresAuthenticationAndRestrictsAdministrativeApis() throws Exception {
        mockMvc.perform(get("/api/passengers")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/passengers").header("Authorization", customerToken()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/flights")).andExpect(status().isOk());
    }

    @Test
    void registersUniqueCustomerAndVerifiesPasswordForLogin() throws Exception {
        String payload = """
                {"fullName":"Test Traveler","email":"new@example.in","phoneNumber":"+919876543210","password":"test-password-123","passwordConfirmation":"test-password-123"}
                """;
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.accessToken").isNotEmpty());
        AuthUser user=authUsers.findByEmailIgnoreCase("new@example.in").orElseThrow();
        assertTrue(passwordEncoder.matches("test-password-123",user.passwordHash));
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload)).andExpect(status().isConflict());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"new@example.in\",\"password\":\"test-password-123\"}"))
                .andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.user.email").value("new@example.in"));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"new@example.in\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotLookupAnotherOwnersBookingByPnr() throws Exception {
        AuthUser owner=new AuthUser(); owner.fullName="Owner"; owner.email="owner@example.in"; owner.phoneNumber="1234567890";
        owner.passwordHash=passwordEncoder.encode("password-123"); owner.role="CUSTOMER"; owner=authUsers.saveAndFlush(owner);
        Booking owned=new Booking(); owned.pnrCode="AVOWNER12345"; owned.bookingStatus="Confirmed"; owned.totalAmount=BigDecimal.TEN; owned.ownerUser=owner;
        owned=bookingRepository.saveAndFlush(owned);
        String ownerToken="Bearer "+jwtService.issue(new UserPrincipal(owner.userId,owner.fullName,owner.email,owner.role));
        mockMvc.perform(get("/api/bookings/lookup").param("pnr",owned.pnrCode).header("Authorization",ownerToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/bookings/lookup").param("pnr",owned.pnrCode).header("Authorization",customerToken())).andExpect(status().isNotFound());
    }

    @Test
    void customerCannotReadAnotherAccountsPaymentAndExpiredJwtIsRejected() throws Exception {
        AuthUser owner=new AuthUser(); owner.fullName="Owner"; owner.email="payment-owner@example.in"; owner.phoneNumber="1234567890";
        owner.passwordHash=passwordEncoder.encode("password-123"); owner.role="CUSTOMER"; owner=authUsers.saveAndFlush(owner);
        Booking owned=new Booking(); owned.pnrCode="AVPAYOWN1234"; owned.bookingStatus="Confirmed"; owned.totalAmount=BigDecimal.TEN; owned.ownerUser=owner;
        owned=bookingRepository.saveAndFlush(owned);
        Payment payment=new Payment(); payment.booking=owned; payment.paymentAmount=BigDecimal.TEN; payment.paymentDate=LocalDateTime.now();
        payment.paymentMethod="UPI"; payment.paymentStatus="SUCCESS"; payment.transactionReference="SECURE-TEST-REF";
        paymentRepository.saveAndFlush(payment);
        String ownerToken="Bearer "+jwtService.issue(new UserPrincipal(owner.userId,owner.fullName,owner.email,owner.role));
        mockMvc.perform(get("/api/payments/booking/{id}",owned.bookingId).header("Authorization",ownerToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/payments/booking/{id}",owned.bookingId).header("Authorization",customerToken())).andExpect(status().isNotFound());
        JwtService expired = new JwtService("VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdEZW1vU2VjcmV0S2V5Rm9ySFRlc3Rpbmc=", -1000);
        String expiredToken="Bearer "+expired.issue(new UserPrincipal(owner.userId,owner.fullName,owner.email,owner.role));
        mockMvc.perform(get("/api/bookings/lookup").param("pnr",owned.pnrCode).header("Authorization",expiredToken)).andExpect(status().isUnauthorized());
    }

    @Test
    void checksInSelectedOwnedPassengerAndCreatesUniqueBoardingPassOnce() {
        AuthUser owner=createUser("checkin-owner@example.in");
        BookingDetailsResponse booking=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat,"checkin-traveler@example.in","Traveler"))),owner.userId);
        Payment payment=new Payment(); payment.booking=bookingRepository.findById(booking.bookingId()).orElseThrow();
        payment.paymentAmount=booking.totalAmount(); payment.paymentDate=LocalDateTime.now(); payment.paymentMethod="UPI";
        payment.paymentStatus="SUCCESS"; payment.transactionReference="CHECKIN-PAY-1"; paymentRepository.saveAndFlush(payment);

        var passes=checkInService.checkIn(booking.bookingId(),owner.userId,new CheckInRequest(List.of(booking.passengers().getFirst().ticketId())));
        assertEquals(1,passes.size());
        assertEquals(booking.pnrCode(),passes.getFirst().pnr());
        assertEquals("1A",passes.getFirst().seatNumber());
        assertNotNull(passes.getFirst().boardingPassNumber());
        assertEquals(1,checkInService.myPasses(owner.userId).size());
        assertThrows(ResponseStatusException.class,()->checkInService.checkIn(booking.bookingId(),owner.userId,
                new CheckInRequest(List.of(booking.passengers().getFirst().ticketId()))));
        assertThrows(ResponseStatusException.class,()->checkInService.myPass(passes.getFirst().boardingPassId(),999999L));
    }

    @Test
    void rejectsUnpaidAndCancelledBookingsAtCheckIn() {
        AuthUser owner=createUser("checkin-unpaid@example.in");
        BookingDetailsResponse unpaid=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat,"unpaid-traveler@example.in","Unpaid"))),owner.userId);
        ResponseStatusException unpaidError=assertThrows(ResponseStatusException.class,()->checkInService.checkIn(
                unpaid.bookingId(),owner.userId,new CheckInRequest(List.of(unpaid.passengers().getFirst().ticketId()))));
        assertEquals(409,unpaidError.getStatusCode().value());
        bookingService.cancel(unpaid.bookingId(),"Passenger cancelled",owner.userId);
        ResponseStatusException cancelled=assertThrows(ResponseStatusException.class,()->checkInService.checkIn(
                unpaid.bookingId(),owner.userId,new CheckInRequest(List.of(unpaid.passengers().getFirst().ticketId()))));
        assertEquals(409,cancelled.getStatusCode().value());
    }

    @Test
    void checkInEndpointsEnforceCustomerOwnershipAndAdminRole() throws Exception {
        AuthUser owner=createUser("checkin-api-owner@example.in");
        BookingDetailsResponse booking=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat,"checkin-api-traveler@example.in","Api"))),owner.userId);
        Payment payment=new Payment(); payment.booking=bookingRepository.findById(booking.bookingId()).orElseThrow();
        payment.paymentAmount=booking.totalAmount(); payment.paymentDate=LocalDateTime.now(); payment.paymentMethod="UPI";
        payment.paymentStatus="SUCCESS"; payment.transactionReference="CHECKIN-API-PAY"; paymentRepository.saveAndFlush(payment);
        String ownerToken="Bearer "+jwtService.issue(new UserPrincipal(owner.userId,owner.fullName,owner.email,owner.role));
        long ticketId=booking.passengers().getFirst().ticketId();

        mockMvc.perform(get("/api/check-in/mine").header("Authorization",ownerToken))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].pnr").value(booking.pnrCode()));
        mockMvc.perform(post("/api/check-in/{bookingId}",booking.bookingId()).header("Authorization",ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ticketIds\":["+ticketId+"]}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].boardingPassNumber").isNotEmpty());
        mockMvc.perform(post("/api/check-in/{bookingId}",booking.bookingId()).header("Authorization",customerToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ticketIds\":["+ticketId+"]}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/check-ins").header("Authorization",customerToken()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/check-ins").header("Authorization",adminToken()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].pnr").value(booking.pnrCode()));
        mockMvc.perform(get("/api/admin/check-ins/manifest").param("flightId",String.valueOf(flight.flightId))
                        .header("Authorization",customerToken()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/check-ins/manifest").param("flightId",String.valueOf(flight.flightId))
                        .header("Authorization",adminToken()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].checkInStatus").value("Completed"));
        assertEquals(1,checkInRepository.count());
        assertEquals(1,boardingPassRepository.count());
    }

    @Test
    void issuesMissingPassForLegacyCheckInWithoutDuplicatingCheckIn() {
        AuthUser owner=createUser("legacy-checkin-owner@example.in");
        BookingDetailsResponse booking=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat,"legacy-checkin-traveler@example.in","Legacy"))),owner.userId);
        Payment payment=new Payment(); payment.booking=bookingRepository.findById(booking.bookingId()).orElseThrow();
        payment.paymentAmount=booking.totalAmount(); payment.paymentDate=LocalDateTime.now(); payment.paymentMethod="UPI";
        payment.paymentStatus="SUCCESS"; payment.transactionReference="LEGACY-CHECKIN-PAY"; paymentRepository.saveAndFlush(payment);
        var ticket=ticketRepository.findById(booking.passengers().getFirst().ticketId()).orElseThrow();
        var legacyCheckIn=new com.airline.entity.CheckIn(); legacyCheckIn.ticket=ticket;
        legacyCheckIn.checkinDatetime=LocalDateTime.now(); legacyCheckIn.checkinMethod="Kiosk";
        legacyCheckIn.checkinStatus="Completed"; checkInRepository.saveAndFlush(legacyCheckIn);

        var passes=checkInService.checkIn(booking.bookingId(),owner.userId,
                new CheckInRequest(List.of(booking.passengers().getFirst().ticketId())));
        assertEquals(1,passes.size());
        assertEquals(1,checkInRepository.count());
        assertEquals(1,boardingPassRepository.count());
    }

    private AuthUser createUser(String email) {
        AuthUser user=new AuthUser(); user.fullName="Check In Customer"; user.email=email; user.phoneNumber="9876543210";
        user.passwordHash=passwordEncoder.encode("test-password-123"); user.role="CUSTOMER";
        return authUsers.saveAndFlush(user);
    }

    private String adminToken() { return "Bearer " + jwtService.issue(new UserPrincipal(1L, "Admin", "admin@test", "ADMIN")); }
    private String customerToken() { return "Bearer " + jwtService.issue(new UserPrincipal(999999L, "Customer", "customer@test", "CUSTOMER")); }

    @Test
    void rollsBackNewPassengerWhenALaterPassengerValidationFails() {
        TravelerRequest duplicateA = traveler(firstSeat, "same@example.in", "Same");
        TravelerRequest duplicateB = traveler(secondSeat, "same@example.in", "Same");
        assertThrows(ResponseStatusException.class,
                () -> bookingService.confirm(new BookingRequest(flight.flightId, List.of(duplicateA, duplicateB))));
        assertEquals(0, bookingRepository.count());
        assertEquals(0, passengerRepository.count());
        assertEquals(0, bookingPassengerRepository.count());
        assertEquals(0, ticketRepository.count());
    }

    @Test
    void cancellationKeepsTicketHistoryAndMakesTheSeatAvailableAndCannotRepeat() {
        BookingDetailsResponse booking = bookingService.confirm(new BookingRequest(
                flight.flightId,
                List.of(traveler(firstSeat, "cancel@example.in", "Kiran"))));

        BookingDetailsResponse cancelled = bookingService.cancel(booking.bookingId(), "Travel plan changed");
        assertEquals("Cancelled", cancelled.bookingStatus());
        assertEquals("Cancelled", cancelled.passengers().getFirst().ticketStatus());
        assertEquals("1A", cancelled.passengers().getFirst().seatNumber());
        assertEquals(1, ticketRepository.findByBooking_BookingId(booking.bookingId()).size());
        assertEquals(1, cancellationRepository.count());
        assertTrue(bookingService.getSeatAvailability(flight.flightId).stream()
                .filter(seat -> seat.seatId().equals(firstSeat.seatId))
                .findFirst().orElseThrow().available());

        ResponseStatusException repeated = assertThrows(ResponseStatusException.class,
                () -> bookingService.cancel(booking.bookingId(), "Again"));
        assertEquals(409, repeated.getStatusCode().value());
    }

    @Test
    void genericBookingCrudIgnoresCustomerPnrAndDatabaseRejectsDuplicates() throws Exception {
        String body = "{\"pnrCode\":\"CUSTOMER-PNR\",\"bookingStatus\":\"Confirmed\",\"totalAmount\":1}";
        String first = mockMvc.perform(post("/api/bookings").header("Authorization", adminToken()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(post("/api/bookings").header("Authorization", adminToken()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(!first.contains("CUSTOMER-PNR"));
        assertTrue(!second.contains("CUSTOMER-PNR"));
        assertEquals(2, bookingRepository.count());

        Booking stored = bookingRepository.findAll().getFirst();
        Booking duplicate = new Booking();
        duplicate.pnrCode = stored.pnrCode;
        duplicate.bookingDate = LocalDateTime.now();
        duplicate.bookingStatus = "Pending";
        duplicate.totalAmount = BigDecimal.ZERO;
        assertThrows(RuntimeException.class, () -> bookingRepository.saveAndFlush(duplicate));
    }

    private boolean tryConfirm(CountDownLatch ready, CountDownLatch start, String email, String name) {
        ready.countDown();
        try {
            if (!start.await(5, TimeUnit.SECONDS)) return false;
            bookingService.confirm(new BookingRequest(flight.flightId, List.of(traveler(firstSeat, email, name))));
            return true;
        } catch (Exception expectedForLoser) {
            return false;
        }
    }

    private TravelerRequest traveler(Seat seat, String email, String firstName) {
        return new TravelerRequest(
                seat.seatId,
                firstName,
                null,
                "Rao",
                LocalDate.of(1994, 5, 20),
                "",
                email,
                "+91 98765 43210",
                null,
                "Adult");
    }

    private Seat createSeat(Aircraft aircraft, String seatNumber) {
        Seat seat = new Seat();
        seat.aircraft = aircraft;
        seat.seatNumber = seatNumber;
        seat.seatClass = "Economy";
        seat.seatType = "Window";
        return seatRepository.saveAndFlush(seat);
    }
}
