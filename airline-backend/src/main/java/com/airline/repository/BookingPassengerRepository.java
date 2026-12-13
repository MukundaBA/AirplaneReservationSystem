package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.BookingPassenger;
import com.airline.entity.BookingPassengerId;

public interface BookingPassengerRepository
        extends JpaRepository<BookingPassenger, BookingPassengerId> {
}