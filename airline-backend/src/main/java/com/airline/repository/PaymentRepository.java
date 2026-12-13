package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import com.airline.entity.Payment;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {
    List<Payment> findByBooking_BookingIdOrderByPaymentDateDesc(Long bookingId);
    List<Payment> findByBooking_OwnerUser_UserIdOrderByPaymentDateDesc(Long userId);
    boolean existsByBooking_BookingIdAndPaymentStatusInIgnoreCase(Long bookingId, java.util.Collection<String> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.booking.bookingId = :bookingId and upper(p.paymentStatus) in ('SUCCESS','SUCCESSFUL')")
    List<Payment> findSuccessfulForUpdate(@Param("bookingId") Long bookingId);
}
