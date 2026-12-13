
package com.airline.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "ticket",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = "ticket_number"),
        @UniqueConstraint(columnNames = {"flight_id", "seat_id"})
    }
)
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long ticketId;

    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = false)
    public Booking booking;

    @ManyToOne
    @JoinColumn(name = "passenger_id", nullable = false)
    public Passenger passenger;

    @ManyToOne
    @JoinColumn(name = "flight_id", nullable = false)
    public Flight flight;

    @ManyToOne
    @JoinColumn(name = "seat_id")
    public Seat seat;

    @Column(length = 16)
    public String seatNumberSnapshot;

    @Column(unique = true)
    public String ticketNumber;

    public LocalDateTime issueDate;
    public String ticketStatus;
    public BigDecimal fareAmount;

    @JsonIgnore
    @OneToMany(mappedBy = "ticket")
    public java.util.List<Baggage> baggageRecords =
        new java.util.ArrayList<>();

    @JsonIgnore
    @OneToOne(mappedBy = "ticket")
    public CheckIn checkIn;
}
