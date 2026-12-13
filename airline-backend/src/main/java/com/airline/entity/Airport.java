package com.airline.entity;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "airport")
public class Airport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long airportId;

    @Column(unique = true)
    public String airportCode;

    public String airportName;
    public String city;
    public String state;
    public String country;

    @JsonIgnore
    @OneToMany(mappedBy = "airport")
    public List<Terminal> terminals = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "departureAirport")
    public List<Flight> departureFlights = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "arrivalAirport")
    public List<Flight> arrivalFlights = new ArrayList<>();
}
