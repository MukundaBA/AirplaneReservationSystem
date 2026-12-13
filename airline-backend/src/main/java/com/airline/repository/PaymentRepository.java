package com.airline.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.airline.entity.Payment;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {
}