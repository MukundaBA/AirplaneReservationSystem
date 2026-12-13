package com.airline.repository;

import com.airline.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {
    long countByPassenger_PassengerId(Long passengerId);
    long countByBooking_BookingId(Long bookingId);
    long countByBooking_BookingIdAndPassenger_PassengerId(Long bookingId, Long passengerId);
}
