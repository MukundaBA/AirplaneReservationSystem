
package com.airline.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "cancellation_refund")
public class CancellationRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long cancellationId;

    @OneToOne
    @JoinColumn(name = "booking_id", unique = true, nullable = false)
    public Booking booking;

    public LocalDateTime cancellationDate;
    public String cancellationReason;
    public BigDecimal refundAmount;
    public String refundStatus;
}
