package com.airline.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.BookingPassenger;
import com.airline.entity.BookingPassengerId;

public interface BookingPassengerRepository
        extends JpaRepository<BookingPassenger, BookingPassengerId> {

    List<BookingPassenger> findByBooking_BookingIdOrderByPassengerSequenceAsc(Long bookingId);

    boolean existsByBooking_BookingId(Long bookingId);
}
