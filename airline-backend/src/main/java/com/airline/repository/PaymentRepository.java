package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import com.airline.entity.Payment;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {
    long countByBooking_BookingId(Long bookingId);
    List<Payment> findByBooking_BookingIdOrderByPaymentDateDesc(Long bookingId);
    List<Payment> findByBooking_OwnerUser_UserIdOrderByPaymentDateDesc(Long userId);
    boolean existsByBooking_BookingIdAndPaymentStatusInIgnoreCase(Long bookingId, java.util.Collection<String> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.booking.bookingId = :bookingId and upper(p.paymentStatus) in ('SUCCESS','SUCCESSFUL')")
    List<Payment> findSuccessfulForUpdate(@Param("bookingId") Long bookingId);

    @Query("select count(p) from Payment p where p.paymentDate >= :from and p.paymentDate < :to and upper(p.paymentStatus) in ('SUCCESS','SUCCESSFUL','REFUNDED')")
    long analyticsSuccessfulCount(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(p.paymentAmount), 0) from Payment p where p.paymentDate >= :from and p.paymentDate < :to and upper(p.paymentStatus) in ('SUCCESS','SUCCESSFUL','REFUNDED')")
    BigDecimal analyticsGrossRevenue(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select upper(p.paymentStatus), count(p) from Payment p where p.paymentDate >= :from and p.paymentDate < :to group by upper(p.paymentStatus)")
    List<Object[]> analyticsStatusCounts(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select coalesce(upper(p.paymentMethod), 'UNKNOWN'), count(p) from Payment p where p.paymentDate >= :from and p.paymentDate < :to group by coalesce(upper(p.paymentMethod), 'UNKNOWN')")
    List<Object[]> analyticsMethodCounts(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select year(p.paymentDate), month(p.paymentDate), sum(p.paymentAmount) from Payment p where p.paymentDate >= :from and p.paymentDate < :to and upper(p.paymentStatus) in ('SUCCESS','SUCCESSFUL','REFUNDED') group by year(p.paymentDate), month(p.paymentDate) order by year(p.paymentDate), month(p.paymentDate)")
    List<Object[]> analyticsGrossByMonth(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    List<Payment> findByPaymentDateGreaterThanEqualAndPaymentDateLessThanOrderByPaymentDateDesc(LocalDateTime from, LocalDateTime to);
}
