
package com.airline.entity;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "passenger")
public class Passenger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long passengerId;

    public String firstName;
    public String middleName;
    public String lastName;

    public LocalDate dateOfBirth;

    public String gender;

    public String street;
    public String city;
    public String state;
    public String postalCode;
    public String country;

    public String passportNumber;

    @ElementCollection
    @CollectionTable(
        name = "passenger_phones",
        joinColumns = @JoinColumn(name = "passenger_id")
    )
    @Column(name = "phone_number")
    public Set<String> phoneNumbers = new HashSet<>();

    @ElementCollection
    @CollectionTable(
        name = "passenger_emails",
        joinColumns = @JoinColumn(name = "passenger_id")
    )
    @Column(name = "email_address")
    public Set<String> emailAddresses = new HashSet<>();

    @Transient
    public Integer getAge() {
        if (dateOfBirth == null) return null;

        return Period.between(
            dateOfBirth,
            LocalDate.now()
        ).getYears();
    }

    @JsonIgnore
    @OneToMany(mappedBy = "passenger")
    public List<BookingPassenger> bookings = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "passenger")
    public List<Ticket> tickets = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "passenger")
    public List<Notification> notifications = new ArrayList<>();
}
