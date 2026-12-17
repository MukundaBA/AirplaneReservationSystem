package com.airline.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.airline.entity.BookingPassenger;
import com.airline.entity.BookingPassengerId;

public interface BookingPassengerRepository
        extends JpaRepository<BookingPassenger, BookingPassengerId> {

    List<BookingPassenger> findByBooking_BookingIdOrderByPassengerSequenceAsc(Long bookingId);

    boolean existsByBooking_BookingId(Long bookingId);
    @Query("select count(bp) from BookingPassenger bp " +
            "where bp.booking.bookingId = :bookingId and bp.passengerSequence = :sequence " +
            "and (:excludedPassengerId is null or bp.passenger.passengerId <> :excludedPassengerId)")
    long countSequenceConflicts(
            @Param("bookingId") Long bookingId,
            @Param("sequence") Integer sequence,
            @Param("excludedPassengerId") Long excludedPassengerId);
    long countByBooking_BookingId(Long bookingId);
    long countByPassenger_PassengerId(Long passengerId);
    long countByBooking_BookingIdAndPassenger_PassengerId(Long bookingId, Long passengerId);
}
