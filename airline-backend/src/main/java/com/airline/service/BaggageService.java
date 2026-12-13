package com.airline.service;

import static com.airline.dto.BaggageDtos.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.airline.entity.Baggage;
import com.airline.entity.BaggageItem;
import com.airline.entity.BaggageStatus;
import com.airline.entity.BaggageStatusHistory;
import com.airline.entity.Booking;
import com.airline.entity.BookingPassengerId;
import com.airline.entity.Passenger;
import com.airline.entity.Ticket;
import com.airline.repository.AuthUserRepository;
import com.airline.repository.BaggageItemRepository;
import com.airline.repository.BaggageRepository;
import com.airline.repository.BaggageStatusHistoryRepository;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.TicketRepository;

@Service
public class BaggageService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final BaggageRepository baggage;
    private final BaggageItemRepository items;
    private final BaggageStatusHistoryRepository history;
    private final BookingRepository bookings;
    private final BookingPassengerRepository bookingPassengers;
    private final TicketRepository tickets;
    private final AuthUserRepository users;

    @Value("${baggage.allowance.cabin-kg:7}") private BigDecimal cabinAllowance;
    @Value("${baggage.allowance.checked-kg:15}") private BigDecimal checkedAllowance;
    @Value("${baggage.excess-fee-per-kg:500}") private BigDecimal feePerKg;
    @Value("${baggage.max-cabin-kg:10}") private BigDecimal cabinMax;
    @Value("${baggage.max-checked-kg:32}") private BigDecimal checkedMax;

    public BaggageService(BaggageRepository baggage, BaggageItemRepository items,
            BaggageStatusHistoryRepository history, BookingRepository bookings,
            BookingPassengerRepository bookingPassengers, TicketRepository tickets,
            AuthUserRepository users) {
        this.baggage=baggage; this.items=items; this.history=history; this.bookings=bookings;
        this.bookingPassengers=bookingPassengers; this.tickets=tickets; this.users=users;
    }

    @PostConstruct
    void validatePolicy() {
        if(cabinAllowance==null || checkedAllowance==null || cabinMax==null || checkedMax==null || feePerKg==null
                || cabinAllowance.signum()<=0 || checkedAllowance.signum()<=0 || feePerKg.signum()<0
                || cabinMax.compareTo(cabinAllowance)<0 || checkedMax.compareTo(checkedAllowance)<0)
            throw new IllegalStateException("Baggage allowances, maximum weights, and fee configuration are invalid.");
        cabinAllowance=cabinAllowance.setScale(2,RoundingMode.HALF_UP);
        checkedAllowance=checkedAllowance.setScale(2,RoundingMode.HALF_UP);
        feePerKg=feePerKg.setScale(2,RoundingMode.HALF_UP);
        cabinMax=cabinMax.setScale(2,RoundingMode.HALF_UP);
        checkedMax=checkedMax.setScale(2,RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public List<BaggageView> mine(Long userId) {
        return baggage.findByTicket_Booking_OwnerUser_UserIdOrderByBaggageIdDesc(userId)
                .stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public BaggageBookingView booking(Long bookingId, Long userId) {
        Booking booking=bookings.findById(bookingId).orElseThrow(() -> notFound("Booking not found."));
        assertOwner(booking,userId);
        var flight=booking.tickets.stream().map(t -> t.flight).filter(Objects::nonNull).findFirst().orElse(null);
        List<BaggagePassengerView> passengers=tickets.findByBooking_BookingId(bookingId).stream().map(ticket -> {
            assertBookingTicketLink(booking,ticket);
            List<BaggageView> records=baggage.findByTicket_TicketId(ticket.ticketId).stream().map(this::view).toList();
            return new BaggagePassengerView(ticket.ticketId,ticket.passenger.passengerId,passengerName(ticket.passenger),
                    ticket.ticketNumber,ticket.ticketStatus,ticket.seat==null?ticket.seatNumberSnapshot:ticket.seat.seatNumber,records);
        }).toList();
        return new BaggageBookingView(booking.bookingId,booking.pnrCode,booking.bookingStatus,
                flight==null?null:flight.flightId,flight==null?null:flight.flightNumber,
                flight==null||flight.departureAirport==null?null:flight.departureAirport.airportCode,
                flight==null||flight.arrivalAirport==null?null:flight.arrivalAirport.airportCode,
                flight==null?null:flight.departureDatetime,cabinAllowance,checkedAllowance,feePerKg,
                cabinMax,checkedMax,List.copyOf(passengers));
    }

    @Transactional(readOnly = true)
    public BaggageQuoteView quote(BaggageRequest request, Long userId) {
        Ticket ticket=ownedTicket(request.ticketId(),userId,false);
        return quoteFor(ticket,category(request.baggageType()),weight(request.weight()));
    }

    @Transactional
    public BaggageView register(BaggageRequest request, Long userId) {
        Ticket ticket=ownedTicket(request.ticketId(),userId,true);
        String category=category(request.baggageType());
        BigDecimal amount=weight(request.weight());
        BaggageQuoteView quote=quoteFor(ticket,category,amount);
        Baggage record=new Baggage();
        record.ticket=ticket;
        record.baggageType=category;
        record.totalWeight=amount;
        record.baggageStatus=BaggageStatus.REGISTERED.name();
        record.baggageTag=generateTag();
        record.excessFeeAmount=quote.excessFeeAmount();
        record.registeredAt=LocalDateTime.now();
        record=baggage.saveAndFlush(record);

        BaggageItem item=new BaggageItem();
        item.baggage=record; item.baggageSequence=1; item.weight=amount;
        item.baggageCategory=category; item.baggageItemStatus=BaggageStatus.REGISTERED.name();
        items.save(item);
        record.statusHistory.add(addHistory(record,BaggageStatus.REGISTERED,"Baggage registered by customer",userId));
        return view(record);
    }

    @Transactional(readOnly = true)
    public List<BaggageHistoryView> tracking(Long baggageId, Long userId) {
        Baggage record=baggage.findById(baggageId).orElseThrow(() -> notFound("Baggage record not found."));
        assertOwner(record.ticket.booking,userId);
        return historyViews(record);
    }

    @Transactional(readOnly = true)
    public List<BaggageView> adminSearch(String pnr, String tag, String flightNumber, String status) {
        String pnrFilter=blankToNull(pnr), tagFilter=blankToNull(tag), flightFilter=blankToNull(flightNumber);
        String statusFilter=status==null||status.isBlank()?null:canonicalStatus(status).name();
        return baggage.findAll().stream()
                .filter(b -> pnrFilter==null || contains(b.ticket.booking.pnrCode,pnrFilter))
                .filter(b -> tagFilter==null || contains(b.baggageTag,tagFilter))
                .filter(b -> flightFilter==null || contains(b.ticket.flight.flightNumber,flightFilter))
                .filter(b -> statusFilter==null || canonicalStatus(b.baggageStatus).name().equals(statusFilter))
                .map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public BaggageSummary summary() {
        List<Baggage> records=baggage.findAll();
        long lost=records.stream().filter(b -> canonicalStatus(b.baggageStatus)==BaggageStatus.LOST).count();
        long delivered=records.stream().filter(b -> canonicalStatus(b.baggageStatus)==BaggageStatus.DELIVERED).count();
        BigDecimal weight=records.stream().map(b -> zero(b.totalWeight)).reduce(ZERO,BigDecimal::add);
        BigDecimal fees=records.stream().map(b -> zero(b.excessFeeAmount)).reduce(ZERO,BigDecimal::add);
        return new BaggageSummary(records.size(),lost,delivered,weight.setScale(2,RoundingMode.HALF_UP),fees.setScale(2,RoundingMode.HALF_UP));
    }

    @Transactional(readOnly = true)
    public List<BaggageHistoryView> adminTracking(Long baggageId) {
        Baggage record=baggage.findById(baggageId).orElseThrow(() -> notFound("Baggage record not found."));
        return historyViews(record);
    }

    @Transactional
    public BaggageView updateStatus(Long baggageId, String requested, String note, Long adminUserId) {
        Baggage record=baggage.findByIdForUpdate(baggageId).orElseThrow(() -> notFound("Baggage record not found."));
        BaggageStatus current=canonicalStatus(record.baggageStatus);
        BaggageStatus next=canonicalStatus(requested);
        if (!allowedNext(current).contains(next))
            throw conflict("Invalid baggage status transition from "+current+" to "+next+".");
        if(!history.existsByBaggage_BaggageId(record.baggageId))
            addHistory(record,current,"Initial status from an existing baggage record",null);
        record.baggageStatus=next.name();
        baggage.save(record);
        BaggageStatusHistory entry=addHistory(record,next,trimNote(note),adminUserId);
        record.statusHistory.add(entry);
        List<BaggageItem> baggageItems=items.findByBaggage_BaggageId(baggageId);
        baggageItems.forEach(item -> item.baggageItemStatus=next.name());
        items.saveAll(baggageItems);
        return view(record);
    }

    private BaggageQuoteView quoteFor(Ticket ticket, String category, BigDecimal weight) {
        BigDecimal allowance=allowance(category), max=maxWeight(category);
        if (weight.compareTo(max)>0) throw bad("A single "+category.toLowerCase(Locale.ROOT)+" bag cannot exceed "+max.stripTrailingZeros().toPlainString()+" kg.");
        List<Baggage> existing=baggage.findByTicket_TicketId(ticket.ticketId).stream()
                .filter(b -> displayCategory(b.baggageType).equals(category)).toList();
        BigDecimal registered=existing.stream().map(b -> zero(b.totalWeight)).reduce(ZERO,BigDecimal::add);
        BigDecimal charged=existing.stream().map(b -> zero(b.excessFeeAmount)).reduce(ZERO,BigDecimal::add);
        BigDecimal after=registered.add(weight).setScale(2,RoundingMode.HALF_UP);
        BigDecimal excessAfter=after.subtract(allowance).max(ZERO).setScale(2,RoundingMode.HALF_UP);
        BigDecimal feeDue=excessAfter.multiply(feePerKg).setScale(2,RoundingMode.HALF_UP).subtract(charged).max(ZERO).setScale(2,RoundingMode.HALF_UP);
        BigDecimal chargedWeight=feePerKg.signum()==0?ZERO:feeDue.divide(feePerKg,2,RoundingMode.HALF_UP);
        return new BaggageQuoteView(ticket.ticketId,category,weight,allowance,registered.setScale(2,RoundingMode.HALF_UP),
                after,excessAfter,chargedWeight,feePerKg.setScale(2,RoundingMode.HALF_UP),charged.setScale(2,RoundingMode.HALF_UP),feeDue,max);
    }

    private Ticket ownedTicket(Long ticketId, Long userId, boolean lock) {
        Ticket ticket=(lock?tickets.findByIdForUpdate(ticketId):tickets.findById(ticketId))
                .orElseThrow(() -> notFound("Ticket not found."));
        if(ticket.booking==null || ticket.booking.ownerUser==null || !userId.equals(ticket.booking.ownerUser.userId))
            throw notFound("Ticket not found.");
        if(!"Confirmed".equalsIgnoreCase(ticket.booking.bookingStatus)) throw conflict("Baggage is available only for confirmed bookings.");
        if("Cancelled".equalsIgnoreCase(ticket.booking.bookingStatus) || "Cancelled".equalsIgnoreCase(ticket.ticketStatus))
            throw conflict("Baggage cannot be registered for a cancelled booking or ticket.");
        if(ticket.passenger==null || ticket.flight==null || ticket.flight.flightId==null)
            throw bad("The ticket must be associated with a passenger and flight.");
        BookingPassengerId link=new BookingPassengerId(); link.booking=ticket.booking.bookingId; link.passenger=ticket.passenger.passengerId;
        if(!bookingPassengers.existsById(link)) throw bad("Ticket passenger is not associated with this booking.");
        return ticket;
    }

    private void assertBookingTicketLink(Booking booking, Ticket ticket) {
        if(ticket.booking==null || !booking.bookingId.equals(ticket.booking.bookingId) || ticket.passenger==null || ticket.flight==null)
            throw bad("Booking contains a ticket with incomplete passenger or flight relationships.");
        BookingPassengerId link=new BookingPassengerId(); link.booking=booking.bookingId; link.passenger=ticket.passenger.passengerId;
        if(!bookingPassengers.existsById(link)) throw bad("Ticket passenger is not associated with this booking.");
    }

    private BaggageView view(Baggage record) {
        Ticket ticket=record.ticket; Booking booking=ticket.booking; var flight=ticket.flight;
        String category=displayCategory(record.baggageType);
        BigDecimal allowed=allowanceOrZero(category);
        List<Baggage> sameType=baggage.findByTicket_TicketId(ticket.ticketId).stream()
                .filter(b -> displayCategory(b.baggageType).equals(category)).toList();
        BigDecimal registered=sameType.stream().map(b -> zero(b.totalWeight)).reduce(ZERO,BigDecimal::add).setScale(2,RoundingMode.HALF_UP);
        BigDecimal excess=registered.subtract(allowed).max(ZERO).setScale(2,RoundingMode.HALF_UP);
        return new BaggageView(record.baggageId,record.baggageTag,booking.bookingId,booking.pnrCode,booking.bookingStatus,
                ticket.ticketId,ticket.ticketNumber,ticket.passenger.passengerId,passengerName(ticket.passenger),
                flight.flightNumber,flight.departureAirport==null?null:flight.departureAirport.airportCode,
                flight.arrivalAirport==null?null:flight.arrivalAirport.airportCode,flight.departureDatetime,
                category,record.totalWeight,allowed,registered,excess,feePerKg,zero(record.excessFeeAmount),
                displayStatus(record.baggageStatus),record.registeredAt,historyViews(record));
    }

    private List<BaggageHistoryView> historyViews(Baggage record) {
        List<BaggageStatusHistory> rows=history.findByBaggage_BaggageIdOrderByUpdatedAtAscHistoryIdAsc(record.baggageId);
        if(rows.isEmpty()) return List.of(new BaggageHistoryView(null,displayStatus(record.baggageStatus),record.registeredAt,
                "Existing baggage status",null,null));
        return rows.stream().map(row -> new BaggageHistoryView(row.historyId,displayStatus(row.status),row.updatedAt,row.note,
                row.updatedBy==null?null:row.updatedBy.fullName,row.updatedBy==null?null:row.updatedBy.role)).toList();
    }

    private BaggageStatusHistory addHistory(Baggage record, BaggageStatus status, String note, Long userId) {
        BaggageStatusHistory row=new BaggageStatusHistory(); row.baggage=record; row.status=status.name();
        row.updatedAt=LocalDateTime.now(); row.note=note;
        if(userId!=null) row.updatedBy=users.findById(userId).orElse(null);
        return history.save(row);
    }

    private Set<BaggageStatus> allowedNext(BaggageStatus current) {
        return switch(current) {
            case REGISTERED -> Set.of(BaggageStatus.CHECKED_IN,BaggageStatus.LOST);
            case CHECKED_IN -> Set.of(BaggageStatus.SECURITY_CLEARED,BaggageStatus.LOST);
            case SECURITY_CLEARED -> Set.of(BaggageStatus.LOADED,BaggageStatus.LOST);
            case LOADED -> Set.of(BaggageStatus.IN_TRANSIT,BaggageStatus.LOST);
            case IN_TRANSIT -> Set.of(BaggageStatus.ARRIVED,BaggageStatus.LOST);
            case ARRIVED -> Set.of(BaggageStatus.DELIVERED,BaggageStatus.LOST);
            case DELIVERED, LOST -> Set.of();
        };
    }

    private BaggageStatus canonicalStatus(String value) {
        if(value==null || value.isBlank()) return BaggageStatus.REGISTERED;
        String normalized=value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch(normalized) {
            case "TAGGED" -> BaggageStatus.REGISTERED;
            case "ACCEPTED" -> BaggageStatus.CHECKED_IN;
            case "HELD" -> BaggageStatus.SECURITY_CLEARED;
            default -> {
                try { yield BaggageStatus.valueOf(normalized); }
                catch(IllegalArgumentException exception) { throw bad("Unknown baggage status: "+value+"."); }
            }
        };
    }

    private String displayStatus(String value) { return canonicalStatus(value).name(); }
    private String category(String value) {
        if(value==null) throw bad("Select Cabin or Checked baggage.");
        String normalized=value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch(normalized) {
            case "CABIN" -> "Cabin";
            case "CHECKED", "CHECKED_IN", "CHECKED_BAGGAGE" -> "Checked";
            default -> throw bad("Baggage category must be Cabin or Checked.");
        };
    }
    private String displayCategory(String value) {
        if(value==null) return "Checked";
        return value.equalsIgnoreCase("Cabin")?"Cabin":value.equalsIgnoreCase("Special")?"Special":"Checked";
    }
    private BigDecimal allowance(String category) { return category.equals("Cabin")?cabinAllowance:checkedAllowance; }
    private BigDecimal allowanceOrZero(String category) { return category.equals("Special")?ZERO:allowance(category); }
    private BigDecimal maxWeight(String category) { return category.equals("Cabin")?cabinMax:checkedMax; }
    private BigDecimal weight(BigDecimal value) {
        if(value==null || value.signum()<=0) throw bad("Baggage weight must be greater than 0 kg.");
        try { return value.setScale(2,RoundingMode.UNNECESSARY); }
        catch(ArithmeticException exception) { throw bad("Baggage weight supports at most two decimal places."); }
    }
    private BigDecimal zero(BigDecimal value) { return value==null?ZERO:value; }
    private String generateTag() { return "AVBG-"+UUID.randomUUID().toString().replace("-","").substring(0,20).toUpperCase(Locale.ROOT); }
    private String passengerName(Passenger p) { return String.join(" ",java.util.stream.Stream.of(p.firstName,p.middleName,p.lastName).filter(Objects::nonNull).filter(s -> !s.isBlank()).toList()); }
    private void assertOwner(Booking booking,Long userId) {
        if(booking==null || booking.ownerUser==null || userId==null || !userId.equals(booking.ownerUser.userId)) throw notFound("Booking not found.");
    }
    private boolean contains(String source,String value) { return source!=null && source.toLowerCase(Locale.ROOT).contains(value.toLowerCase(Locale.ROOT)); }
    private String blankToNull(String value) { return value==null||value.isBlank()?null:value.trim(); }
    private String trimNote(String note) { return note==null||note.isBlank()?null:note.trim().substring(0,Math.min(240,note.trim().length())); }
    private ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND,message); }
    private ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT,message); }
    private ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,message); }
}
