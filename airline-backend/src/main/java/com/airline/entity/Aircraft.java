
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
@Table(name = "aircraft")
public class Aircraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long aircraftId;

    @Column(unique = true)
    public String registrationNumber;

    public String aircraftModel;
    public String manufacturer;
    public Integer manufacturingYear;
    public Integer seatingCapacity;

    @JsonIgnore
    @OneToMany(mappedBy = "aircraft")
    public List<Seat> seats = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "aircraft")
    public List<Flight> flights = new ArrayList<>();
}
