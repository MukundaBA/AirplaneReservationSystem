package com.airline.service;

import java.time.LocalDateTime;
import java.util.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.airline.dto.CheckInDtos.*;
import com.airline.entity.*;
import com.airline.repository.*;

@Service
public class CheckInService {
    private final BookingRepository bookings;
    private final BookingPassengerRepository bookingPassengers;
    private final TicketRepository tickets;
    private final PaymentRepository payments;
    private final CheckInRepository checkIns;
    private final BoardingPassRepository boardingPasses;
    @Value("${checkin.open-hours-before-departure:48}") private long openHours;
    @Value("${checkin.close-hours-before-departure:1}") private long closeHours;
    @Value("${checkin.demo-gate:Gate 1 (Demo)}") private String demoGate;

    public CheckInService(BookingRepository bookings, BookingPassengerRepository bookingPassengers,
            TicketRepository tickets, PaymentRepository payments, CheckInRepository checkIns,
            BoardingPassRepository boardingPasses) {
        this.bookings=bookings; this.bookingPassengers=bookingPassengers; this.tickets=tickets;
        this.payments=payments; this.checkIns=checkIns; this.boardingPasses=boardingPasses;
    }

    @Transactional(readOnly=true)
    public List<BookingCheckInView> mine(Long userId) {
        return bookings.findByOwnerUser_UserIdOrderByBookingDateDesc(userId).stream().map(b -> view(b,userId)).toList();
    }

    @Transactional(readOnly=true)
    public BookingCheckInView booking(Long bookingId, Long userId) {
        Booking b=bookings.findById(bookingId).orElseThrow(() -> notFound("Booking not found."));
        assertOwner(b,userId);
        return view(b,userId);
    }

    @Transactional
    public List<BoardingPassView> checkIn(Long bookingId, Long userId, CheckInRequest request) {
        Booking booking=bookings.findByIdForUpdate(bookingId).orElseThrow(() -> notFound("Booking not found."));
        assertOwner(booking,userId);
        String eligibility=eligibility(booking);
        if (eligibility!=null) throw conflict(eligibility);
        List<Long> ids=request.ticketIds().stream().distinct().toList();
        if (ids.size()!=request.ticketIds().size()) throw bad("A ticket may only be checked in once per request.");
        List<Ticket> selected=new ArrayList<>();
        for(Long id:ids) {
            Ticket ticket=tickets.findByIdForUpdate(id).orElseThrow(() -> notFound("Ticket not found."));
            if(ticket.booking==null || !bookingId.equals(ticket.booking.bookingId)) throw notFound("Ticket is not part of this booking.");
            BookingPassengerId link=new BookingPassengerId(); link.booking=bookingId; link.passenger=ticket.passenger.passengerId;
            if(!bookingPassengers.existsById(link)) throw bad("Ticket passenger is not associated with this booking.");
            if(ticket.seat==null || "Cancelled".equalsIgnoreCase(ticket.ticketStatus)) throw conflict("Cancelled or unassigned tickets cannot be checked in.");
            if("Used".equalsIgnoreCase(ticket.ticketStatus)) throw conflict("This ticket has already been used.");
            CheckIn existing=checkIns.findByTicket_TicketId(id).orElse(null);
            if(existing!=null && boardingPasses.findByCheckIn_CheckinId(existing.checkinId).isPresent())
                throw conflict("Passenger is already checked in.");
            selected.add(ticket);
        }
        if(selected.isEmpty()) throw bad("Select at least one passenger for check-in.");
        List<BoardingPassView> result=new ArrayList<>();
        for(Ticket ticket:selected) {
            CheckIn checkIn=checkIns.findByTicket_TicketId(ticket.ticketId).orElseGet(()->{
                CheckIn created=new CheckIn(); created.ticket=ticket; created.checkinDatetime=LocalDateTime.now();
                created.checkinMethod="Web"; created.checkinStatus="Completed";
                created.boardingGroup=String.valueOf((char)('A'+(ticket.passenger.passengerId%3)));
                return checkIns.saveAndFlush(created);
            });
            BoardingPass pass=new BoardingPass(); pass.checkIn=checkIn; pass.ticket=ticket;
            pass.boardingPassNumber="AVBP-"+UUID.randomUUID().toString().replace("-","").substring(0,16).toUpperCase(Locale.ROOT);
            pass.boardingGate=demoGate; pass.issuedAt=LocalDateTime.now();
            result.add(toView(boardingPasses.saveAndFlush(pass)));
        }
        return result;
    }

    @Transactional(readOnly=true)
    public List<BoardingPassView> myPasses(Long userId) {
        return boardingPasses.findByTicket_Booking_OwnerUser_UserIdOrderByIssuedAtDesc(userId).stream().map(this::toView).toList();
    }

    @Transactional(readOnly=true)
    public BoardingPassView myPass(Long passId, Long userId) {
        return toView(boardingPasses.findByBoardingPassIdAndTicket_Booking_OwnerUser_UserId(passId,userId)
                .orElseThrow(() -> notFound("Boarding pass not found.")));
    }

    @Transactional(readOnly=true)
    public List<AdminCheckInRecord> adminCheckIns(String pnr, String flightNumber) {
        String pnrFilter=pnr==null||pnr.isBlank()?null:pnr.trim();
        String flightFilter=flightNumber==null||flightNumber.isBlank()?null:flightNumber.trim();
        return checkIns.findAll().stream().filter(c -> c.ticket!=null)
                .filter(c -> pnrFilter==null || c.ticket.booking.pnrCode.equalsIgnoreCase(pnrFilter))
                .filter(c -> flightFilter==null || c.ticket.flight.flightNumber.equalsIgnoreCase(flightFilter))
                .map(c -> {
                    Ticket t=c.ticket; Flight f=t.flight;
                    BoardingPass p=boardingPasses.findByCheckIn_CheckinId(c.checkinId).orElse(null);
                    return new AdminCheckInRecord(c.checkinId,p==null?null:p.boardingPassId,t.booking.pnrCode,
                            t.ticketNumber,passengerName(t.passenger),f.flightNumber,f.departureAirport.airportCode,
                            f.departureAirport.city,f.arrivalAirport.airportCode,f.arrivalAirport.city,f.departureDatetime,
                            t.seat==null?t.seatNumberSnapshot:t.seat.seatNumber,
                            f.departureTerminal==null?"Terminal information unavailable":f.departureTerminal.terminalName,
                            p==null?null:p.boardingGate,c.checkinStatus,c.checkinDatetime,
                            p==null?null:p.boardingPassNumber,p==null?null:p.issuedAt);
                }).toList();
    }

    @Transactional(readOnly=true)
    public List<AdminManifestRow> manifest(Long flightId) {
        return tickets.findByFlight_FlightId(flightId).stream().map(t -> {
            CheckIn c=checkIns.findByTicket_TicketId(t.ticketId).orElse(null);
            BoardingPass p=c==null?null:boardingPasses.findByCheckIn_CheckinId(c.checkinId).orElse(null);
            return new AdminManifestRow(t.ticketId,t.booking.pnrCode,passengerName(t.passenger),t.ticketNumber,
                    t.seat==null?t.seatNumberSnapshot:t.seat.seatNumber,c==null?"Pending":c.checkinStatus,
                    p==null?null:p.boardingPassNumber,p==null?null:p.boardingGate);
        }).toList();
    }

    @Transactional
    public BoardingPassView updateGate(Long passId, String gate) {
        if(gate==null || gate.isBlank() || gate.trim().length()>32) throw bad("Enter a boarding gate of 1 to 32 characters.");
        BoardingPass pass=boardingPasses.findById(passId).orElseThrow(() -> notFound("Boarding pass not found."));
        pass.boardingGate=gate.trim(); return toView(boardingPasses.save(pass));
    }

    private BookingCheckInView view(Booking b, Long userId) {
        if(userId!=null) assertOwner(b,userId);
        String reason=eligibility(b);
        List<PassengerCheckInView> people=tickets.findByBooking_BookingId(b.bookingId).stream().map(t -> {
            CheckIn c=checkIns.findByTicket_TicketId(t.ticketId).orElse(null);
            BoardingPass p=c==null?null:boardingPasses.findByCheckIn_CheckinId(c.checkinId).orElse(null);
            boolean passengerEligible=t.seat!=null
                    && !"Cancelled".equalsIgnoreCase(t.ticketStatus)
                    && !"Used".equalsIgnoreCase(t.ticketStatus);
            boolean completed=c!=null && p!=null && "Completed".equalsIgnoreCase(c.checkinStatus);
            return new PassengerCheckInView(t.ticketId,passengerName(t.passenger),t.ticketNumber,
                    t.seat==null?t.seatNumberSnapshot:t.seat.seatNumber,passengerEligible,completed,
                    p==null?null:toView(p));
        }).toList();
        Flight f=b.tickets.stream().map(t->t.flight).filter(Objects::nonNull).findFirst().orElse(null);
        return new BookingCheckInView(b.bookingId,b.pnrCode,b.bookingStatus,f==null?null:f.flightId,
                f==null?null:f.flightNumber,f==null||f.departureAirport==null?null:f.departureAirport.airportCode,
                f==null||f.departureAirport==null?null:f.departureAirport.city,
                f==null||f.arrivalAirport==null?null:f.arrivalAirport.airportCode,
                f==null||f.arrivalAirport==null?null:f.arrivalAirport.city,f==null?null:f.departureDatetime,
                payments.existsByBooking_BookingIdAndPaymentStatusInIgnoreCase(b.bookingId,List.of("SUCCESS","Successful")),
                reason==null,reason==null?"Check-in is available.":reason,List.copyOf(people));
    }

    private String eligibility(Booking b) {
        if(!"Confirmed".equalsIgnoreCase(b.bookingStatus)) return "Only confirmed bookings can check in.";
        if(!payments.existsByBooking_BookingIdAndPaymentStatusInIgnoreCase(b.bookingId,List.of("SUCCESS","Successful"))) return "A successful payment is required before check-in.";
        Flight f=b.tickets.stream().map(t->t.flight).filter(Objects::nonNull).findFirst().orElse(null);
        if(f==null || f.departureDatetime==null) return "Flight departure details are unavailable.";
        if("Cancelled".equalsIgnoreCase(f.flightStatus) || "Departed".equalsIgnoreCase(f.flightStatus) || "Arrived".equalsIgnoreCase(f.flightStatus)) return "This flight is not eligible for check-in.";
        LocalDateTime now=LocalDateTime.now(), opens=f.departureDatetime.minusHours(openHours), closes=f.departureDatetime.minusHours(closeHours);
        if(now.isBefore(opens)) return "Check-in opens " + openHours + " hours before departure.";
        if(now.isAfter(closes)) return "Online check-in closes " + closeHours + " hour(s) before departure.";
        return null;
    }
    private BoardingPassView toView(BoardingPass p) {
        Ticket t=p.ticket; Flight f=t.flight; CheckIn c=p.checkIn;
        return new BoardingPassView(p.boardingPassId,p.boardingPassNumber,t.booking.pnrCode,t.ticketNumber,passengerName(t.passenger),
                f.flightNumber,f.departureAirport.airportCode,f.departureAirport.city,f.arrivalAirport.airportCode,f.arrivalAirport.city,
                f.departureDatetime,t.seat==null?t.seatNumberSnapshot:t.seat.seatNumber,
                f.departureTerminal==null?"Terminal information unavailable":f.departureTerminal.terminalName,
                p.boardingGate,c.checkinStatus,p.issuedAt);
    }
    private String passengerName(Passenger p){return String.join(" ",java.util.stream.Stream.of(p.firstName,p.middleName,p.lastName).filter(Objects::nonNull).filter(n->!n.isBlank()).toList());}
    private void assertOwner(Booking b,Long id){if(id!=null && (b.ownerUser==null || !id.equals(b.ownerUser.userId))) throw notFound("Booking not found.");}
    private ResponseStatusException notFound(String m){return new ResponseStatusException(HttpStatus.NOT_FOUND,m);}
    private ResponseStatusException conflict(String m){return new ResponseStatusException(HttpStatus.CONFLICT,m);}
    private ResponseStatusException bad(String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,m);}
}
