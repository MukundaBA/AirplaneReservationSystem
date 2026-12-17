package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.CheckIn;
import java.util.Optional;
import java.util.List;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CheckInRepository
        extends JpaRepository<CheckIn, Long> {

    boolean existsByTicket_TicketId(Long ticketId);
    long countByTicket_TicketId(Long ticketId);
    @Query("select count(c) from CheckIn c where c.ticket.booking.bookingId = :bookingId")
    long countByBookingId(@Param("bookingId") Long bookingId);
    Optional<CheckIn> findByTicket_TicketId(Long ticketId);

    @Query("select count(c) from CheckIn c where c.checkinDatetime >= :from and c.checkinDatetime < :to")
    long analyticsCount(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select c.checkinDatetime, count(c) from CheckIn c where c.checkinDatetime >= :from and c.checkinDatetime < :to group by c.checkinDatetime order by c.checkinDatetime")
    List<Object[]> analyticsByDate(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    List<CheckIn> findByCheckinDatetimeGreaterThanEqualAndCheckinDatetimeLessThanOrderByCheckinDatetimeDesc(LocalDateTime from, LocalDateTime to);
}
