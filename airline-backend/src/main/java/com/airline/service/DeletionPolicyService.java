package com.airline.service;

import static com.airline.exception.DeletionConflictException.DeletionDependency;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.airline.entity.Aircraft;
import com.airline.entity.Airport;
import com.airline.entity.Baggage;
import com.airline.entity.BaggageStatusHistory;
import com.airline.entity.BoardingPass;
import com.airline.entity.Booking;
import com.airline.entity.CancellationRefund;
import com.airline.entity.CheckIn;
import com.airline.entity.Flight;
import com.airline.entity.Passenger;
import com.airline.entity.Payment;
import com.airline.entity.Seat;
import com.airline.entity.Terminal;
import com.airline.entity.Ticket;
import com.airline.repository.AuthUserRepository;
import com.airline.repository.BaggageItemRepository;
import com.airline.repository.BaggageRepository;
import com.airline.repository.BaggageStatusHistoryRepository;
import com.airline.repository.BoardingPassRepository;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.CancellationRefundRepository;
import com.airline.repository.CheckInRepository;
import com.airline.repository.FlightRepository;
import com.airline.repository.NotificationRepository;
import com.airline.repository.PaymentRepository;
import com.airline.repository.SeatRepository;
import com.airline.repository.TerminalRepository;
import com.airline.repository.TicketRepository;

/** Applies the same relationship-aware deletion rules to all CRUD endpoints. */
@Service
public class DeletionPolicyService {
    private final TerminalRepository terminals;
    private final FlightRepository flights;
    private final SeatRepository seats;
    private final BookingPassengerRepository bookingPassengers;
    private final TicketRepository tickets;
    private final PaymentRepository payments;
    private final CancellationRefundRepository refunds;
    private final NotificationRepository notifications;
    private final AuthUserRepository users;
    private final CheckInRepository checkIns;
    private final BoardingPassRepository boardingPasses;
    private final BaggageRepository baggage;
    private final BaggageItemRepository baggageItems;
    private final BaggageStatusHistoryRepository baggageHistory;

    public DeletionPolicyService(TerminalRepository terminals, FlightRepository flights, SeatRepository seats,
            BookingPassengerRepository bookingPassengers, TicketRepository tickets, PaymentRepository payments,
            CancellationRefundRepository refunds, NotificationRepository notifications, AuthUserRepository users,
            CheckInRepository checkIns, BoardingPassRepository boardingPasses, BaggageRepository baggage,
            BaggageItemRepository baggageItems, BaggageStatusHistoryRepository baggageHistory) {
        this.terminals = terminals;
        this.flights = flights;
        this.seats = seats;
        this.bookingPassengers = bookingPassengers;
        this.tickets = tickets;
        this.payments = payments;
        this.refunds = refunds;
        this.notifications = notifications;
        this.users = users;
        this.checkIns = checkIns;
        this.boardingPasses = boardingPasses;
        this.baggage = baggage;
        this.baggageItems = baggageItems;
        this.baggageHistory = baggageHistory;
    }

    public void assertCanDelete(Object entity) {
        if (entity instanceof Payment) {
            protectedRecord("Payment records are immutable financial history and cannot be deleted.");
        }
        if (entity instanceof CancellationRefund) {
            protectedRecord("Cancellation and refund records are immutable financial history and cannot be deleted.");
        }
        if (entity instanceof CheckIn) {
            protectedRecord("Check-in records are retained as travel history and cannot be deleted.");
        }
        if (entity instanceof BoardingPass) {
            protectedRecord("Boarding passes are retained as travel history and cannot be deleted.");
        }
        if (entity instanceof BaggageStatusHistory) {
            protectedRecord("Baggage tracking history is immutable and cannot be deleted.");
        }
        if (entity instanceof Ticket ticket) {
            protectedRecord("Ticket history cannot be deleted. Cancel the booking to release its seat.",
                    dependencies("check-ins", checkIns.countByTicket_TicketId(ticket.ticketId),
                            "boarding passes", boardingPasses.countByTicket_TicketId(ticket.ticketId),
                            "baggage records", baggage.countByTicket_TicketId(ticket.ticketId)));
        }

        List<DeletionDependency> dependencies = dependenciesFor(entity);
        if (!dependencies.isEmpty()) {
            String type = displayType(entity);
            String verb = dependencies.size() == 1 && dependencies.getFirst().count() == 1
                    ? " references it."
                    : " reference it.";
            throw new com.airline.exception.DeletionConflictException(
                    "Cannot delete this " + type + " because " + formatDependencies(dependencies) + verb,
                    dependencies);
        }
    }

    public void assertBookingPassengerLinkCanDelete(Long bookingId, Long passengerId) {
        List<DeletionDependency> dependencies = dependencies(
                "tickets", tickets.countByBooking_BookingIdAndPassenger_PassengerId(bookingId, passengerId),
                "booking payments", payments.countByBooking_BookingId(bookingId),
                "booking refunds", refunds.countByBooking_BookingId(bookingId),
                "booking notifications", notifications.countByBooking_BookingIdAndPassenger_PassengerId(bookingId, passengerId));
        if (!dependencies.isEmpty()) {
            String verb = dependencies.size() == 1 && dependencies.getFirst().count() == 1
                    ? " depends on it."
                    : " depend on it.";
            throw new com.airline.exception.DeletionConflictException(
                    "Cannot delete this booking-passenger link because " + formatDependencies(dependencies) + verb,
                    dependencies);
        }
    }

    private List<DeletionDependency> dependenciesFor(Object entity) {
        List<DeletionDependency> dependencies = new ArrayList<>();
        if (entity instanceof Airport airport) {
            add(dependencies, "flights", flights.countByDepartureAirport_AirportId(airport.airportId)
                    + flights.countByArrivalAirport_AirportId(airport.airportId));
            add(dependencies, "terminals", terminals.countByAirport_AirportId(airport.airportId));
        } else if (entity instanceof Terminal terminal) {
            add(dependencies, "departing flights", flights.countByDepartureTerminal_TerminalId(terminal.terminalId));
            add(dependencies, "arriving flights", flights.countByArrivalTerminal_TerminalId(terminal.terminalId));
        } else if (entity instanceof Aircraft aircraft) {
            add(dependencies, "flights", flights.countByAircraft_AircraftId(aircraft.aircraftId));
            add(dependencies, "seats", seats.countByAircraft_AircraftId(aircraft.aircraftId));
        } else if (entity instanceof Flight flight) {
            add(dependencies, "tickets", tickets.countByFlight_FlightId(flight.flightId));
        } else if (entity instanceof Seat seat) {
            add(dependencies, "tickets", tickets.countBySeat_SeatId(seat.seatId));
        } else if (entity instanceof Passenger passenger) {
            add(dependencies, "booking-passenger links", bookingPassengers.countByPassenger_PassengerId(passenger.passengerId));
            add(dependencies, "tickets", tickets.countByPassenger_PassengerId(passenger.passengerId));
            add(dependencies, "notifications", notifications.countByPassenger_PassengerId(passenger.passengerId));
            add(dependencies, "customer accounts", users.countByPassenger_PassengerId(passenger.passengerId));
        } else if (entity instanceof Booking booking) {
            add(dependencies, "booking-passenger links", bookingPassengers.countByBooking_BookingId(booking.bookingId));
            add(dependencies, "tickets", tickets.countByBooking_BookingId(booking.bookingId));
            add(dependencies, "payments", payments.countByBooking_BookingId(booking.bookingId));
            add(dependencies, "cancellation/refund records", refunds.countByBooking_BookingId(booking.bookingId));
            add(dependencies, "notifications", notifications.countByBooking_BookingId(booking.bookingId));
        } else if (entity instanceof Baggage record) {
            add(dependencies, "baggage items", baggageItems.countByBaggage_BaggageId(record.baggageId));
            add(dependencies, "tracking history records", baggageHistory.countByBaggage_BaggageId(record.baggageId));
        }
        return dependencies;
    }

    private static List<DeletionDependency> dependencies(Object... pairs) {
        List<DeletionDependency> result = new ArrayList<>();
        for (int index = 0; index < pairs.length; index += 2) {
            add(result, (String) pairs[index], (long) pairs[index + 1]);
        }
        return result;
    }

    private static void add(List<DeletionDependency> dependencies, String entityType, long count) {
        if (count > 0) dependencies.add(new DeletionDependency(entityType, count));
    }

    private static String displayType(Object entity) {
        if (entity instanceof Airport) return "airport";
        if (entity instanceof Terminal) return "terminal";
        if (entity instanceof Aircraft) return "aircraft";
        if (entity instanceof Flight) return "flight";
        if (entity instanceof Seat) return "seat";
        if (entity instanceof Passenger) return "passenger";
        if (entity instanceof Booking) return "booking";
        if (entity instanceof Baggage) return "baggage record";
        return "record";
    }

    private static String formatDependencies(List<DeletionDependency> dependencies) {
        List<String> labels = dependencies.stream()
                .map(DeletionPolicyService::formatDependency)
                .toList();
        if (labels.size() == 1) return labels.getFirst();
        if (labels.size() == 2) return labels.get(0) + " and " + labels.get(1);
        return String.join(", ", labels.subList(0, labels.size() - 1)) + ", and " + labels.getLast();
    }

    private static String formatDependency(DeletionDependency dependency) {
        String type = dependency.entityType();
        if (dependency.count() == 1) {
            type = switch (type) {
                case "aircraft" -> "aircraft";
                case "booking-passenger links" -> "booking-passenger link";
                case "cancellation/refund records" -> "cancellation/refund record";
                case "customer accounts" -> "customer account";
                case "departing flights" -> "departing flight";
                case "arriving flights" -> "arriving flight";
                case "tracking history records" -> "tracking history record";
                default -> type.endsWith("s") ? type.substring(0, type.length() - 1) : type;
            };
        }
        return dependency.count() + " " + type;
    }

    private static void protectedRecord(String message) {
        throw new com.airline.exception.DeletionConflictException(message, List.of());
    }

    private static void protectedRecord(String message, List<DeletionDependency> dependencies) {
        throw new com.airline.exception.DeletionConflictException(message, dependencies);
    }
}
