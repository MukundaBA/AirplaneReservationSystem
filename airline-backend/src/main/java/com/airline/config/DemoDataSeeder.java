package com.airline.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.airline.entity.Aircraft;
import com.airline.entity.Airport;
import com.airline.entity.Baggage;
import com.airline.entity.BaggageItem;
import com.airline.entity.BaggageItemId;
import com.airline.entity.BaggageStatusHistory;
import com.airline.entity.Booking;
import com.airline.entity.BookingPassenger;
import com.airline.entity.BookingPassengerId;
import com.airline.entity.CancellationRefund;
import com.airline.entity.CheckIn;
import com.airline.entity.Flight;
import com.airline.entity.Notification;
import com.airline.entity.Passenger;
import com.airline.entity.Payment;
import com.airline.entity.Seat;
import com.airline.entity.Terminal;
import com.airline.entity.Ticket;
import com.airline.repository.AircraftRepository;
import com.airline.repository.AirportRepository;
import com.airline.repository.BaggageItemRepository;
import com.airline.repository.BaggageRepository;
import com.airline.repository.BaggageStatusHistoryRepository;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.CheckInRepository;
import com.airline.repository.FlightRepository;
import com.airline.repository.NotificationRepository;
import com.airline.repository.PassengerRepository;
import com.airline.repository.PaymentRepository;
import com.airline.repository.SeatRepository;
import com.airline.repository.TerminalRepository;
import com.airline.repository.TicketRepository;

/**
 * Adds repeatable sample records only when the dedicated {@code demo} profile
 * is active. Existing records are reused and are never deleted or overwritten.
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DemoDataSeeder.class);

    private static final List<AirportSpec> AIRPORT_DATA = List.of(
            new AirportSpec("BLR", "Kempegowda International Airport", "Bengaluru", "Karnataka"),
            new AirportSpec("BOM", "Chhatrapati Shivaji Maharaj International Airport", "Mumbai", "Maharashtra"),
            new AirportSpec("DEL", "Indira Gandhi International Airport", "New Delhi", "Delhi"),
            new AirportSpec("MAA", "Chennai International Airport", "Chennai", "Tamil Nadu"),
            new AirportSpec("HYD", "Rajiv Gandhi International Airport", "Hyderabad", "Telangana"),
            new AirportSpec("COK", "Cochin International Airport", "Kochi", "Kerala"),
            new AirportSpec("CCU", "Netaji Subhas Chandra Bose International Airport", "Kolkata", "West Bengal"),
            new AirportSpec("PNQ", "Pune International Airport", "Pune", "Maharashtra"));

    private static final List<TerminalSpec> TERMINAL_DATA = List.of(
            new TerminalSpec("BLR", "Terminal 1", "T1", "Domestic"),
            new TerminalSpec("BLR", "Terminal 2", "T2", "International"),
            new TerminalSpec("BOM", "Terminal 1", "T1", "Domestic"),
            new TerminalSpec("BOM", "Terminal 2", "T2", "International"),
            new TerminalSpec("DEL", "Terminal 1", "T1", "Domestic"),
            new TerminalSpec("DEL", "Terminal 3", "T3", "International"),
            new TerminalSpec("MAA", "Terminal 1", "T1", "Domestic"),
            new TerminalSpec("MAA", "Terminal 4", "T4", "International"),
            new TerminalSpec("HYD", "Main Terminal", "T1", "Integrated"),
            new TerminalSpec("COK", "Terminal 3", "T3", "International"),
            new TerminalSpec("CCU", "Terminal 2", "T2", "Integrated"),
            new TerminalSpec("PNQ", "Main Terminal", "T1", "Domestic"));

    private static final List<AircraftSpec> AIRCRAFT_DATA = List.of(
            new AircraftSpec("VT-AVD1", "A320neo", "Airbus", 2022, 180),
            new AircraftSpec("VT-AVD2", "737-8", "Boeing", 2021, 189),
            new AircraftSpec("VT-AVD3", "A321neo", "Airbus", 2023, 220),
            new AircraftSpec("VT-AVD4", "A320neo", "Airbus", 2020, 180),
            new AircraftSpec("VT-AVD5", "ATR 72-600", "ATR", 2019, 78));

    private static final List<PassengerSpec> PASSENGER_DATA = List.of(
            new PassengerSpec("Aarav", "Kumar", "Sharma", "1992-04-18", "Male", "Bengaluru", "Karnataka", "ARMSD10001", "aarav.sharma.demo@example.com", "9876501001"),
            new PassengerSpec("Ananya", null, "Iyer", "1988-11-02", "Female", "Chennai", "Tamil Nadu", "ARMSD10002", "ananya.iyer.demo@example.com", "9876501002"),
            new PassengerSpec("Rohan", "Raj", "Mehta", "1997-07-25", "Male", "Mumbai", "Maharashtra", "ARMSD10003", "rohan.mehta.demo@example.com", "9876501003"),
            new PassengerSpec("Diya", null, "Reddy", "1994-02-09", "Female", "Hyderabad", "Telangana", "ARMSD10004", "diya.reddy.demo@example.com", "9876501004"),
            new PassengerSpec("Kabir", "Singh", "Kapoor", "1985-09-13", "Male", "New Delhi", "Delhi", "ARMSD10005", "kabir.kapoor.demo@example.com", "9876501005"),
            new PassengerSpec("Meera", "Lakshmi", "Nair", "1990-12-30", "Female", "Kochi", "Kerala", "ARMSD10006", "meera.nair.demo@example.com", "9876501006"),
            new PassengerSpec("Ishaan", null, "Banerjee", "2001-05-07", "Male", "Kolkata", "West Bengal", "ARMSD10007", "ishaan.banerjee.demo@example.com", "9876501007"),
            new PassengerSpec("Aditi", "Prakash", "Kulkarni", "1996-03-21", "Female", "Pune", "Maharashtra", "ARMSD10008", "aditi.kulkarni.demo@example.com", "9876501008"),
            new PassengerSpec("Vikram", null, "Rao", "1979-08-14", "Male", "Bengaluru", "Karnataka", "ARMSD10009", "vikram.rao.demo@example.com", "9876501009"),
            new PassengerSpec("Sana", "Fatima", "Khan", "1999-01-16", "Female", "Mumbai", "Maharashtra", "ARMSD10010", "sana.khan.demo@example.com", "9876501010"),
            new PassengerSpec("Arjun", "Dev", "Menon", "1987-06-05", "Male", "Kochi", "Kerala", "ARMSD10011", "arjun.menon.demo@example.com", "9876501011"),
            new PassengerSpec("Priya", null, "Das", "1993-10-28", "Female", "Kolkata", "West Bengal", "ARMSD10012", "priya.das.demo@example.com", "9876501012"),
            new PassengerSpec("Karan", "Mohan", "Patil", "1991-02-17", "Male", "Pune", "Maharashtra", "ARMSD10013", "karan.patil.demo@example.com", "9876501013"),
            new PassengerSpec("Nisha", null, "Verma", "1983-04-11", "Female", "New Delhi", "Delhi", "ARMSD10014", "nisha.verma.demo@example.com", "9876501014"),
            new PassengerSpec("Dev", "Anand", "Pillai", "2000-09-03", "Male", "Chennai", "Tamil Nadu", "ARMSD10015", "dev.pillai.demo@example.com", "9876501015"));

    private static final List<RouteSpec> ROUTE_DATA = List.of(
            new RouteSpec("BLR", "DEL", 170), new RouteSpec("BOM", "BLR", 105),
            new RouteSpec("DEL", "HYD", 125), new RouteSpec("MAA", "COK", 75),
            new RouteSpec("HYD", "BOM", 95), new RouteSpec("COK", "BLR", 75),
            new RouteSpec("CCU", "DEL", 145), new RouteSpec("PNQ", "BOM", 65),
            new RouteSpec("BLR", "MAA", 65), new RouteSpec("DEL", "BOM", 135),
            new RouteSpec("BOM", "CCU", 165), new RouteSpec("HYD", "PNQ", 75),
            new RouteSpec("MAA", "DEL", 175), new RouteSpec("COK", "HYD", 105),
            new RouteSpec("CCU", "BLR", 155), new RouteSpec("PNQ", "DEL", 115),
            new RouteSpec("BLR", "HYD", 70), new RouteSpec("BOM", "COK", 125),
            new RouteSpec("DEL", "CCU", 130), new RouteSpec("MAA", "BOM", 115));

    private final AirportRepository airportRepository;
    private final TerminalRepository terminalRepository;
    private final AircraftRepository aircraftRepository;
    private final SeatRepository seatRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final BookingRepository bookingRepository;
    private final BookingPassengerRepository bookingPassengerRepository;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final BaggageRepository baggageRepository;
    private final BaggageStatusHistoryRepository baggageStatusHistoryRepository;
    private final CheckInRepository checkInRepository;
    private final CancellationRefundRepository cancellationRepository;
    private final BaggageItemRepository baggageItemRepository;
    private final NotificationRepository notificationRepository;

    public DemoDataSeeder(
            AirportRepository airportRepository,
            TerminalRepository terminalRepository,
            AircraftRepository aircraftRepository,
            SeatRepository seatRepository,
            FlightRepository flightRepository,
            PassengerRepository passengerRepository,
            BookingRepository bookingRepository,
            BookingPassengerRepository bookingPassengerRepository,
            TicketRepository ticketRepository,
            PaymentRepository paymentRepository,
            BaggageRepository baggageRepository,
            BaggageStatusHistoryRepository baggageStatusHistoryRepository,
            CheckInRepository checkInRepository,
            CancellationRefundRepository cancellationRepository,
            BaggageItemRepository baggageItemRepository,
            NotificationRepository notificationRepository) {
        this.airportRepository = airportRepository;
        this.terminalRepository = terminalRepository;
        this.aircraftRepository = aircraftRepository;
        this.seatRepository = seatRepository;
        this.flightRepository = flightRepository;
        this.passengerRepository = passengerRepository;
        this.bookingRepository = bookingRepository;
        this.bookingPassengerRepository = bookingPassengerRepository;
        this.ticketRepository = ticketRepository;
        this.paymentRepository = paymentRepository;
        this.baggageRepository = baggageRepository;
        this.baggageStatusHistoryRepository = baggageStatusHistoryRepository;
        this.checkInRepository = checkInRepository;
        this.cancellationRepository = cancellationRepository;
        this.baggageItemRepository = baggageItemRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDateTime seededAt = LocalDateTime.now().withNano(0);
        Map<String, Airport> airports = seedAirports();
        Map<String, List<Terminal>> terminals = seedTerminals(airports);
        Map<String, Aircraft> aircraft = seedAircraft();
        Map<Long, List<Seat>> seatsByAircraft = seedSeats(aircraft);
        List<Flight> flights = seedFlights(airports, terminals, aircraft);
        List<Passenger> passengers = seedPassengers();
        List<Booking> bookings = seedBookings(seededAt);
        List<BookingPassenger> links = seedBookingPassengers(bookings, passengers);
        List<Ticket> tickets = seedTickets(links, bookings, flights, seatsByAircraft, seededAt);
        seedPayments(bookings, seededAt);
        List<Baggage> baggage = seedBaggage(tickets, seededAt);
        seedBaggageItems(baggage);
        seedBaggageStatusHistory(baggage, seededAt);
        seedCheckIns(tickets, flights);
        seedCancellations(bookings, seededAt);
        seedNotifications(bookings, passengers, seededAt);

        logger.info("Demo profile seed complete: {} airports, {} terminals, {} aircraft, {} seats across all aircraft, {} flights, {} passengers, {} bookings, {} booking-passenger links, {} tickets, {} payments, {} baggage records, check-ins, cancellations, baggage items and 10 notifications are available.",
                airports.size(), terminalCount(terminals), aircraft.size(),
                seatsByAircraft.values().stream().mapToInt(List::size).sum(), flights.size(),
                passengers.size(), bookings.size(), links.size(), tickets.size(), bookings.size(), baggage.size());
    }

    private Map<String, Airport> seedAirports() {
        Map<String, Airport> found = new HashMap<>();
        for (Airport airport : airportRepository.findAll()) {
            if (airport.airportCode != null) found.putIfAbsent(airport.airportCode, airport);
        }
        for (AirportSpec spec : AIRPORT_DATA) {
            if (!found.containsKey(spec.code())) {
                Airport airport = new Airport();
                airport.airportCode = spec.code();
                airport.airportName = spec.name();
                airport.city = spec.city();
                airport.state = spec.state();
                airport.country = "India";
                found.put(spec.code(), airportRepository.save(airport));
            }
        }
        return found;
    }

    private Map<String, List<Terminal>> seedTerminals(Map<String, Airport> airports) {
        List<Terminal> existing = terminalRepository.findAll();
        Map<String, List<Terminal>> byAirport = new HashMap<>();
        for (TerminalSpec spec : TERMINAL_DATA) {
            Airport airport = required(airports.get(spec.airportCode()), "Airport " + spec.airportCode);
            Terminal terminal = existing.stream()
                    .filter(item -> sameId(item.airport, airport)
                            && spec.number().equalsIgnoreCase(value(item.terminalNumber)))
                    .findFirst().orElse(null);
            if (terminal == null) {
                terminal = new Terminal();
                terminal.airport = airport;
                terminal.terminalName = spec.name();
                terminal.terminalNumber = spec.number();
                terminal.terminalType = spec.type();
                terminal = terminalRepository.save(terminal);
                existing.add(terminal);
            }
            byAirport.computeIfAbsent(spec.airportCode(), ignored -> new ArrayList<>()).add(terminal);
        }
        return byAirport;
    }

    private Map<String, Aircraft> seedAircraft() {
        Map<String, Aircraft> found = new HashMap<>();
        for (Aircraft item : aircraftRepository.findAll()) {
            if (item.registrationNumber != null) found.putIfAbsent(item.registrationNumber, item);
        }
        for (AircraftSpec spec : AIRCRAFT_DATA) {
            if (!found.containsKey(spec.registration())) {
                Aircraft aircraft = new Aircraft();
                aircraft.registrationNumber = spec.registration();
                aircraft.aircraftModel = spec.model();
                aircraft.manufacturer = spec.manufacturer();
                aircraft.manufacturingYear = spec.year();
                aircraft.seatingCapacity = spec.capacity();
                found.put(spec.registration(), aircraftRepository.save(aircraft));
            }
        }
        return found;
    }

    private Map<Long, List<Seat>> seedSeats(Map<String, Aircraft> aircraft) {
        List<Seat> existing = seatRepository.findAll();
        Map<String, Seat> byAircraftAndNumber = new HashMap<>();
        for (Seat seat : existing) {
            byAircraftAndNumber.put(seatKey(seat.aircraft, seat.seatNumber), seat);
        }
        List<Seat> missing = new ArrayList<>();
        for (AircraftSpec spec : AIRCRAFT_DATA) {
            Aircraft plane = required(aircraft.get(spec.registration()), "Aircraft " + spec.registration());
            for (int index = 0; index < spec.capacity(); index++) {
                int rowNumber = index / 6 + 1;
                String letter = String.valueOf("ABCDEF".charAt(index % 6));
                String number = rowNumber + letter;
                String key = seatKey(plane, number);
                if (byAircraftAndNumber.containsKey(key)) continue;

                Seat seat = new Seat();
                seat.aircraft = plane;
                seat.seatNumber = number;
                seat.seatClass = rowNumber <= 3 ? "Business" : "Economy";
                seat.seatType = switch (letter) {
                    case "A", "F" -> "Window";
                    case "C", "D" -> "Aisle";
                    default -> "Middle";
                };
                missing.add(seat);
                byAircraftAndNumber.put(key, seat);
            }
        }
        if (!missing.isEmpty()) seatRepository.saveAll(missing);

        Map<Long, List<Seat>> result = new HashMap<>();
        for (Seat seat : byAircraftAndNumber.values()) {
            if (seat.aircraft != null && seat.aircraft.aircraftId != null) {
                result.computeIfAbsent(seat.aircraft.aircraftId, ignored -> new ArrayList<>()).add(seat);
            }
        }
        result.values().forEach(list -> list.sort(Comparator.comparing(s -> s.seatNumber, DemoDataSeeder::compareSeatNumbers)));
        return result;
    }

    private List<Flight> seedFlights(Map<String, Airport> airports,
            Map<String, List<Terminal>> terminals, Map<String, Aircraft> aircraft) {
        List<Flight> existing = flightRepository.findAll();
        Map<String, Flight> byFlightNumber = new HashMap<>();
        for (Flight flight : existing) byFlightNumber.putIfAbsent(value(flight.flightNumber), flight);

        List<Flight> result = new ArrayList<>();
        LocalDate firstDepartureDay = LocalDate.now().plusDays(1);
        String[] carriers = { "AI", "6E", "UK", "IX", "SG" };
        LocalTime[] departureTimes = { LocalTime.of(6, 45), LocalTime.of(9, 20), LocalTime.of(12, 10), LocalTime.of(15, 35), LocalTime.of(19, 5) };
        for (int i = 0; i < ROUTE_DATA.size(); i++) {
            RouteSpec route = ROUTE_DATA.get(i);
            LocalDateTime departure = LocalDateTime.of(firstDepartureDay.plusDays(i / 2), departureTimes[i % departureTimes.length]);
            String flightNumber = carriers[i % carriers.length] + (9201 + i);
            Flight flight = byFlightNumber.get(flightNumber);
            if (flight == null) {
                Airport from = required(airports.get(route.from()), "Airport " + route.from());
                Airport to = required(airports.get(route.to()), "Airport " + route.to());
                if (sameId(from, to)) throw new IllegalStateException("Demo route must use distinct airports: " + route);
                List<Terminal> fromTerminals = required(terminals.get(route.from()), "Terminals for " + route.from());
                List<Terminal> toTerminals = required(terminals.get(route.to()), "Terminals for " + route.to());
                flight = new Flight();
                flight.flightNumber = flightNumber;
                flight.aircraft = required(aircraft.get(AIRCRAFT_DATA.get(i % AIRCRAFT_DATA.size()).registration()), "Demo aircraft");
                flight.departureAirport = from;
                flight.arrivalAirport = to;
                flight.departureTerminal = fromTerminals.get(i % fromTerminals.size());
                flight.arrivalTerminal = toTerminals.get(i % toTerminals.size());
                flight.departureDatetime = departure;
                flight.arrivalDatetime = departure.plusMinutes(route.durationMinutes());
                flight.flightStatus = i % 9 == 0 ? "Delayed" : "Scheduled";
                flight.baseFare = demoFare(route, i);
                flight = flightRepository.save(flight);
                byFlightNumber.put(flightNumber, flight);
            } else if (flight.baseFare == null) {
                // Safe upgrade for flights seeded before the stored fare field existed.
                flight.baseFare = demoFare(route, i);
                flight = flightRepository.save(flight);
            }
            result.add(flight);
        }
        return result;
    }

    private List<Passenger> seedPassengers() {
        List<Passenger> existing = passengerRepository.findAll();
        Map<String, Passenger> byPassport = new HashMap<>();
        for (Passenger passenger : existing) {
            if (passenger.passportNumber != null) byPassport.putIfAbsent(passenger.passportNumber, passenger);
        }
        List<Passenger> result = new ArrayList<>();
        for (PassengerSpec spec : PASSENGER_DATA) {
            Passenger passenger = byPassport.get(spec.passport());
            if (passenger == null) {
                passenger = new Passenger();
                passenger.firstName = spec.firstName();
                passenger.middleName = spec.middleName();
                passenger.lastName = spec.lastName();
                passenger.dateOfBirth = LocalDate.parse(spec.birthDate());
                passenger.gender = spec.gender();
                passenger.street = spec.city() + " Main Road";
                passenger.city = spec.city();
                passenger.state = spec.state();
                passenger.postalCode = postalCode(spec.city());
                passenger.country = "India";
                passenger.passportNumber = spec.passport();
                passenger.phoneNumbers.add(spec.phone());
                passenger.emailAddresses.add(spec.email());
                passenger = passengerRepository.save(passenger);
                byPassport.put(spec.passport(), passenger);
            }
            result.add(passenger);
        }
        return result;
    }

    private List<Booking> seedBookings(LocalDateTime seededAt) {
        List<Booking> existing = bookingRepository.findAll();
        Map<String, Booking> byPnr = new HashMap<>();
        for (Booking booking : existing) if (booking.pnrCode != null) byPnr.putIfAbsent(booking.pnrCode, booking);
        List<Booking> result = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String pnr = String.format("ARMS26D%03d", i + 1);
            Booking booking = byPnr.get(pnr);
            if (booking == null) {
                booking = new Booking();
                booking.pnrCode = pnr;
                booking.bookingDate = seededAt.minusDays(2L + i).minusHours(i % 8);
                booking.bookingStatus = i == 8 || i == 9 ? "Cancelled" : "Confirmed";
                booking.totalAmount = amount(6200 + (i * 735));
                booking = bookingRepository.save(booking);
                byPnr.put(pnr, booking);
            }
            result.add(booking);
        }
        return result;
    }

    private List<BookingPassenger> seedBookingPassengers(List<Booking> bookings, List<Passenger> passengers) {
        List<BookingPassenger> result = new ArrayList<>();
        for (int bookingIndex = 0; bookingIndex < bookings.size(); bookingIndex++) {
            List<Integer> passengerIndexes = new ArrayList<>();
            passengerIndexes.add(bookingIndex);
            if (bookingIndex < 5) passengerIndexes.add(bookingIndex + 10);
            int sequence = 1;
            for (Integer passengerIndex : passengerIndexes) {
                Booking booking = bookings.get(bookingIndex);
                Passenger passenger = passengers.get(passengerIndex);
                BookingPassengerId id = new BookingPassengerId();
                id.booking = booking.bookingId;
                id.passenger = passenger.passengerId;
                BookingPassenger link;
                if (bookingPassengerRepository.existsById(id)) {
                    link = bookingPassengerRepository.findById(id).orElseThrow();
                } else {
                    link = new BookingPassenger();
                    link.booking = booking;
                    link.passenger = passenger;
                    link.passengerSequence = sequence;
                    link.passengerType = "Adult";
                    link.specialRequest = sequence == 1 ? "Window seat requested" : "Vegetarian meal";
                    link = bookingPassengerRepository.save(link);
                }
                result.add(link);
                sequence++;
            }
        }
        return result;
    }

    private List<Ticket> seedTickets(List<BookingPassenger> links, List<Booking> bookings,
            List<Flight> flights, Map<Long, List<Seat>> seatsByAircraft, LocalDateTime seededAt) {
        List<Ticket> existing = ticketRepository.findAll();
        Map<String, Ticket> byNumber = new HashMap<>();
        for (Ticket ticket : existing) if (ticket.ticketNumber != null) byNumber.putIfAbsent(ticket.ticketNumber, ticket);
        List<Ticket> result = new ArrayList<>();
        List<Ticket> allUsedSeats = new ArrayList<>(existing);
        for (int i = 0; i < links.size(); i++) {
            BookingPassenger link = links.get(i);
            int bookingIndex = bookings.indexOf(link.booking);
            Flight flight = flights.get(bookingIndex);
            String number = String.format("ARMS-DEMO-TKT-%04d", i + 1);
            Ticket ticket = byNumber.get(number);
            if (ticket != null && "Cancelled".equalsIgnoreCase(ticket.ticketStatus) && ticket.seat != null) {
                if (ticket.seatNumberSnapshot == null) ticket.seatNumberSnapshot = ticket.seat.seatNumber;
                ticket.seat = null;
                ticketRepository.save(ticket);
            }
            if (ticket == null) {
                List<Seat> planeSeats = required(seatsByAircraft.get(flight.aircraft.aircraftId), "Seats for aircraft " + flight.aircraft.registrationNumber);
                Set<Long> usedForFlight = new HashSet<>();
                for (Ticket used : allUsedSeats) {
                    if (used.flight != null && used.seat != null && sameId(used.flight, flight)) usedForFlight.add(used.seat.seatId);
                }
                Seat seat = planeSeats.stream().filter(option -> !usedForFlight.contains(option.seatId)).findFirst()
                        .orElseThrow(() -> new IllegalStateException("No unassigned demo seat remains for " + flight.flightNumber));
                ticket = new Ticket();
                ticket.booking = link.booking;
                ticket.passenger = link.passenger;
                ticket.flight = flight;
                ticket.seat = "Cancelled".equalsIgnoreCase(link.booking.bookingStatus) ? null : seat;
                ticket.ticketNumber = number;
                ticket.seatNumberSnapshot = seat.seatNumber;
                ticket.issueDate = link.booking.bookingDate == null
                        ? seededAt.minusDays(1)
                        : link.booking.bookingDate.plusMinutes(15);
                ticket.ticketStatus = "Cancelled".equalsIgnoreCase(link.booking.bookingStatus) ? "Cancelled" : "Issued";
                ticket.fareAmount = amount(3100 + (bookingIndex * 410));
                ticket = ticketRepository.save(ticket);
                allUsedSeats.add(ticket);
                byNumber.put(number, ticket);
            }
            result.add(ticket);
        }
        return result;
    }

    private void seedPayments(List<Booking> bookings, LocalDateTime seededAt) {
        List<Payment> existing = paymentRepository.findAll();
        Set<String> references = new HashSet<>();
        for (Payment payment : existing) if (payment.transactionReference != null) references.add(payment.transactionReference);
        for (int i = 0; i < bookings.size(); i++) {
            String reference = String.format("ARMS-DEMO-PAY-%04d", i + 1);
            if (references.contains(reference)) continue;
            Booking booking = bookings.get(i);
            Payment payment = new Payment();
            payment.booking = booking;
            payment.paymentDate = booking.bookingDate == null ? seededAt : booking.bookingDate.plusMinutes(7);
            payment.paymentAmount = booking.totalAmount;
            payment.paymentMethod = i % 2 == 0 ? "UPI" : "Card";
            payment.paymentStatus = "Cancelled".equalsIgnoreCase(booking.bookingStatus) ? "Refunded" : "Successful";
            payment.transactionReference = reference;
            paymentRepository.save(payment);
            references.add(reference);
        }
    }

    private List<Baggage> seedBaggage(List<Ticket> tickets, LocalDateTime seededAt) {
        List<Baggage> existing = baggageRepository.findAll();
        List<Baggage> result = new ArrayList<>();
        for (int i = 0; i < tickets.size(); i++) {
            Ticket ticket = tickets.get(i);
            String type = i % 3 == 0 ? "Cabin" : "Checked-in";
            BigDecimal weight = amount(i % 3 == 0 ? 7.5 : 15.0 + (i % 5));
            String status = i % 4 == 0 ? "Delivered" : "Loaded";
            Baggage baggage = existing.stream().filter(item -> sameId(item.ticket, ticket)
                    && type.equals(item.baggageType) && item.totalWeight != null
                    && item.totalWeight.compareTo(weight) == 0 && status.equals(item.baggageStatus)).findFirst().orElse(null);
            if (baggage == null) {
                baggage = new Baggage();
                baggage.ticket = ticket;
                baggage.baggageType = type;
                baggage.totalWeight = weight;
                baggage.baggageStatus = status;
                baggage.baggageTag = demoBaggageTag();
                baggage.excessFeeAmount = BigDecimal.ZERO.setScale(2);
                baggage.registeredAt = LocalDateTime.now();
                baggage = baggageRepository.save(baggage);
                existing.add(baggage);
            } else if (baggage.baggageTag == null || baggage.excessFeeAmount == null || baggage.registeredAt == null) {
                if (baggage.baggageTag == null) baggage.baggageTag = demoBaggageTag();
                if (baggage.excessFeeAmount == null) baggage.excessFeeAmount = BigDecimal.ZERO.setScale(2);
                if (baggage.registeredAt == null) baggage.registeredAt = seededAt;
                baggage = baggageRepository.save(baggage);
            }
            result.add(baggage);
        }
        return result;
    }

    private void seedBaggageStatusHistory(List<Baggage> baggageRecords, LocalDateTime seededAt) {
        for (Baggage baggage : baggageRecords) {
            if (baggageStatusHistoryRepository.existsByBaggage_BaggageId(baggage.baggageId)) continue;
            BaggageStatusHistory history = new BaggageStatusHistory();
            history.baggage = baggage;
            history.status = demoBaggageStatus(baggage.baggageStatus);
            history.updatedAt = baggage.registeredAt == null ? seededAt : baggage.registeredAt;
            history.note = "Initial demonstration baggage status";
            baggageStatusHistoryRepository.save(history);
        }
    }

    private String demoBaggageStatus(String status) {
        if (status == null) return "REGISTERED";
        return switch (status.trim().toUpperCase(java.util.Locale.ROOT).replace('-', '_').replace(' ', '_')) {
            case "TAGGED", "REGISTERED" -> "REGISTERED";
            case "ACCEPTED", "CHECKED_IN" -> "CHECKED_IN";
            case "HELD" -> "SECURITY_CLEARED";
            case "SECURITY_CLEARED" -> "SECURITY_CLEARED";
            case "LOADED" -> "LOADED";
            case "IN_TRANSIT" -> "IN_TRANSIT";
            case "ARRIVED" -> "ARRIVED";
            case "DELIVERED" -> "DELIVERED";
            case "LOST" -> "LOST";
            default -> "CHECKED_IN";
        };
    }

    private String demoBaggageTag() {
        return "AVBG-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase(java.util.Locale.ROOT);
    }

    private void seedBaggageItems(List<Baggage> baggageRecords) {
        for (int i = 0; i < baggageRecords.size(); i++) {
            Baggage baggage = baggageRecords.get(i);
            double totalWeight = value(baggage.totalWeight);
            if (i % 3 == 0) {
                double firstItemWeight = Math.floor(totalWeight * 0.65 * 100.0) / 100.0;
                saveBaggageItemIfMissing(baggage, 1, amount(firstItemWeight));
                saveBaggageItemIfMissing(baggage, 2, amount(totalWeight - firstItemWeight));
            } else {
                saveBaggageItemIfMissing(baggage, 1, amount(totalWeight));
            }
        }
    }

    private void saveBaggageItemIfMissing(Baggage baggage, int sequence, BigDecimal weight) {
        BaggageItemId id = new BaggageItemId();
        id.baggage = baggage.baggageId;
        id.baggageSequence = sequence;
        if (baggageItemRepository.existsById(id)) return;
        BaggageItem item = new BaggageItem();
        item.baggage = baggage;
        item.baggageSequence = sequence;
        item.weight = weight;
        item.baggageCategory = "Cabin".equals(baggage.baggageType) ? "Cabin" : "Checked-in";
        item.baggageItemStatus = baggage.baggageStatus;
        baggageItemRepository.save(item);
    }

    private void seedCheckIns(List<Ticket> tickets, List<Flight> flights) {
        List<CheckIn> existing = checkInRepository.findAll();
        for (int i = 0; i < tickets.size(); i++) {
            Ticket ticket = tickets.get(i);
            if (i >= 8 || "Cancelled".equalsIgnoreCase(ticket.ticketStatus)) continue;
            if (existing.stream().anyMatch(item -> sameId(item.ticket, ticket))) continue;
            Flight flight = ticket.flight == null ? flights.get(0) : ticket.flight;
            CheckIn checkIn = new CheckIn();
            checkIn.ticket = ticket;
            checkIn.checkinDatetime = flight.departureDatetime.minusHours(18);
            checkIn.checkinMethod = i % 2 == 0 ? "Web" : "Counter";
            checkIn.checkinStatus = "Completed";
            checkIn.boardingGroup = String.valueOf((char) ('A' + (i % 3)));
            checkInRepository.save(checkIn);
        }
    }

    private void seedCancellations(List<Booking> bookings, LocalDateTime seededAt) {
        List<CancellationRefund> existing = cancellationRepository.findAll();
        for (int i : List.of(8, 9)) {
            Booking booking = bookings.get(i);
            if (existing.stream().anyMatch(item -> sameId(item.booking, booking))) continue;
            CancellationRefund cancellation = new CancellationRefund();
            cancellation.booking = booking;
            cancellation.cancellationDate = seededAt.minusHours(3 + i);
            cancellation.cancellationReason = i == 8 ? "Change in travel plans" : "Schedule change requested by traveler";
            cancellation.refundAmount = amount(value(booking.totalAmount) * 0.85);
            cancellation.refundStatus = i == 8 ? "Completed" : "Processing";
            cancellationRepository.save(cancellation);
        }
    }

    private void seedNotifications(List<Booking> bookings, List<Passenger> passengers, LocalDateTime seededAt) {
        List<Notification> existing = notificationRepository.findAll();
        for (int i = 0; i < 10; i++) {
            Booking booking = bookings.get(i);
            Passenger passenger = passengers.get(i);
            String type = i % 2 == 0 ? "BookingConfirmation" : "FlightUpdate";
            String message = "Demo: itinerary information for booking " + booking.pnrCode + ".";
            boolean present = existing.stream().anyMatch(item -> sameId(item.passenger, passenger)
                    && sameId(item.booking, booking) && type.equals(item.notificationType));
            if (present) continue;
            Notification notification = new Notification();
            notification.passenger = passenger;
            notification.booking = booking;
            notification.notificationType = type;
            notification.notificationMessage = message;
            notification.notificationDate = seededAt.minusDays(i).plusMinutes(12);
            notification.notificationStatus = i == 9 ? "Pending" : "Sent";
            notification.deliveryMethod = i % 2 == 0 ? "Email" : "SMS";
            notificationRepository.save(notification);
            existing.add(notification);
        }
    }

    private static int terminalCount(Map<String, List<Terminal>> terminals) {
        return terminals.values().stream().mapToInt(List::size).sum();
    }

    private static String seatKey(Aircraft aircraft, String seatNumber) {
        return aircraft == null || aircraft.aircraftId == null ? "new:" + System.identityHashCode(aircraft) + ":" + seatNumber
                : aircraft.aircraftId + ":" + seatNumber;
    }

    private static int compareSeatNumbers(String left, String right) {
        int leftRow = Integer.parseInt(left.replaceAll("\\D", ""));
        int rightRow = Integer.parseInt(right.replaceAll("\\D", ""));
        int byRow = Integer.compare(leftRow, rightRow);
        return byRow != 0 ? byRow : left.compareTo(right);
    }

    private static boolean sameId(Object left, Object right) {
        if (left == right) return true;
        if (left == null || right == null) return false;
        Long leftId = idOf(left);
        Long rightId = idOf(right);
        return leftId != null && leftId.equals(rightId);
    }

    private static Long idOf(Object entity) {
        if (entity instanceof Airport item) return item.airportId;
        if (entity instanceof Aircraft item) return item.aircraftId;
        if (entity instanceof Terminal item) return item.terminalId;
        if (entity instanceof Seat item) return item.seatId;
        if (entity instanceof Flight item) return item.flightId;
        if (entity instanceof Passenger item) return item.passengerId;
        if (entity instanceof Booking item) return item.bookingId;
        if (entity instanceof Ticket item) return item.ticketId;
        if (entity instanceof Baggage item) return item.baggageId;
        return null;
    }

    private static String postalCode(String city) {
        return switch (city) {
            case "Bengaluru" -> "560001";
            case "Mumbai" -> "400001";
            case "New Delhi" -> "110001";
            case "Chennai" -> "600001";
            case "Hyderabad" -> "500001";
            case "Kochi" -> "682001";
            case "Kolkata" -> "700001";
            default -> "411001";
        };
    }

    private static BigDecimal amount(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal demoFare(RouteSpec route, int index) {
        return amount(2800 + route.durationMinutes() * 6L + (index % 4) * 375L);
    }

    private static double value(BigDecimal value) {
        return value == null ? 0.0 : value.doubleValue();
    }

    private static String value(String value) {
        return value == null ? "" : value;
    }

    private static <T> T required(T value, String description) {
        if (value == null) throw new IllegalStateException("Unable to seed demo data: missing " + description);
        return value;
    }

    private record AirportSpec(String code, String name, String city, String state) {}
    private record TerminalSpec(String airportCode, String name, String number, String type) {}
    private record AircraftSpec(String registration, String model, String manufacturer, int year, int capacity) {}
    private record PassengerSpec(String firstName, String middleName, String lastName, String birthDate,
            String gender, String city, String state, String passport, String email, String phone) {}
    private record RouteSpec(String from, String to, int durationMinutes) {}
}
