package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.Baggage;

public interface BaggageRepository
        extends JpaRepository<Baggage, Long> {
}