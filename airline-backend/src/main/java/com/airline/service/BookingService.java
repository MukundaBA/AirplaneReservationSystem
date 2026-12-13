package com.airline.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.airline.dto.BookingDetailsResponse;
import com.airline.dto.BookingRequest;
import com.airline.dto.SeatAvailabilityResponse;
import com.airline.dto.TravelerRequest;
import com.airline.entity.Booking;
import com.airline.entity.AuthUser;
import com.airline.entity.BookingPassenger;
import com.airline.entity.BookingPassengerId;
import com.airline.entity.CancellationRefund;
import com.airline.entity.CheckIn;
import com.airline.entity.Aircraft;
import com.airline.entity.Airport;
import com.airline.entity.Flight;
import com.airline.entity.Passenger;
import com.airline.entity.Seat;
import com.airline.entity.Ticket;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.CheckInRepository;
import com.airline.repository.FlightRepository;
import com.airline.repository.PassengerRepository;
import com.airline.repository.SeatRepository;
import com.airline.repository.TicketRepository;
import com.airline.repository.AuthUserRepository;

@Service
public class BookingService {

    private static final String CANCELLED = "Cancelled";
    private static final String CONFIRMED = "Confirmed";
    private static final String ISSUED = "Issued";
    private static final String PNR_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final SeatRepository seatRepository;
    private final BookingPassengerRepository bookingPassengerRepository;
    private final TicketRepository ticketRepository;
    private final CancellationRefundRepository cancellationRepository;
    private final CheckInRepository checkInRepository;
    private final PaymentService paymentService;
    private final AuthUserRepository userRepository;

    public BookingService(
            BookingRepository bookingRepository,
            FlightRepository flightRepository,
            PassengerRepository passengerRepository,
            SeatRepository seatRepository,
            BookingPassengerRepository bookingPassengerRepository,
            TicketRepository ticketRepository,
            CancellationRefundRepository cancellationRepository,
            CheckInRepository checkInRepository,
            PaymentService paymentService,
            AuthUserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.flightRepository = flightRepository;
        this.passengerRepository = passengerRepository;
        this.seatRepository = seatRepository;
        this.bookingPassengerRepository = bookingPassengerRepository;
        this.ticketRepository = ticketRepository;
        this.cancellationRepository = cancellationRepository;
        this.checkInRepository = checkInRepository;
        this.paymentService = paymentService;
        this.userRepository = userRepository;
    }

    @Transactional
    public BookingDetailsResponse confirm(BookingRequest request) {
        return confirm(request, null);
    }

    @Transactional
    public BookingDetailsResponse confirm(BookingRequest request, Long ownerUserId) {
        Flight flight = flightRepository.findById(request.flightId())
                .orElseThrow(() -> notFound("Flight not found: " + request.flightId()));
        validateBookableFlight(flight);
        BigDecimal fare = flight.baseFare;
        if (fare == null || fare.signum() <= 0) {
            throw badRequest("This flight has no valid stored base fare and cannot be booked yet.");
        }

        List<Long> requestedSeatIds = request.passengers().stream()
                .map(TravelerRequest::seatId)
                .toList();
        if (new HashSet<>(requestedSeatIds).size() != requestedSeatIds.size()) {
            throw badRequest("Each traveler must have a different seat.");
        }

        Map<Long, Seat> lockedSeats = lockSeats(requestedSeatIds);
        for (TravelerRequest traveler : request.passengers()) {
            Seat seat = lockedSeats.get(traveler.seatId());
            if (!sameId(seat.aircraft, flight.aircraft)) {
                throw badRequest("Seat " + seat.seatNumber + " does not belong to the aircraft assigned to this flight.");
            }
            releaseLegacyCancelledTicket(flight, seat);
        }

        List<Passenger> passengers = new ArrayList<>();
        Set<Long> passengerIds = new HashSet<>();
        for (TravelerRequest traveler : request.passengers()) {
            Passenger passenger = findOrCreatePassenger(traveler);
            if (!passengerIds.add(passenger.passengerId)) {
                throw badRequest("The same passenger cannot be added more than once to one booking.");
            }
            passengers.add(passenger);
        }

        LocalDateTime now = LocalDateTime.now();
        Booking booking = new Booking();
        booking.pnrCode = generateUniquePnr();
        booking.bookingDate = now;
        booking.bookingStatus = CONFIRMED;
        if (ownerUserId != null) booking.ownerUser = userRepository.findById(ownerUserId)
                .orElseThrow(() -> notFound("Authenticated account was not found."));
        booking.totalAmount = fare.multiply(BigDecimal.valueOf(passengers.size()))
                .setScale(2, RoundingMode.HALF_UP);
        booking = bookingRepository.saveAndFlush(booking);

        List<Ticket> tickets = new ArrayList<>();
        for (int index = 0; index < request.passengers().size(); index++) {
            TravelerRequest traveler = request.passengers().get(index);
            Passenger passenger = passengers.get(index);
            Seat seat = lockedSeats.get(traveler.seatId());

            BookingPassenger link = new BookingPassenger();
            link.booking = booking;
            link.passenger = passenger;
            link.passengerSequence = index + 1;
            link.passengerType = traveler.passengerType();
            bookingPassengerRepository.save(link);

            Ticket ticket = new Ticket();
            ticket.booking = booking;
            ticket.passenger = passenger;
            ticket.flight = flight;
            ticket.seat = seat;
            ticket.seatNumberSnapshot = seat.seatNumber;
            ticket.ticketNumber = "AV-" + booking.pnrCode + "-" + (index + 1);
            ticket.issueDate = now;
            ticket.ticketStatus = ISSUED;
            ticket.fareAmount = fare;
            tickets.add(ticketRepository.save(ticket));
        }
        ticketRepository.flush();
        return toResponse(booking, tickets, flight);
    }

    @Transactional(readOnly = true)
    public List<SeatAvailabilityResponse> getSeatAvailability(Long flightId) {
        Flight flight = flightRepository.findById(flightId)
                .orElseThrow(() -> notFound("Flight not found: " + flightId));
        Set<Long> occupiedSeatIds = new HashSet<>();
        for (Ticket ticket : ticketRepository.findByFlight_FlightIdAndSeatIsNotNull(flightId)) {
            if (ticket.seat != null && !CANCELLED.equalsIgnoreCase(ticket.ticketStatus)) {
                occupiedSeatIds.add(ticket.seat.seatId);
            }
        }
        return seatRepository.findByAircraft_AircraftIdOrderBySeatNumberAsc(flight.aircraft.aircraftId)
                .stream()
                .map(seat -> new SeatAvailabilityResponse(
                        seat.seatId,
                        seat.aircraft.aircraftId,
                        seat.seatNumber,
                        seat.seatClass,
                        seat.seatType,
                        !occupiedSeatIds.contains(seat.seatId)))
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingDetailsResponse lookupByPnr(String pnrCode) {
        return lookupByPnr(pnrCode, null);
    }

    @Transactional(readOnly = true)
    public BookingDetailsResponse lookupByPnr(String pnrCode, Long ownerUserId) {
        if (pnrCode == null || pnrCode.isBlank()) {
            throw badRequest("Enter a booking reference.");
        }
        Booking booking = bookingRepository.findByPnrCodeIgnoreCase(pnrCode.trim())
                .orElseThrow(() -> notFound("No booking was found for that reference."));
        if (ownerUserId != null && (booking.ownerUser == null || !ownerUserId.equals(booking.ownerUser.userId)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No booking was found for that reference.");
        return details(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingDetailsResponse> listOwned(Long userId) {
        return bookingRepository.findByOwnerUser_UserIdOrderByBookingDateDesc(userId).stream().map(this::details).toList();
    }

    @Transactional
    public BookingDetailsResponse cancel(Long bookingId, String reason) {
        return cancel(bookingId, reason, null);
    }

    @Transactional
    public BookingDetailsResponse cancel(Long bookingId, String reason, Long ownerUserId) {
        if (reason == null || reason.isBlank()) {
            throw badRequest("A cancellation reason is required.");
        }
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> notFound("Booking not found: " + bookingId));
        if (ownerUserId != null && (booking.ownerUser == null || !ownerUserId.equals(booking.ownerUser.userId)))
            throw notFound("Booking not found.");
        if (CANCELLED.equalsIgnoreCase(booking.bookingStatus)) {
            throw conflict("This booking has already been cancelled.");
        }
        if (!CONFIRMED.equalsIgnoreCase(booking.bookingStatus)
                && !"Pending".equalsIgnoreCase(booking.bookingStatus)) {
            throw conflict("Only pending or confirmed bookings can be cancelled.");
        }
        if (cancellationRepository.existsByBooking_BookingId(bookingId)) {
            throw conflict("A cancellation record already exists for this booking.");
        }

        List<Ticket> ticketSnapshot = ticketRepository.findByBooking_BookingId(bookingId);
        for (Ticket ticket : ticketSnapshot) {
            if (ticket.flight != null && ticket.flight.departureDatetime != null
                    && !ticket.flight.departureDatetime.isAfter(LocalDateTime.now())) {
                throw conflict("A booking cannot be cancelled after its flight has departed.");
            }
        }
        List<Long> reservedSeatIds = ticketSnapshot.stream()
                .filter(ticket -> ticket.seat != null)
                .map(ticket -> ticket.seat.seatId)
                .distinct()
                .sorted()
                .toList();
        for (Long seatId : reservedSeatIds) {
            seatRepository.findByIdForUpdate(seatId)
                    .orElseThrow(() -> notFound("Assigned seat not found: " + seatId));
        }
        List<Ticket> tickets = ticketRepository.findByBookingIdForUpdate(bookingId);

        for (Ticket ticket : tickets) {
            if (ticket.seat != null) {
                if (ticket.seatNumberSnapshot == null || ticket.seatNumberSnapshot.isBlank()) {
                    ticket.seatNumberSnapshot = ticket.seat.seatNumber;
                }
                ticket.seat = null;
            }
            ticket.ticketStatus = CANCELLED;
        }
        ticketRepository.saveAll(tickets);
        booking.bookingStatus = CANCELLED;
        bookingRepository.save(booking);

        CancellationRefund cancellation = new CancellationRefund();
        cancellation.booking = booking;
        cancellation.cancellationDate = LocalDateTime.now();
        cancellation.cancellationReason = reason.trim();
        cancellation.refundAmount = null;
        cancellation.refundStatus = "No successful payment";
        paymentService.refundOnCancellation(booking, cancellation);
        if (!cancellationRepository.existsByBooking_BookingId(bookingId)) cancellationRepository.save(cancellation);
        ticketRepository.flush();
        return details(booking);
    }

    /** Used by the legacy CRUD endpoint; the supplied PNR/status/amount are ignored. */
    @Transactional
    public Booking createPendingDraft() {
        Booking booking = new Booking();
        booking.pnrCode = generateUniquePnr();
        booking.bookingDate = LocalDateTime.now();
        booking.bookingStatus = "Pending";
        booking.totalAmount = BigDecimal.ZERO.setScale(2);
        return bookingRepository.saveAndFlush(booking);
    }

    @Transactional
    public Booking updateDraft(Long bookingId, Booking update) {
        Booking stored = bookingRepository.findById(bookingId)
                .orElseThrow(() -> notFound("Booking not found: " + bookingId));
        boolean changedAmount = update.totalAmount != null
                && (stored.totalAmount == null || stored.totalAmount.compareTo(update.totalAmount) != 0);
        if (!java.util.Objects.equals(stored.bookingStatus, update.bookingStatus) || changedAmount) {
            throw conflict("Booking status and amount are managed by the reservation workflow.");
        }
        stored.bookingDate = update.bookingDate;
        return bookingRepository.save(stored);
    }

    @Transactional
    public void deleteDraft(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> notFound("Booking not found: " + bookingId));
        if (bookingPassengerRepository.existsByBooking_BookingId(bookingId)
                || !ticketRepository.findByBooking_BookingId(bookingId).isEmpty()
                || cancellationRepository.existsByBooking_BookingId(bookingId)) {
            throw conflict("Bookings with passenger, ticket, or cancellation history cannot be deleted. Cancel the booking instead.");
        }
        bookingRepository.delete(booking);
    }

    @Transactional
    public Ticket createTicket(Ticket request) {
        if (request.booking == null || request.booking.bookingId == null
                || request.passenger == null || request.passenger.passengerId == null
                || request.flight == null || request.flight.flightId == null
                || request.seat == null || request.seat.seatId == null) {
            throw badRequest("A ticket requires an existing booking, linked passenger, flight, and seat.");
        }
        Booking booking = bookingRepository.findByIdForUpdate(request.booking.bookingId)
                .orElseThrow(() -> notFound("Booking not found: " + request.booking.bookingId));
        if (!CONFIRMED.equalsIgnoreCase(booking.bookingStatus)) {
            throw conflict("Tickets can only be issued for confirmed bookings.");
        }
        Passenger passenger = passengerRepository.findById(request.passenger.passengerId)
                .orElseThrow(() -> notFound("Passenger not found: " + request.passenger.passengerId));
        BookingPassengerId linkId = new BookingPassengerId();
        linkId.booking = booking.bookingId;
        linkId.passenger = passenger.passengerId;
        if (!bookingPassengerRepository.existsById(linkId)) {
            throw badRequest("The passenger must be linked to the booking before a ticket is issued.");
        }
        if (ticketRepository.existsByBooking_BookingIdAndPassenger_PassengerId(booking.bookingId, passenger.passengerId)) {
            throw conflict("This passenger already has a ticket in the booking.");
        }
        Flight flight = flightRepository.findById(request.flight.flightId)
                .orElseThrow(() -> notFound("Flight not found: " + request.flight.flightId));
        validateBookableFlight(flight);
        if (flight.baseFare == null || flight.baseFare.signum() <= 0) {
            throw badRequest("This flight has no valid stored base fare and cannot issue a ticket.");
        }

        Seat seat = seatRepository.findByIdForUpdate(request.seat.seatId)
                .orElseThrow(() -> notFound("Seat not found: " + request.seat.seatId));
        if (!sameId(seat.aircraft, flight.aircraft)) {
            throw badRequest("The selected seat does not belong to the aircraft assigned to this flight.");
        }
        releaseLegacyCancelledTicket(flight, seat);

        Ticket ticket = new Ticket();
        ticket.booking = booking;
        ticket.passenger = passenger;
        ticket.flight = flight;
        ticket.seat = seat;
        ticket.seatNumberSnapshot = seat.seatNumber;
        ticket.ticketNumber = generateTicketNumber(booking.pnrCode);
        ticket.issueDate = LocalDateTime.now();
        ticket.ticketStatus = ISSUED;
        ticket.fareAmount = flight.baseFare;
        ticket = ticketRepository.saveAndFlush(ticket);

        BigDecimal existingTotal = ticketRepository.findByBooking_BookingId(booking.bookingId).stream()
                .filter(item -> !CANCELLED.equalsIgnoreCase(item.ticketStatus))
                .map(item -> item.fareAmount == null ? BigDecimal.ZERO : item.fareAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        booking.totalAmount = existingTotal;
        bookingRepository.save(booking);
        return ticket;
    }

    @Transactional
    public Ticket updateTicket(Long ticketId, Ticket update) {
        Ticket stored = ticketRepository.findByIdForUpdate(ticketId)
                .orElseThrow(() -> notFound("Ticket not found: " + ticketId));
        if (update.ticketStatus != null && CANCELLED.equalsIgnoreCase(update.ticketStatus)
                && !CANCELLED.equalsIgnoreCase(stored.ticketStatus)) {
            throw conflict("Cancel the booking through its cancellation endpoint to release the seat and retain history.");
        }
        if (CANCELLED.equalsIgnoreCase(stored.ticketStatus)
                && update.ticketStatus != null && !CANCELLED.equalsIgnoreCase(update.ticketStatus)) {
            throw conflict("A cancelled ticket cannot be reactivated. Create a new booking.");
        }
        if (update.ticketStatus != null && !update.ticketStatus.equalsIgnoreCase(stored.ticketStatus)) {
            boolean validProgression = ("Issued".equalsIgnoreCase(stored.ticketStatus)
                    && ("Confirmed".equalsIgnoreCase(update.ticketStatus) || "Used".equalsIgnoreCase(update.ticketStatus)))
                    || ("Confirmed".equalsIgnoreCase(stored.ticketStatus) && "Used".equalsIgnoreCase(update.ticketStatus));
            if (!validProgression) throw badRequest("Ticket status can only progress from Issued to Confirmed to Used.");
            stored.ticketStatus = update.ticketStatus;
        }
        if (update.issueDate != null) stored.issueDate = update.issueDate;
        return ticketRepository.save(stored);
    }

    @Transactional
    public void deleteTicket(Long ticketId) {
        if (!ticketRepository.existsById(ticketId)) {
            throw notFound("Ticket not found: " + ticketId);
        }
        throw conflict("Ticket history cannot be deleted. Cancel the booking to release its seat.");
    }

    @Transactional
    public CheckIn createCheckIn(CheckIn request) {
        if (request.ticket == null || request.ticket.ticketId == null) {
            throw badRequest("A check-in requires an existing ticket.");
        }
        Ticket ticket = ticketRepository.findByIdForUpdate(request.ticket.ticketId)
                .orElseThrow(() -> notFound("Ticket not found: " + request.ticket.ticketId));
        if (CANCELLED.equalsIgnoreCase(ticket.ticketStatus) || ticket.seat == null) {
            throw conflict("A cancelled ticket no longer holds a seat and cannot be checked in.");
        }
        if (ticket.flight == null || ticket.flight.departureDatetime == null
                || !ticket.flight.departureDatetime.isAfter(LocalDateTime.now())) {
            throw conflict("Check-in is unavailable after the flight has departed.");
        }
        if (checkInRepository.existsByTicket_TicketId(ticket.ticketId)) {
            throw conflict("A check-in record already exists for this ticket.");
        }
        request.ticket = ticket;
        return checkInRepository.saveAndFlush(request);
    }

    private Map<Long, Seat> lockSeats(List<Long> seatIds) {
        Map<Long, Seat> locked = new HashMap<>();
        for (Long seatId : seatIds.stream().distinct().sorted().toList()) {
            Seat seat = seatRepository.findByIdForUpdate(seatId)
                    .orElseThrow(() -> notFound("Seat not found: " + seatId));
            locked.put(seatId, seat);
        }
        return locked;
    }

    private void releaseLegacyCancelledTicket(Flight flight, Seat seat) {
        Optional<Ticket> existing = ticketRepository.findByFlightAndSeatForUpdate(flight.flightId, seat.seatId);
        if (existing.isEmpty()) return;
        Ticket ticket = existing.get();
        if (!CANCELLED.equalsIgnoreCase(ticket.ticketStatus)) {
            throw conflict("Seat " + seat.seatNumber + " has just been reserved. Choose another seat.");
        }
        if (ticket.seatNumberSnapshot == null || ticket.seatNumberSnapshot.isBlank()) {
            ticket.seatNumberSnapshot = seat.seatNumber;
        }
        ticket.seat = null;
        ticketRepository.saveAndFlush(ticket);
    }

    private Passenger findOrCreatePassenger(TravelerRequest request) {
        String passport = normalize(request.passportNumber());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Optional<Passenger> byPassport = passport == null
                ? Optional.empty()
                : passengerRepository.findFirstByPassportNumberIgnoreCase(passport);
        Optional<Passenger> byEmail = passengerRepository.findAllByEmailAddressIgnoreCase(email).stream()
                .filter(passenger -> passenger.firstName != null
                        && passenger.firstName.equalsIgnoreCase(request.firstName().trim()))
                .filter(passenger -> passenger.lastName != null
                        && passenger.lastName.equalsIgnoreCase(request.lastName().trim()))
                .filter(passenger -> request.dateOfBirth().equals(passenger.dateOfBirth))
                .filter(passenger -> passport == null || passenger.passportNumber == null
                        || passenger.passportNumber.equalsIgnoreCase(passport))
                .findFirst();
        Optional<Passenger> existing = byPassport.isPresent() ? byPassport : byEmail;
        if (existing.isPresent()) return existing.get();

        Passenger passenger = new Passenger();
        passenger.firstName = request.firstName().trim();
        passenger.middleName = normalize(request.middleName());
        passenger.lastName = request.lastName().trim();
        passenger.dateOfBirth = request.dateOfBirth();
        passenger.gender = normalize(request.gender());
        passenger.country = "India";
        passenger.passportNumber = passport;
        passenger.emailAddresses.add(email);
        passenger.phoneNumbers.add(request.phoneNumber().trim());
        return passengerRepository.saveAndFlush(passenger);
    }

    private String generateUniquePnr() {
        for (int attempt = 0; attempt < 50; attempt++) {
            StringBuilder value = new StringBuilder("AV");
            for (int index = 0; index < 9; index++) {
                value.append(PNR_ALPHABET.charAt(RANDOM.nextInt(PNR_ALPHABET.length())));
            }
            String candidate = value.toString();
            if (!bookingRepository.existsByPnrCode(candidate)) return candidate;
        }
        throw new IllegalStateException("A unique booking reference could not be generated.");
    }

    private String generateTicketNumber(String pnr) {
        for (int attempt = 0; attempt < 50; attempt++) {
            StringBuilder value = new StringBuilder("AV-").append(pnr).append("-");
            for (int index = 0; index < 6; index++) {
                value.append(PNR_ALPHABET.charAt(RANDOM.nextInt(PNR_ALPHABET.length())));
            }
            String candidate = value.toString();
            if (!ticketRepository.existsByTicketNumber(candidate)) return candidate;
        }
        throw new IllegalStateException("A unique ticket number could not be generated.");
    }

    private BookingDetailsResponse details(Booking booking) {
        List<BookingPassenger> links = bookingPassengerRepository
                .findByBooking_BookingIdOrderByPassengerSequenceAsc(booking.bookingId);
        List<Ticket> tickets = ticketRepository.findByBooking_BookingId(booking.bookingId);
        Flight flight = tickets.stream().map(ticket -> ticket.flight).filter(java.util.Objects::nonNull)
                .findFirst().orElse(null);
        return toResponse(booking, tickets, flight);
    }

    private BookingDetailsResponse toResponse(
            Booking booking,
            List<Ticket> tickets,
            Flight flight) {
        BookingDetailsResponse.FlightDetails flightDetails = flight == null ? null
                : new BookingDetailsResponse.FlightDetails(
                        flight.flightId,
                        flight.flightNumber,
                        flight.departureAirport == null ? null : flight.departureAirport.airportCode,
                        flight.departureAirport == null ? null : flight.departureAirport.city,
                        flight.arrivalAirport == null ? null : flight.arrivalAirport.airportCode,
                        flight.arrivalAirport == null ? null : flight.arrivalAirport.city,
                        flight.departureDatetime,
                        flight.arrivalDatetime,
                        flight.baseFare);

        Map<Long, Ticket> ticketByPassenger = new HashMap<>();
        tickets.stream().sorted(Comparator.comparing(ticket -> ticket.ticketId))
                .forEach(ticket -> ticketByPassenger.putIfAbsent(ticket.passenger.passengerId, ticket));
        List<BookingDetailsResponse.TravelerTicketDetails> travelerDetails = new ArrayList<>();
        List<BookingPassenger> links = bookingPassengerRepository
                .findByBooking_BookingIdOrderByPassengerSequenceAsc(booking.bookingId);
        for (BookingPassenger link : links) {
            Passenger passenger = link.passenger;
            Ticket ticket = ticketByPassenger.get(passenger.passengerId);
            travelerDetails.add(new BookingDetailsResponse.TravelerTicketDetails(
                    passenger.passengerId,
                    passenger.firstName,
                    passenger.middleName,
                    passenger.lastName,
                    link.passengerType,
                    ticket == null ? null : ticket.ticketId,
                    ticket == null ? null : ticket.ticketNumber,
                    ticket == null ? null : ticket.ticketStatus,
                    ticket == null ? null : (ticket.seat == null ? ticket.seatNumberSnapshot : ticket.seat.seatNumber),
                    ticket == null ? null : ticket.fareAmount));
        }
        return new BookingDetailsResponse(
                booking.bookingId,
                booking.pnrCode,
                booking.bookingDate,
                booking.bookingStatus,
                booking.totalAmount,
                flightDetails,
                List.copyOf(travelerDetails));
    }

    private void validateBookableFlight(Flight flight) {
        if (flight.aircraft == null || flight.departureAirport == null || flight.arrivalAirport == null
                || sameId(flight.departureAirport, flight.arrivalAirport)) {
            throw badRequest("The selected flight has invalid aircraft or airport assignments.");
        }
        if (flight.departureDatetime == null || !flight.departureDatetime.isAfter(LocalDateTime.now())) {
            throw conflict("The selected flight has already departed or has no valid departure time.");
        }
        if (flight.arrivalDatetime == null || !flight.arrivalDatetime.isAfter(flight.departureDatetime)) {
            throw badRequest("The selected flight has an invalid arrival time.");
        }
        if (CANCELLED.equalsIgnoreCase(flight.flightStatus)
                || "Departed".equalsIgnoreCase(flight.flightStatus)
                || "Arrived".equalsIgnoreCase(flight.flightStatus)) {
            throw conflict("The selected flight is not open for booking.");
        }
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private boolean sameId(Aircraft left, Aircraft right) {
        return left != null && right != null && left.aircraftId != null && left.aircraftId.equals(right.aircraftId);
    }

    private boolean sameId(Airport left, Airport right) {
        return left != null && right != null && left.airportId != null && left.airportId.equals(right.airportId);
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
