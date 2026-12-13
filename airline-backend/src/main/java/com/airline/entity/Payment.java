
package com.airline.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Column;

@Entity
@Table(name = "payment")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long paymentId;

    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = false)
    public Booking booking;

    public LocalDateTime paymentDate;
    public BigDecimal paymentAmount;
    public String paymentMethod;
    public String paymentStatus;
    @Column(unique = true)
    public String transactionReference;
}
