package com.airline.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;

import com.airline.entity.Booking;
import java.util.List;

public interface BookingRepository
        extends JpaRepository<Booking, Long> {

    boolean existsByPnrCode(String pnrCode);

    Optional<Booking> findByPnrCodeIgnoreCase(String pnrCode);
    List<Booking> findByOwnerUser_UserIdOrderByBookingDateDesc(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.bookingId = :bookingId")
    Optional<Booking> findByIdForUpdate(@Param("bookingId") Long bookingId);
}
