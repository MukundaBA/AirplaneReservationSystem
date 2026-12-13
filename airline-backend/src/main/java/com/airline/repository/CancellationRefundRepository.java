package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.airline.entity.CancellationRefund;
import java.util.Optional;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

public interface CancellationRefundRepository
        extends JpaRepository<CancellationRefund, Long> {

    boolean existsByBooking_BookingId(Long bookingId);
    long countByBooking_BookingId(Long bookingId);
    Optional<CancellationRefund> findByBooking_BookingId(Long bookingId);

    @Query("select coalesce(sum(c.refundAmount), 0) from CancellationRefund c where c.cancellationDate >= :from and c.cancellationDate < :to and upper(c.refundStatus) in ('COMPLETED','SUCCESS','SUCCESSFUL','REFUNDED')")
    BigDecimal analyticsRefundTotal(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select year(c.cancellationDate), month(c.cancellationDate), sum(c.refundAmount) from CancellationRefund c where c.cancellationDate >= :from and c.cancellationDate < :to and upper(c.refundStatus) in ('COMPLETED','SUCCESS','SUCCESSFUL','REFUNDED') group by year(c.cancellationDate), month(c.cancellationDate) order by year(c.cancellationDate), month(c.cancellationDate)")
    List<Object[]> analyticsRefundsByMonth(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    java.util.List<CancellationRefund> findByCancellationDateGreaterThanEqualAndCancellationDateLessThanOrderByCancellationDateDesc(LocalDateTime from, LocalDateTime to);
}
