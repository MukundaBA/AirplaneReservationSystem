package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import java.math.BigDecimal;

import com.airline.entity.Baggage;

public interface BaggageRepository
        extends JpaRepository<Baggage, Long> {

    List<Baggage> findByTicket_Booking_OwnerUser_UserIdOrderByBaggageIdDesc(Long userId);
    List<Baggage> findByTicket_TicketId(Long ticketId);
    long countByTicket_TicketId(Long ticketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Baggage b where b.baggageId = :id")
    Optional<Baggage> findByIdForUpdate(@Param("id") Long id);

    @Query("select b.baggageType, count(b) from Baggage b where b.registeredAt >= :from and b.registeredAt < :to group by b.baggageType")
    List<Object[]> analyticsTypeCounts(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select b.baggageStatus, count(b) from Baggage b where b.registeredAt >= :from and b.registeredAt < :to group by b.baggageStatus")
    List<Object[]> analyticsStatusCounts(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select count(b) from Baggage b where b.registeredAt >= :from and b.registeredAt < :to")
    long analyticsRegistrationCount(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(b.excessFeeAmount), 0) from Baggage b where b.registeredAt >= :from and b.registeredAt < :to")
    BigDecimal analyticsExcessFees(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select count(b) from Baggage b where b.registeredAt >= :from and b.registeredAt < :to and upper(b.baggageStatus) = 'LOST'")
    long analyticsLostCount(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    List<Baggage> findByRegisteredAtGreaterThanEqualAndRegisteredAtLessThanOrderByRegisteredAtDesc(LocalDateTime from, LocalDateTime to);
}
