
package com.airline.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;

@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long bookingId;

    @Column(unique = true, nullable = false)
    public String pnrCode;

    public LocalDateTime bookingDate;
    public String bookingStatus;
    public BigDecimal totalAmount;

    @ManyToOne
    @JoinColumn(name = "owner_user_id")
    public AuthUser ownerUser;

    @JsonIgnore
    @OneToMany(mappedBy = "booking")
    public List<BookingPassenger> passengers = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "booking")
    public List<Ticket> tickets = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "booking")
    public List<Payment> payments = new ArrayList<>();

    @JsonIgnore
    @OneToOne(mappedBy = "booking")
    public CancellationRefund cancellationRefund;

    @JsonIgnore
    @OneToMany(mappedBy = "booking")
    public List<Notification> notifications = new ArrayList<>();
}
