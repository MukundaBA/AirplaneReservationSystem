package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.CancellationRefund;
import java.util.Optional;

public interface CancellationRefundRepository
        extends JpaRepository<CancellationRefund, Long> {

    boolean existsByBooking_BookingId(Long bookingId);
    Optional<CancellationRefund> findByBooking_BookingId(Long bookingId);
}
