package com.airline.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.airline.entity.Seat;
import jakarta.persistence.LockModeType;

public interface SeatRepository
        extends JpaRepository<Seat, Long> {

    long countByAircraft_AircraftId(Long aircraftId);

    List<Seat> findByAircraft_AircraftIdOrderBySeatNumberAsc(Long aircraftId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.seatId = :seatId")
    Optional<Seat> findByIdForUpdate(@Param("seatId") Long seatId);

    @Query("select s.aircraft.aircraftId, count(s) from Seat s group by s.aircraft.aircraftId")
    List<Object[]> analyticsSeatsByAircraft();
}
