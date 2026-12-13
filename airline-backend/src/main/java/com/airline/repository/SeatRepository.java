package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.Seat;

public interface SeatRepository
        extends JpaRepository<Seat, Long> {
}