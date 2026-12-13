
package com.airline.entity;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "seat",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"aircraft_id", "seat_number"}
    )
)
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long seatId;

    @ManyToOne
    @JoinColumn(name = "aircraft_id", nullable = false)
    public Aircraft aircraft;

    public String seatNumber;
    public String seatClass;
    public String seatType;

    @JsonIgnore
    @OneToMany(mappedBy = "seat")
    public List<Ticket> tickets = new ArrayList<>();
}
