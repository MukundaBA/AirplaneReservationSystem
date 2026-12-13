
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

@Entity
@Table(name = "terminal")
public class Terminal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long terminalId;

    @ManyToOne
    @JoinColumn(name = "airport_id", nullable = false)
    public Airport airport;

    public String terminalName;
    public String terminalNumber;
    public String terminalType;

    @JsonIgnore
    @OneToMany(mappedBy = "departureTerminal")
    public List<Flight> departingFlights = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "arrivalTerminal")
    public List<Flight> arrivingFlights = new ArrayList<>();
}
