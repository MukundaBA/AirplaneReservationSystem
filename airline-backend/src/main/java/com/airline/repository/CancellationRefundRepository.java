package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.CancellationRefund;

public interface CancellationRefundRepository
        extends JpaRepository<CancellationRefund, Long> {
}