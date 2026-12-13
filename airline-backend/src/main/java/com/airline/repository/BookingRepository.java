package com.airline.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;

import com.airline.entity.Booking;
import java.util.List;
import java.time.LocalDateTime;

public interface BookingRepository
        extends JpaRepository<Booking, Long> {

    boolean existsByPnrCode(String pnrCode);

    Optional<Booking> findByPnrCodeIgnoreCase(String pnrCode);
    List<Booking> findByOwnerUser_UserIdOrderByBookingDateDesc(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.bookingId = :bookingId")
    Optional<Booking> findByIdForUpdate(@Param("bookingId") Long bookingId);

    @Query("select upper(b.bookingStatus), count(b) from Booking b where b.bookingDate >= :from and b.bookingDate < :to group by upper(b.bookingStatus)")
    List<Object[]> analyticsStatusCounts(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select b.bookingDate, count(b) from Booking b where b.bookingDate >= :from and b.bookingDate < :to group by b.bookingDate order by b.bookingDate")
    List<Object[]> analyticsBookingDates(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select b.bookingDate, count(bp.passenger.passengerId) from BookingPassenger bp join bp.booking b where b.bookingDate >= :from and b.bookingDate < :to group by b.bookingDate order by b.bookingDate")
    List<Object[]> analyticsPassengerBookingDates(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select f.flightNumber, concat(concat(f.departureAirport.airportCode, '-'), f.arrivalAirport.airportCode), count(distinct b.bookingId), count(distinct t.passenger.passengerId) from Ticket t join t.booking b join t.flight f where b.bookingDate >= :from and b.bookingDate < :to and (t.ticketStatus is null or upper(t.ticketStatus) <> 'CANCELLED') group by f.flightId, f.flightNumber, f.departureAirport.airportCode, f.arrivalAirport.airportCode order by count(distinct b.bookingId) desc")
    List<Object[]> analyticsBookingsByFlight(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    List<Booking> findByBookingDateGreaterThanEqualAndBookingDateLessThanOrderByBookingDateDesc(LocalDateTime from, LocalDateTime to);
}
