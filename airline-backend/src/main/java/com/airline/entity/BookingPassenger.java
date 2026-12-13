
package com.airline.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "booking_passenger")
@IdClass(BookingPassengerId.class)
public class BookingPassenger {

    @Id
    @ManyToOne
    @JoinColumn(name = "booking_id")
    public Booking booking;

    @Id
    @ManyToOne
    @JoinColumn(name = "passenger_id")
    public Passenger passenger;

    public Integer passengerSequence;
    public String passengerType;
    public String specialRequest;
}
