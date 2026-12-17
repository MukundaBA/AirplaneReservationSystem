package com.airline.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.airline.dto.BookingDetailsResponse;
import com.airline.dto.BookingRequest;
import com.airline.dto.TravelerRequest;
import com.airline.entity.Aircraft;
import com.airline.entity.Airport;
import com.airline.entity.Booking;
import com.airline.entity.BookingPassengerId;
import com.airline.entity.Flight;
import com.airline.entity.Seat;
import com.airline.entity.Payment;
import com.airline.entity.CheckIn;
import com.airline.entity.BoardingPass;
import com.airline.entity.CancellationRefund;
import com.airline.entity.Ticket;
import com.airline.dto.CheckInDtos.CheckInRequest;
import com.airline.dto.BaggageDtos.BaggageRequest;
import com.airline.entity.Baggage;
import com.airline.entity.BaggageItem;
import com.airline.entity.BaggageItemId;
import com.airline.repository.AircraftRepository;
import com.airline.repository.AirportRepository;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.CheckInRepository;
import com.airline.repository.BoardingPassRepository;
import com.airline.repository.BaggageRepository;
import com.airline.repository.BaggageItemRepository;
import com.airline.repository.BaggageStatusHistoryRepository;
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
    @Autowired private BaggageService baggageService;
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
    @Autowired private BaggageRepository baggageRepository;
    @Autowired private BaggageItemRepository baggageItemRepository;
    @Autowired private BaggageStatusHistoryRepository baggageHistoryRepository;
    @Autowired private AircraftRepository aircraftRepository;
    @Autowired private AirportRepository airportRepository;
    @Autowired private com.airline.repository.TerminalRepository terminalRepository;
    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private JwtService jwtService;
    @Autowired private AuthUserRepository authUsers;
    @Autowired private PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private Flight flight;
    private Seat firstSeat;
    private Seat secondSeat;

    @BeforeEach
    void cleanAndCreateFlight() {
        jdbcTemplate.update("delete from boarding_pass");
        jdbcTemplate.update("delete from check_in");
        baggageHistoryRepository.deleteAll();
        baggageItemRepository.deleteAll();
        baggageRepository.deleteAll();
        paymentRepository.deleteAll();
        jdbcTemplate.update("delete from cancellation_refund");
        ticketRepository.deleteAll();
        bookingPassengerRepository.deleteAll();
        bookingRepository.deleteAll();
        authUsers.deleteAll();
        passengerRepository.deleteAll();
        flightRepository.deleteAll();
        terminalRepository.deleteAll();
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
                        .header("Authorization", customerToken())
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
    void allowsUnusedAirportDeletionAndReportsAirportTerminalAndAircraftDependencies() throws Exception {
        Airport unused = new Airport();
        unused.airportCode = "PNQ";
        unused.airportName = "Pune Airport";
        unused.city = "Pune";
        unused.country = "India";
        unused = airportRepository.saveAndFlush(unused);
        mockMvc.perform(delete("/api/airports/{id}", unused.airportId).header("Authorization", customerToken()))
                .andExpect(status().isForbidden());
        assertTrue(airportRepository.existsById(unused.airportId));
        mockMvc.perform(delete("/api/airports/{id}", unused.airportId).header("Authorization", adminToken()))
                .andExpect(status().isOk());
        assertTrue(!airportRepository.existsById(unused.airportId));

        com.airline.entity.Terminal terminal = new com.airline.entity.Terminal();
        terminal.airport = flight.departureAirport;
        terminal.terminalName = "Terminal 1";
        terminal = terminalRepository.saveAndFlush(terminal);
        flight.departureTerminal = terminal;
        flightRepository.saveAndFlush(flight);

        mockMvc.perform(delete("/api/airports/{id}", flight.departureAirport.airportId)
                        .header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("1 flight and 1 terminal")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[0].entityType").value("flights"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[0].count").value(1))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[1].entityType").value("terminals"));
        mockMvc.perform(delete("/api/terminals/{id}", terminal.terminalId).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[0].entityType").value("departing flights"));
        mockMvc.perform(delete("/api/aircraft/{id}", flight.aircraft.aircraftId).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("1 flight and 2 seats")));
        assertTrue(airportRepository.existsById(flight.departureAirport.airportId));
        assertTrue(terminalRepository.existsById(terminal.terminalId));
        assertTrue(aircraftRepository.existsById(flight.aircraft.aircraftId));
        assertEquals(1, flightRepository.count());
    }

    @Test
    void preservesPassengerBookingFlightSeatAndBaggageHistoryWhenDeleteIsBlocked() throws Exception {
        AuthUser owner = createUser("delete-policy-owner@example.in");
        BookingDetailsResponse booking = bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat, "delete-policy-passenger@example.in", "History"))), owner.userId);
        long passengerId = booking.passengers().getFirst().passengerId();
        long ticketId = booking.passengers().getFirst().ticketId();
        mockMvc.perform(delete("/api/passengers/{id}", passengerId).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[*].entityType")
                        .value(org.hamcrest.Matchers.hasItems("booking-passenger links", "tickets")));
        mockMvc.perform(delete("/api/bookings/{id}", booking.bookingId()).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[*].entityType")
                        .value(org.hamcrest.Matchers.hasItems("booking-passenger links", "tickets")));
        mockMvc.perform(delete("/api/flights/{id}", flight.flightId).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[0].entityType").value("tickets"));
        mockMvc.perform(delete("/api/seats/{id}", firstSeat.seatId).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[0].count").value(1));
        mockMvc.perform(delete("/api/booking-passengers/{bookingId}/{passengerId}", booking.bookingId(), passengerId)
                        .header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[0].entityType").value("tickets"));
        mockMvc.perform(delete("/api/tickets/{id}", ticketId).header("Authorization", adminToken()))
                .andExpect(status().isConflict());

        var baggageRecord = baggageService.register(new BaggageRequest(ticketId, "Checked", new BigDecimal("20.00")), owner.userId);
        mockMvc.perform(delete("/api/baggage/{id}", baggageRecord.baggageId()).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[*].entityType")
                        .value(org.hamcrest.Matchers.hasItems("baggage items", "tracking history records")));

        assertTrue(passengerRepository.existsById(passengerId));
        assertTrue(bookingRepository.existsById(booking.bookingId()));
        assertTrue(flightRepository.existsById(flight.flightId));
        assertTrue(seatRepository.existsById(firstSeat.seatId));
        assertTrue(ticketRepository.existsById(ticketId));
        assertTrue(baggageRepository.existsById(baggageRecord.baggageId()));
        assertEquals(1, baggageItemRepository.countByBaggage_BaggageId(baggageRecord.baggageId()));
        assertEquals(1, baggageHistoryRepository.countByBaggage_BaggageId(baggageRecord.baggageId()));
    }

    @Test
    void reportsBookingPaymentAndRefundDependenciesAndNeverDeletesFinancialHistory() throws Exception {
        BookingDetailsResponse booking = bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat, "delete-payment@example.in", "Payment"))));
        var payment = paymentService.initiate(new PaymentRequest(booking.bookingId(), "UPI", "SUCCESS"), null);

        mockMvc.perform(delete("/api/bookings/{id}", booking.bookingId()).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies[*].entityType")
                        .value(org.hamcrest.Matchers.hasItems("payments")));
        mockMvc.perform(delete("/api/payments/{id}", payment.paymentId()).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("immutable financial history")));

        bookingService.cancel(booking.bookingId(), "Testing protected refund history");
        var refund = cancellationRepository.findByBooking_BookingId(booking.bookingId()).orElseThrow();
        mockMvc.perform(delete("/api/cancellations/{id}", refund.cancellationId).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("immutable financial history")));
        assertTrue(bookingRepository.existsById(booking.bookingId()));
        assertTrue(paymentRepository.existsById(payment.paymentId()));
        assertTrue(cancellationRepository.existsById(refund.cancellationId));
    }

    @Test
    void customerCanCompleteReservationPaymentCheckInBaggageAndRefundThroughApi() throws Exception {
        String registration = """
                {"fullName":"Asha Rao","email":"asha.e2e@example.in","phoneNumber":"+919876543210","password":"test-password-123","passwordConfirmation":"test-password-123"}
                """;
        String registrationBody = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String customer = "Bearer " + objectMapper.readTree(registrationBody).path("accessToken").asText();

        mockMvc.perform(get("/api/airports"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].airportCode").isNotEmpty());
        mockMvc.perform(get("/api/flights"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].flightId").value(flight.flightId));
        mockMvc.perform(get("/api/flights/{flightId}/seats", flight.flightId))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].available").value(true));

        String checkInBookingBody = """
                {"flightId":%d,"passengers":[{"seatId":%d,"firstName":"Asha","lastName":"Rao","dateOfBirth":"1994-05-20","gender":"Female","email":"asha.e2e@example.in","phoneNumber":"+919876543210","passengerType":"Adult"}]}
                """.formatted(flight.flightId, firstSeat.seatId);
        String checkInBookingResponse = mockMvc.perform(post("/api/bookings/confirm").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content(checkInBookingBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode checkInBooking = objectMapper.readTree(checkInBookingResponse);
        long checkInBookingId = checkInBooking.path("bookingId").asLong();
        long checkInTicketId = checkInBooking.path("passengers").get(0).path("ticketId").asLong();
        String pnr = checkInBooking.path("pnrCode").asText();

        mockMvc.perform(post("/api/payments/initiate").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":" + checkInBookingId + ",\"paymentMethod\":\"UPI\",\"simulatedOutcome\":\"SUCCESS\"}"))
                .andExpect(status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.status").value("SUCCESS"));
        mockMvc.perform(get("/api/bookings/lookup").param("pnr", pnr).header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.bookingId").value(checkInBookingId));
        mockMvc.perform(get("/api/payments/pnr").param("value", pnr).header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].status").value("SUCCESS"));
        mockMvc.perform(get("/api/bookings/mine").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].pnrCode").value(pnr));
        mockMvc.perform(get("/api/payments/mine").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].bookingId").value(checkInBookingId));

        mockMvc.perform(get("/api/check-in/booking/{bookingId}", checkInBookingId).header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.eligible").value(true));
        mockMvc.perform(post("/api/check-in/{bookingId}", checkInBookingId).header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ticketIds\":[" + checkInTicketId + "]}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].boardingPassNumber").isNotEmpty());
        mockMvc.perform(get("/api/boarding-passes/mine").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].pnr").value(pnr));

        String baggageRequest = "{\"ticketId\":" + checkInTicketId + ",\"baggageType\":\"Checked\",\"weight\":\"20.00\"}";
        mockMvc.perform(post("/api/baggage/quote").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content(baggageRequest))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.excessFeeAmount").value(2500.0));
        String baggageResponse = mockMvc.perform(post("/api/baggage/register").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content(baggageRequest))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.baggageTag").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        long baggageId = objectMapper.readTree(baggageResponse).path("baggageId").asLong();
        mockMvc.perform(get("/api/baggage/mine").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].ticketId").value(checkInTicketId));
        mockMvc.perform(get("/api/baggage/{baggageId}/tracking", baggageId).header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].status").value("REGISTERED"));

        String cancellationBookingBody = """
                {"flightId":%d,"passengers":[{"seatId":%d,"firstName":"Vikram","lastName":"Shah","dateOfBirth":"1990-02-10","gender":"Male","email":"vikram.e2e@example.in","phoneNumber":"+919876543211","passengerType":"Adult"}]}
                """.formatted(flight.flightId, secondSeat.seatId);
        String cancellationBookingResponse = mockMvc.perform(post("/api/bookings/confirm").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content(cancellationBookingBody))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode cancellationBooking = objectMapper.readTree(cancellationBookingResponse);
        long cancellationBookingId = cancellationBooking.path("bookingId").asLong();
        long cancellationTicketId = cancellationBooking.path("passengers").get(0).path("ticketId").asLong();
        mockMvc.perform(post("/api/payments/initiate").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":" + cancellationBookingId + ",\"paymentMethod\":\"Credit Card\",\"simulatedOutcome\":\"SUCCESS\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/bookings/{bookingId}/cancel", cancellationBookingId).header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Demonstration cancellation\"}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.bookingStatus").value("Cancelled"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengers[0].ticketStatus").value("Cancelled"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengers[0].seatNumber").value("1B"));
        JsonNode paymentHistory = objectMapper.readTree(mockMvc.perform(get("/api/payments/mine").header("Authorization", customer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        boolean hasCompletedRefund = false;
        for (JsonNode payment : paymentHistory) {
            if (payment.path("bookingId").asLong() == cancellationBookingId) {
                hasCompletedRefund = "REFUNDED".equals(payment.path("status").asText())
                        && "Completed".equals(payment.path("refundStatus").asText())
                        && new BigDecimal("3612.50").compareTo(payment.path("refundAmount").decimalValue()) == 0;
            }
        }
        assertTrue(hasCompletedRefund);

        JsonNode seats = objectMapper.readTree(mockMvc.perform(get("/api/flights/{flightId}/seats", flight.flightId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertTrue(findSeat(seats, firstSeat.seatId).path("available").asBoolean() == false);
        assertTrue(findSeat(seats, secondSeat.seatId).path("available").asBoolean());
        mockMvc.perform(get("/api/tickets").header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[?(@.ticketId == " + cancellationTicketId + ")]").isNotEmpty());
        mockMvc.perform(get("/api/admin/analytics/overview").header("Authorization", adminToken()))
                .andExpect(status().isOk());
    }

    private JsonNode findSeat(JsonNode seats, long seatId) {
        for (JsonNode seat : seats) if (seat.path("seatId").asLong() == seatId) return seat;
        throw new AssertionError("Seat was not returned by the flight availability API: " + seatId);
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
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].pnr").value(booking.pnrCode()))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].passengers[0].eligible").value(true))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].passengers[0].checkedIn").value(false));
        mockMvc.perform(post("/api/check-in/{bookingId}",booking.bookingId()).header("Authorization",ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ticketIds\":["+ticketId+"]}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].boardingPassNumber").isNotEmpty());
        mockMvc.perform(get("/api/check-in/booking/{bookingId}",booking.bookingId()).header("Authorization",ownerToken))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.eligible").value(true))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengers[0].checkedIn").value(true))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengers[0].boardingPass.boardingPassNumber").isNotEmpty());
        mockMvc.perform(get("/api/check-in/mine").header("Authorization",ownerToken))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].passengers[0].checkedIn").value(true));
        mockMvc.perform(post("/api/check-in/{bookingId}",booking.bookingId()).header("Authorization",ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ticketIds\":["+ticketId+"]}"))
                .andExpect(status().isConflict());
        long checkInId = checkInRepository.findByTicket_TicketId(ticketId).orElseThrow().checkinId;
        mockMvc.perform(delete("/api/checkins/{id}", checkInId).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("Check-in records are retained")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dependencies").isArray());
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

    @Test
    void baggageQuoteUsesServerAllowanceAndFeeAndPersistsTagCompositeItemAndHistory() {
        AuthUser owner=createUser("baggage-owner@example.in");
        BookingDetailsResponse booking=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat,"baggage-passenger@example.in","Baggage"))),owner.userId);
        Long ticketId=booking.passengers().getFirst().ticketId();

        var quote=baggageService.quote(new BaggageRequest(ticketId,"Checked",new BigDecimal("20.00")),owner.userId);
        assertEquals(new BigDecimal("15.00"),quote.allowedWeight());
        assertEquals(new BigDecimal("5.00"),quote.excessWeightAfter());
        assertEquals(new BigDecimal("2500.00"),quote.excessFeeAmount());

        var first=baggageService.register(new BaggageRequest(ticketId,"Checked",new BigDecimal("20.00")),owner.userId);
        assertTrue(first.baggageTag().startsWith("AVBG-"));
        assertEquals("REGISTERED",first.baggageStatus());
        assertEquals(new BigDecimal("2500.00"),first.excessFeeAmount());
        BaggageItemId compositeId=new BaggageItemId(); compositeId.baggage=first.baggageId(); compositeId.baggageSequence=1;
        assertTrue(baggageItemRepository.existsById(compositeId));
        assertEquals("Checked",baggageItemRepository.findById(compositeId).orElseThrow().baggageCategory);
        assertEquals(1,first.history().size());

        Baggage duplicateTag=new Baggage();
        duplicateTag.ticket=ticketRepository.findById(ticketId).orElseThrow();
        duplicateTag.baggageType="Checked"; duplicateTag.totalWeight=BigDecimal.ONE;
        duplicateTag.baggageStatus="REGISTERED"; duplicateTag.baggageTag=first.baggageTag();
        assertThrows(RuntimeException.class,()->baggageRepository.saveAndFlush(duplicateTag));

        var second=baggageService.register(new BaggageRequest(ticketId,"Checked",new BigDecimal("2.00")),owner.userId);
        assertNotEquals(first.baggageTag(),second.baggageTag());
        assertEquals(new BigDecimal("1000.00"),second.excessFeeAmount());
        assertEquals(new BigDecimal("22.00"),second.registeredWeight());
        assertEquals(new BigDecimal("3500.00"),baggageService.summary().excessFeeTotal());
    }

    @Test
    void baggageRejectsInvalidWeightsBrokenPassengerLinkAndOtherOwners() {
        AuthUser owner=createUser("baggage-owner-two@example.in");
        AuthUser other=createUser("baggage-other@example.in");
        BookingDetailsResponse booking=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat,"baggage-passenger-two@example.in","Traveler"))),owner.userId);
        Long ticketId=booking.passengers().getFirst().ticketId();
        assertEquals(404,assertThrows(ResponseStatusException.class,()->baggageService.quote(
                new BaggageRequest(ticketId,"Cabin",new BigDecimal("1.00")),other.userId)).getStatusCode().value());
        assertEquals(400,assertThrows(ResponseStatusException.class,()->baggageService.quote(
                new BaggageRequest(ticketId,"Cabin",new BigDecimal("0.00")),owner.userId)).getStatusCode().value());
        assertEquals(400,assertThrows(ResponseStatusException.class,()->baggageService.quote(
                new BaggageRequest(ticketId,"Cabin",new BigDecimal("10.01")),owner.userId)).getStatusCode().value());

        BookingPassengerId link=new BookingPassengerId(); link.booking=booking.bookingId(); link.passenger=booking.passengers().getFirst().passengerId();
        bookingPassengerRepository.deleteById(link);
        assertEquals(400,assertThrows(ResponseStatusException.class,()->baggageService.quote(
                new BaggageRequest(ticketId,"Cabin",new BigDecimal("1.00")),owner.userId)).getStatusCode().value());
    }

    @Test
    void baggageRejectsCancelledBookingsAndEnforcesTrackingTransitions() {
        AuthUser owner=createUser("baggage-status-owner@example.in");
        BookingDetailsResponse booking=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat,"baggage-status-passenger@example.in","Status"))),owner.userId);
        Long ticketId=booking.passengers().getFirst().ticketId();
        var record=baggageService.register(new BaggageRequest(ticketId,"Cabin",new BigDecimal("6.00")),owner.userId);
        var checked=baggageService.updateStatus(record.baggageId(),"CHECKED_IN","Bag accepted",owner.userId);
        assertEquals("CHECKED_IN",checked.baggageStatus());
        assertEquals(2,checked.history().size());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->baggageService.updateStatus(
                record.baggageId(),"DELIVERED",null,owner.userId)).getStatusCode().value());
        assertEquals("CHECKED_IN",baggageItemRepository.findByBaggage_BaggageId(record.baggageId()).getFirst().baggageItemStatus);

        BookingDetailsResponse second=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(secondSeat,"baggage-cancelled@example.in","Cancelled"))),owner.userId);
        bookingService.cancel(second.bookingId(),"Travel cancelled",owner.userId);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->baggageService.register(
                new BaggageRequest(second.passengers().getFirst().ticketId(),"Checked",new BigDecimal("5.00")),owner.userId)).getStatusCode().value());
    }

    @Test
    void customerBaggageRoutesAreOwnerScopedAndAdminRoutesRequireAdminRole() throws Exception {
        AuthUser owner=createUser("baggage-api-owner@example.in");
        BookingDetailsResponse booking=bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat,"baggage-api-passenger@example.in","Api"))),owner.userId);
        var created=baggageService.register(new BaggageRequest(booking.passengers().getFirst().ticketId(),"Cabin",new BigDecimal("5.00")),owner.userId);
        String ownerToken="Bearer "+jwtService.issue(new UserPrincipal(owner.userId,owner.fullName,owner.email,owner.role));
        mockMvc.perform(get("/api/baggage/mine").header("Authorization",ownerToken))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].baggageTag").value(created.baggageTag()));
        mockMvc.perform(get("/api/baggage/{id}/tracking",created.baggageId()).header("Authorization",customerToken()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/baggage").header("Authorization",customerToken())).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/baggage/summary").header("Authorization",adminToken()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.totalBaggage").value(1));
        mockMvc.perform(put("/api/admin/baggage/{id}/status",created.baggageId()).header("Authorization",customerToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CHECKED_IN\",\"note\":\"Accepted\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/baggage/{id}/status",created.baggageId()).header("Authorization",adminToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CHECKED_IN\",\"note\":\"Accepted\"}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.baggageStatus").value("CHECKED_IN"));
        mockMvc.perform(get("/api/baggage").header("Authorization",customerToken())).andExpect(status().isForbidden());
    }

    private AuthUser createUser(String email) {
        AuthUser user=new AuthUser(); user.fullName="Check In Customer"; user.email=email; user.phoneNumber="9876543210";
        user.passwordHash=passwordEncoder.encode("test-password-123"); user.role="CUSTOMER";
        return authUsers.saveAndFlush(user);
    }

    private String adminToken() { return "Bearer " + jwtService.issue(new UserPrincipal(1L, "Admin", "admin@test", "ADMIN")); }
    private String customerToken() { return "Bearer " + jwtService.issue(new UserPrincipal(999999L, "Customer", "customer@test", "CUSTOMER")); }
    private String customerToken(AuthUser user) {
        return "Bearer " + jwtService.issue(new UserPrincipal(user.userId, user.fullName, user.email, user.role));
    }

    private com.airline.entity.Passenger addDraftPassenger(Booking booking, String firstName, int sequence) {
        com.airline.entity.Passenger passenger = new com.airline.entity.Passenger();
        passenger.firstName = firstName;
        passenger.lastName = "Rao";
        passenger = passengerRepository.saveAndFlush(passenger);
        com.airline.entity.BookingPassenger link = new com.airline.entity.BookingPassenger();
        link.booking = booking;
        link.passenger = passenger;
        link.passengerSequence = sequence;
        link.passengerType = "Adult";
        bookingPassengerRepository.saveAndFlush(link);
        return passenger;
    }

    private String completionBody(Long flightId, Long passengerId, Long seatId) {
        return "{\"flightId\":" + flightId + ",\"passengers\":[{\"passengerId\":"
                + passengerId + ",\"seatId\":" + seatId + "}]}";
    }

    @Test
    void customerMineShowsOnlyThatCustomersAssignedDrafts() throws Exception {
        AuthUser owner = createUser("completion-owner@example.in");
        AuthUser other = createUser("completion-other@example.in");
        Booking ownDraft = bookingService.createPendingDraft(null, owner.userId);
        Booking otherDraft = bookingService.createPendingDraft(null, other.userId);
        addDraftPassenger(ownDraft, "Asha", 1);
        addDraftPassenger(otherDraft, "Neha", 1);

        mockMvc.perform(get("/api/bookings/mine").header("Authorization", customerToken(owner)))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].pnrCode").value(ownDraft.pnrCode))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].passengers[0].ticketId").doesNotExist())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(otherDraft.pnrCode))));
    }

    @Test
    void assignedCustomerCompletesExistingDraftAndCanThenPayOnce() throws Exception {
        AuthUser owner = createUser("complete-draft-owner@example.in");
        Booking draft = bookingService.createPendingDraft(null, owner.userId);
        com.airline.entity.Passenger passenger = addDraftPassenger(draft, "Asha", 1);

        mockMvc.perform(post("/api/payments/initiate")
                        .header("Authorization", customerToken(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":" + draft.bookingId + ",\"paymentMethod\":\"UPI\",\"simulatedOutcome\":\"SUCCESS\"}"))
                .andExpect(status().isBadRequest());

        String response = mockMvc.perform(post("/api/bookings/{bookingId}/complete", draft.bookingId)
                        .header("Authorization", customerToken(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(flight.flightId, passenger.passengerId, firstSeat.seatId)))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.bookingId").value(draft.bookingId))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.pnrCode").value(draft.pnrCode))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.bookingStatus").value("Confirmed"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.totalAmount").value(4250))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.flight.flightId").value(flight.flightId))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengers[0].passengerId").value(passenger.passengerId))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengers[0].seatNumber").value("1A"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengers[0].ticketNumber").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        assertEquals(1, ticketRepository.countByBooking_BookingId(draft.bookingId));
        assertEquals(draft.pnrCode, objectMapper.readTree(response).path("pnrCode").asText());
        assertEquals(1, bookingPassengerRepository.countByBooking_BookingId(draft.bookingId));

        mockMvc.perform(post("/api/payments/initiate")
                        .header("Authorization", customerToken(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":" + draft.bookingId + ",\"paymentMethod\":\"UPI\",\"simulatedOutcome\":\"SUCCESS\"}"))
                .andExpect(status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.amount").value(4250));
        mockMvc.perform(post("/api/bookings/{bookingId}/complete", draft.bookingId)
                        .header("Authorization", customerToken(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(flight.flightId, passenger.passengerId, secondSeat.seatId)))
                .andExpect(status().isConflict());
        assertEquals(1, ticketRepository.countByBooking_BookingId(draft.bookingId));
    }

    @Test
    void completionRejectsOtherOwnersInvalidPassengersFlightsAndSeats() throws Exception {
        AuthUser owner = createUser("completion-validation-owner@example.in");
        AuthUser stranger = createUser("completion-validation-stranger@example.in");
        Booking draft = bookingService.createPendingDraft(null, owner.userId);
        com.airline.entity.Passenger passenger = addDraftPassenger(draft, "Asha", 1);

        mockMvc.perform(post("/api/bookings/{bookingId}/complete", draft.bookingId)
                        .header("Authorization", customerToken(stranger)).contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(flight.flightId, passenger.passengerId, firstSeat.seatId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/bookings/{bookingId}/complete", draft.bookingId)
                        .header("Authorization", adminToken()).contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(flight.flightId, passenger.passengerId, firstSeat.seatId)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/bookings/{bookingId}/complete", draft.bookingId)
                        .header("Authorization", customerToken(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(999999L, passenger.passengerId, firstSeat.seatId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/bookings/{bookingId}/complete", draft.bookingId)
                        .header("Authorization", customerToken(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(flight.flightId, 999999L, firstSeat.seatId)))
                .andExpect(status().isBadRequest());

        Aircraft otherAircraft = new Aircraft();
        otherAircraft.registrationNumber = "VT-COMPLETE-FOREIGN";
        otherAircraft.aircraftModel = "Boeing 737";
        otherAircraft = aircraftRepository.saveAndFlush(otherAircraft);
        Seat foreignSeat = createSeat(otherAircraft, "1A");
        mockMvc.perform(post("/api/bookings/{bookingId}/complete", draft.bookingId)
                        .header("Authorization", customerToken(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(flight.flightId, passenger.passengerId, foreignSeat.seatId)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/bookings/{bookingId}/complete", draft.bookingId)
                        .header("Authorization", customerToken(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"flightId\":" + flight.flightId + ",\"passengers\":[]}"))
                .andExpect(status().isBadRequest());
        assertEquals("Pending", bookingRepository.findById(draft.bookingId).orElseThrow().bookingStatus);
        assertEquals(0, ticketRepository.countByBooking_BookingId(draft.bookingId));
    }

    @Test
    void completionRejectsUnavailableSeatsAndCancelledFlights() throws Exception {
        AuthUser owner = createUser("completion-unavailable-owner@example.in");
        Booking occupiedDraft = bookingService.createPendingDraft(null, owner.userId);
        com.airline.entity.Passenger occupiedPassenger = addDraftPassenger(occupiedDraft, "Asha", 1);
        bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat, "reserve-before-completion@example.in", "Ravi"))));
        mockMvc.perform(post("/api/bookings/{bookingId}/complete", occupiedDraft.bookingId)
                        .header("Authorization", customerToken(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(flight.flightId, occupiedPassenger.passengerId, firstSeat.seatId)))
                .andExpect(status().isConflict());
        assertEquals(0, ticketRepository.countByBooking_BookingId(occupiedDraft.bookingId));

        Booking cancelledFlightDraft = bookingService.createPendingDraft(null, owner.userId);
        com.airline.entity.Passenger cancelledPassenger = addDraftPassenger(cancelledFlightDraft, "Neha", 1);
        flight.flightStatus = "Cancelled";
        flightRepository.saveAndFlush(flight);
        mockMvc.perform(post("/api/bookings/{bookingId}/complete", cancelledFlightDraft.bookingId)
                        .header("Authorization", customerToken(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content(completionBody(flight.flightId, cancelledPassenger.passengerId, secondSeat.seatId)))
                .andExpect(status().isConflict());
    }

    @Test
    void adminBookingListReportsCompletionAndPaymentStates() throws Exception {
        AuthUser owner = createUser("admin-stage-owner@example.in");
        Booking waiting = bookingService.createPendingDraft(null, owner.userId);
        com.airline.entity.Passenger passenger = addDraftPassenger(waiting, "Asha", 1);

        mockMvc.perform(get("/api/bookings/admin").header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].completionState").value("Awaiting customer completion"));
        mockMvc.perform(get("/api/bookings/admin").header("Authorization", customerToken(owner)))
                .andExpect(status().isForbidden());

        bookingService.completeDraft(waiting.bookingId,
                new com.airline.dto.CompleteBookingRequest(flight.flightId,
                        List.of(new com.airline.dto.CompleteBookingRequest.PassengerSeatSelection(passenger.passengerId, firstSeat.seatId))),
                owner.userId);
        mockMvc.perform(get("/api/bookings/admin").header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].completionState").value("Completed · awaiting payment"));
        paymentService.initiate(new PaymentRequest(waiting.bookingId, "UPI", "SUCCESS"), owner.userId);
        mockMvc.perform(get("/api/bookings/admin").header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].completionState").value("Paid"));
    }

    @Test
    void concurrentDraftCompletionCannotReserveOneSeatTwice() throws Exception {
        AuthUser firstOwner = createUser("completion-race-1@example.in");
        AuthUser secondOwner = createUser("completion-race-2@example.in");
        Booking firstDraft = bookingService.createPendingDraft(null, firstOwner.userId);
        Booking secondDraft = bookingService.createPendingDraft(null, secondOwner.userId);
        com.airline.entity.Passenger firstPassenger = addDraftPassenger(firstDraft, "Ravi", 1);
        com.airline.entity.Passenger secondPassenger = addDraftPassenger(secondDraft, "Neha", 1);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = workers.submit(() -> tryCompleteDraft(ready, start, firstDraft, firstPassenger, firstOwner));
            Future<Boolean> second = workers.submit(() -> tryCompleteDraft(ready, start, secondDraft, secondPassenger, secondOwner));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, ticketRepository.countByFlight_FlightId(flight.flightId));
        } finally {
            workers.shutdownNow();
        }
    }

    private boolean tryCompleteDraft(CountDownLatch ready, CountDownLatch start, Booking draft,
            com.airline.entity.Passenger passenger, AuthUser owner) {
        ready.countDown();
        try {
            if (!start.await(5, TimeUnit.SECONDS)) return false;
            bookingService.completeDraft(draft.bookingId,
                    new com.airline.dto.CompleteBookingRequest(flight.flightId,
                            List.of(new com.airline.dto.CompleteBookingRequest.PassengerSeatSelection(passenger.passengerId, firstSeat.seatId))),
                    owner.userId);
            return true;
        } catch (Exception expectedForLoser) {
            return false;
        }
    }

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

    @Test
    void adminCustomerDirectoryReturnsOnlyCustomerSummaryFields() throws Exception {
        AuthUser customer = createUser("owner-directory-customer@example.in");
        AuthUser administrator = new AuthUser();
        administrator.fullName = "Directory Admin";
        administrator.email = "owner-directory-admin@example.in";
        administrator.phoneNumber = "9876543210";
        administrator.passwordHash = passwordEncoder.encode("test-password-123");
        administrator.role = "ADMIN";
        authUsers.saveAndFlush(administrator);

        mockMvc.perform(get("/api/admin/customers").header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[?(@.userId == " + customer.userId + ")]" ).isNotEmpty())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[?(@.userId == " + administrator.userId + ")]" ).isEmpty())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].fullName").value("Check In Customer"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].email").value("owner-directory-customer@example.in"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].phoneNumber").doesNotExist())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[0].role").doesNotExist());
        mockMvc.perform(get("/api/admin/customers").header("Authorization", customerToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreatePendingDraftWithOrWithoutARegisteredCustomerOwner() throws Exception {
        AuthUser customer = createUser("draft-owner@example.in");
        LocalDateTime requestedDate = LocalDateTime.of(2026, 12, 16, 9, 15);
        String assignedResponse = mockMvc.perform(post("/api/bookings/drafts")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingDate\":\"" + requestedDate + "\",\"ownerUserId\":" + customer.userId + "}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.bookingStatus").value("Pending"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.totalAmount").value(0))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser.userId").value(customer.userId))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser.fullName").value(customer.fullName))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser.email").value(customer.email))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser.passwordHash").doesNotExist())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser.phoneNumber").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        Booking assigned = bookingRepository.findById(objectMapper.readTree(assignedResponse).path("bookingId").asLong()).orElseThrow();
        assertEquals(requestedDate, assigned.bookingDate);
        assertEquals(customer.userId, assigned.ownerUser.userId);

        String unassignedResponse = mockMvc.perform(post("/api/bookings/drafts")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.bookingStatus").value("Pending"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        Booking unassigned = bookingRepository.findById(objectMapper.readTree(unassignedResponse).path("bookingId").asLong()).orElseThrow();
        assertEquals(null, unassigned.ownerUser);
    }

    @Test
    void adminCanAssignChangeAndClearOwnerOnAnEligiblePendingDraft() throws Exception {
        AuthUser firstCustomer = createUser("first-draft-owner@example.in");
        AuthUser secondCustomer = createUser("second-draft-owner@example.in");
        Booking draft = bookingService.createPendingDraft(null);

        mockMvc.perform(put("/api/bookings/{bookingId}/owner", draft.bookingId)
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":" + firstCustomer.userId + "}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser.userId").value(firstCustomer.userId));
        mockMvc.perform(put("/api/bookings/{bookingId}/owner", draft.bookingId)
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":" + secondCustomer.userId + "}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser.fullName").value(secondCustomer.fullName));
        mockMvc.perform(put("/api/bookings/{bookingId}/owner", draft.bookingId)
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":null}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.ownerUser").doesNotExist());
        assertEquals(null, bookingRepository.findById(draft.bookingId).orElseThrow().ownerUser);
    }

    @Test
    void ownerAssignmentRejectsInvalidAccountsBookingsAndNonAdminCallers() throws Exception {
        Booking draft = bookingService.createPendingDraft(null);
        AuthUser administrator = new AuthUser();
        administrator.fullName = "Owner Test Admin";
        administrator.email = "owner-reject-admin@example.in";
        administrator.phoneNumber = "9876543210";
        administrator.passwordHash = passwordEncoder.encode("test-password-123");
        administrator.role = "ADMIN";
        administrator = authUsers.saveAndFlush(administrator);

        mockMvc.perform(put("/api/bookings/{bookingId}/owner", draft.bookingId)
                        .header("Authorization", adminToken()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":999999}"))
                .andExpect(status().isNotFound())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Customer account not found")));
        mockMvc.perform(put("/api/bookings/{bookingId}/owner", draft.bookingId)
                        .header("Authorization", adminToken()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":" + administrator.userId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").value(org.hamcrest.Matchers.containsString("CUSTOMER accounts")));
        mockMvc.perform(put("/api/bookings/{bookingId}/owner", 999999L)
                        .header("Authorization", adminToken()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":null}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/bookings/{bookingId}/owner", draft.bookingId)
                        .header("Authorization", customerToken()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":null}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerAssignmentRejectsConfirmedBookingsAndOperationalDependencies() throws Exception {
        AuthUser customer = createUser("operational-owner@example.in");
        BookingDetailsResponse confirmed = bookingService.confirm(new BookingRequest(flight.flightId,
                List.of(traveler(firstSeat, "operational-confirmed@example.in", "Confirmed"))));
        mockMvc.perform(put("/api/bookings/{bookingId}/owner", confirmed.bookingId())
                        .header("Authorization", adminToken()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":" + customer.userId + "}"))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Only Pending draft")));

        Booking ticketDraft = bookingService.createPendingDraft(null);
        Ticket ticket = createOperationalTicket(ticketDraft, "OWNER-GUARD-TICKET");
        assertOwnerAssignmentConflict(ticketDraft, customer, "generated tickets");

        Booking checkInDraft = bookingService.createPendingDraft(null);
        Ticket checkInTicket = createOperationalTicket(checkInDraft, "OWNER-GUARD-CHECKIN");
        CheckIn checkIn = new CheckIn();
        checkIn.ticket = checkInTicket;
        checkIn.checkinDatetime = LocalDateTime.now();
        checkIn.checkinMethod = "Web";
        checkIn.checkinStatus = "Completed";
        checkInRepository.saveAndFlush(checkIn);
        assertOwnerAssignmentConflict(checkInDraft, customer, "check-in records");

        Booking boardingDraft = bookingService.createPendingDraft(null);
        Ticket boardingTicket = createOperationalTicket(boardingDraft, "OWNER-GUARD-BOARDING");
        CheckIn boardingCheckIn = new CheckIn();
        boardingCheckIn.ticket = boardingTicket;
        boardingCheckIn.checkinDatetime = LocalDateTime.now();
        boardingCheckIn.checkinMethod = "Web";
        boardingCheckIn.checkinStatus = "Completed";
        boardingCheckIn = checkInRepository.saveAndFlush(boardingCheckIn);
        BoardingPass boardingPass = new BoardingPass();
        boardingPass.boardingPassNumber = "OWNER-GUARD-PASS";
        boardingPass.checkIn = boardingCheckIn;
        boardingPass.ticket = boardingTicket;
        boardingPass.issuedAt = LocalDateTime.now();
        boardingPassRepository.saveAndFlush(boardingPass);
        assertOwnerAssignmentConflict(boardingDraft, customer, "boarding passes");

        Booking paymentDraft = bookingService.createPendingDraft(null);
        Payment payment = new Payment();
        payment.booking = paymentDraft;
        payment.paymentAmount = BigDecimal.TEN;
        payment.paymentMethod = "UPI";
        payment.paymentStatus = "SUCCESS";
        payment.paymentDate = LocalDateTime.now();
        payment.transactionReference = "OWNER-GUARD-PAYMENT";
        paymentRepository.saveAndFlush(payment);
        assertOwnerAssignmentConflict(paymentDraft, customer, "payment attempts");

        Booking refundDraft = bookingService.createPendingDraft(null);
        CancellationRefund refund = new CancellationRefund();
        refund.booking = refundDraft;
        refund.cancellationDate = LocalDateTime.now();
        refund.cancellationReason = "Processed cancellation";
        refund.refundAmount = BigDecimal.ZERO;
        refund.refundStatus = "Completed";
        cancellationRepository.saveAndFlush(refund);
        assertOwnerAssignmentConflict(refundDraft, customer, "cancellation or refund processing");
    }

    @Test
    void customerConfirmationStillAssignsTheAuthenticatedCustomerAsOwner() throws Exception {
        AuthUser customer = createUser("automatic-booking-owner@example.in");
        String customerJwt = "Bearer " + jwtService.issue(new UserPrincipal(
                customer.userId, customer.fullName, customer.email, customer.role));
        String response = mockMvc.perform(post("/api/bookings/confirm")
                        .header("Authorization", customerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId":%d,"passengers":[{"seatId":%d,"firstName":"Asha","lastName":"Rao","dateOfBirth":"1994-05-20","email":"automatic-owner-passenger@example.in","phoneNumber":"+919876543210","passengerType":"Adult"}]}
                                """.formatted(flight.flightId, firstSeat.seatId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long bookingId = objectMapper.readTree(response).path("bookingId").asLong();
        assertEquals(customer.userId, bookingRepository.findById(bookingId).orElseThrow().ownerUser.userId);
        mockMvc.perform(post("/api/bookings/confirm")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flightId":%d,"passengers":[{"seatId":%d,"firstName":"Admin","lastName":"Attempt","dateOfBirth":"1994-05-20","email":"admin-confirm-attempt@example.in","phoneNumber":"+919876543210","passengerType":"Adult"}]}
                                """.formatted(flight.flightId, secondSeat.seatId)))
                .andExpect(status().isForbidden());
    }

    private Ticket createOperationalTicket(Booking booking, String ticketNumber) {
        com.airline.entity.Passenger passenger = new com.airline.entity.Passenger();
        passenger.firstName = "Operational";
        passenger.lastName = ticketNumber;
        passenger = passengerRepository.saveAndFlush(passenger);
        Ticket ticket = new Ticket();
        ticket.booking = booking;
        ticket.passenger = passenger;
        ticket.flight = flight;
        ticket.ticketNumber = ticketNumber;
        ticket.issueDate = LocalDateTime.now();
        ticket.ticketStatus = "Issued";
        ticket.fareAmount = flight.baseFare;
        return ticketRepository.saveAndFlush(ticket);
    }

    private void assertOwnerAssignmentConflict(Booking booking, AuthUser customer, String message) throws Exception {
        mockMvc.perform(put("/api/bookings/{bookingId}/owner", booking.bookingId)
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerUserId\":" + customer.userId + "}"))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString(message)));
    }

    @Test
    void adminCanCreateOnlyAWorkflowManagedBookingDraft() throws Exception {
        LocalDateTime requestedDate = LocalDateTime.of(2026, 12, 15, 11, 30);
        String response = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "bookingDate", requestedDate.toString(),
                                "pnrCode", "ADMIN-CHOSEN-PNR",
                                "bookingStatus", "Confirmed",
                                "totalAmount", 1))))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.bookingId").isNumber())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.pnrCode").value(org.hamcrest.Matchers.not("ADMIN-CHOSEN-PNR")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.bookingStatus").value("Pending"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.totalAmount").value(0))
                .andReturn().getResponse().getContentAsString();

        long createdId = objectMapper.readTree(response).get("bookingId").asLong();
        Booking created = bookingRepository.findById(createdId).orElseThrow();
        assertEquals(requestedDate, created.bookingDate);
        assertNotNull(created.pnrCode);
        assertTrue(created.ownerUser == null);
    }

    @Test
    void adminCanCreateAndEditBookingPassengerCompositeLinksWithValidation() throws Exception {
        Booking draft = bookingService.createPendingDraft(null);
        com.airline.entity.Passenger passenger = new com.airline.entity.Passenger();
        passenger.firstName = "Asha";
        passenger.lastName = "Rao";
        passenger = passengerRepository.saveAndFlush(passenger);

        String createBody = objectMapper.writeValueAsString(java.util.Map.of(
                "bookingId", draft.bookingId,
                "passengerId", passenger.passengerId,
                "passengerSequence", 1,
                "passengerType", "Adult",
                "specialRequest", "Window seat"));
        mockMvc.perform(post("/api/booking-passengers")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.booking.bookingId").value(draft.bookingId))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passenger.passengerId").value(passenger.passengerId))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengerSequence").value(1));

        mockMvc.perform(post("/api/booking-passengers")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("already associated")));

        mockMvc.perform(put("/api/booking-passengers/{bookingId}/{passengerId}", draft.bookingId, passenger.passengerId)
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"passengerSequence\":2,\"passengerType\":\"Child\",\"specialRequest\":\"Vegetarian meal\"}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengerSequence").value(2))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.passengerType").value("Child"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.specialRequest").value("Vegetarian meal"));

        mockMvc.perform(put("/api/booking-passengers/{bookingId}/{passengerId}", draft.bookingId, passenger.passengerId)
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":999,\"passengerSequence\":3,\"passengerType\":\"Adult\"}"))
                .andExpect(status().isBadRequest());

        com.airline.entity.Passenger secondPassenger = new com.airline.entity.Passenger();
        secondPassenger.firstName = "Rohan";
        secondPassenger.lastName = "Iyer";
        secondPassenger = passengerRepository.saveAndFlush(secondPassenger);
        mockMvc.perform(post("/api/booking-passengers")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "bookingId", draft.bookingId,
                                "passengerId", secondPassenger.passengerId,
                                "passengerSequence", 2,
                                "passengerType", "Adult"))))
                .andExpect(status().isConflict())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("sequence 2 is already used")));

        mockMvc.perform(post("/api/booking-passengers")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":" + draft.bookingId + ",\"passengerId\":999999,\"passengerSequence\":3,\"passengerType\":\"Adult\"}"))
                .andExpect(status().isNotFound())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value(org.hamcrest.Matchers.containsString("Passenger not found")));

        mockMvc.perform(post("/api/booking-passengers")
                        .header("Authorization", customerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isForbidden());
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
