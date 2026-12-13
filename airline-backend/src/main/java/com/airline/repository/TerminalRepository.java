package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.Terminal;

public interface TerminalRepository
        extends JpaRepository<Terminal, Long> {
    long countByAirport_AirportId(Long airportId);
}
