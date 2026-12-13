package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.CheckIn;
import java.util.Optional;

public interface CheckInRepository
        extends JpaRepository<CheckIn, Long> {

    boolean existsByTicket_TicketId(Long ticketId);
    Optional<CheckIn> findByTicket_TicketId(Long ticketId);
}
