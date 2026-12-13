
package com.airline.entity;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "flight")
public class Flight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long flightId;

    @ManyToOne
    @JoinColumn(name = "aircraft_id", nullable = false)
    public Aircraft aircraft;

    @ManyToOne
    @JoinColumn(name = "departure_airport_id", nullable = false)
    public Airport departureAirport;

    @ManyToOne
    @JoinColumn(name = "arrival_airport_id", nullable = false)
    public Airport arrivalAirport;

    @ManyToOne
    @JoinColumn(name = "departure_terminal_id")
    public Terminal departureTerminal;

    @ManyToOne
    @JoinColumn(name = "arrival_terminal_id")
    public Terminal arrivalTerminal;

    public String flightNumber;

    @Column(precision = 12, scale = 2)
    public BigDecimal baseFare;

    public LocalDateTime departureDatetime;
    public LocalDateTime arrivalDatetime;

    public String flightStatus;

    @Transient
    public Long getFlightDurationMinutes() {
        if (departureDatetime == null || arrivalDatetime == null)
            return null;

        return Duration.between(
            departureDatetime,
            arrivalDatetime
        ).toMinutes();
    }

    @JsonIgnore
    @OneToMany(mappedBy = "flight")
    public List<Ticket> tickets = new ArrayList<>();
}
