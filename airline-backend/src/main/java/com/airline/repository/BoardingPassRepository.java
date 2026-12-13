package com.airline.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.airline.entity.BoardingPass;

public interface BoardingPassRepository extends JpaRepository<BoardingPass,Long> {
    long countByTicket_TicketId(Long ticketId);
    Optional<BoardingPass> findByCheckIn_CheckinId(Long checkInId);
    List<BoardingPass> findByTicket_Booking_OwnerUser_UserIdOrderByIssuedAtDesc(Long userId);
    Optional<BoardingPass> findByBoardingPassIdAndTicket_Booking_OwnerUser_UserId(Long id, Long userId);
}
