package com.airline.repository;

import java.util.List;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.airline.entity.Ticket;
import jakarta.persistence.LockModeType;

public interface TicketRepository
        extends JpaRepository<Ticket, Long> {

    List<Ticket> findByFlight_FlightId(Long flightId);

    List<Ticket> findByFlight_FlightIdAndSeatIsNotNull(Long flightId);

    List<Ticket> findByBooking_BookingId(Long bookingId);
    long countByBooking_BookingId(Long bookingId);
    long countByPassenger_PassengerId(Long passengerId);
    long countByFlight_FlightId(Long flightId);
    long countBySeat_SeatId(Long seatId);
    long countByBooking_BookingIdAndPassenger_PassengerId(Long bookingId, Long passengerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.booking.bookingId = :bookingId order by t.ticketId")
    List<Ticket> findByBookingIdForUpdate(@Param("bookingId") Long bookingId);

    boolean existsByBooking_BookingIdAndPassenger_PassengerId(Long bookingId, Long passengerId);

    boolean existsByTicketNumber(String ticketNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.ticketId = :ticketId")
    Optional<Ticket> findByIdForUpdate(@Param("ticketId") Long ticketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.flight.flightId = :flightId and t.seat.seatId = :seatId")
    Optional<Ticket> findByFlightAndSeatForUpdate(
            @Param("flightId") Long flightId,
            @Param("seatId") Long seatId);

    @Query("select t.flight.flightId, count(distinct t.passenger.passengerId), count(distinct t.ticketId) from Ticket t where t.flight.departureDatetime >= :from and t.flight.departureDatetime < :to and t.seat is not null and (t.ticketStatus is null or upper(t.ticketStatus) <> 'CANCELLED') group by t.flight.flightId")
    List<Object[]> analyticsOccupancy(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select count(t) from Ticket t where t.issueDate >= :from and t.issueDate < :to")
    long analyticsTicketCount(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    List<Ticket> findByFlight_DepartureDatetimeGreaterThanEqualAndFlight_DepartureDatetimeLessThanOrderByFlight_FlightNumberAsc(
            LocalDateTime from, LocalDateTime to);
}
