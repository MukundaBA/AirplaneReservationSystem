package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.CheckIn;

public interface CheckInRepository
        extends JpaRepository<CheckIn, Long> {
}