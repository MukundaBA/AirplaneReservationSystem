package com.airline.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.BookingPassenger;
import com.airline.entity.BookingPassengerId;

public interface BookingPassengerRepository
        extends JpaRepository<BookingPassenger, BookingPassengerId> {

    List<BookingPassenger> findByBooking_BookingIdOrderByPassengerSequenceAsc(Long bookingId);

    boolean existsByBooking_BookingId(Long bookingId);
    long countByBooking_BookingId(Long bookingId);
    long countByPassenger_PassengerId(Long passengerId);
    long countByBooking_BookingIdAndPassenger_PassengerId(Long bookingId, Long passengerId);
}
