package com.airline.repository;

import java.util.List;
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
}
