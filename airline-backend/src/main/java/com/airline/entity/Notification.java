
package com.airline.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long notificationId;

    @ManyToOne
    @JoinColumn(name = "passenger_id", nullable = false)
    public Passenger passenger;

    @ManyToOne
    @JoinColumn(name = "booking_id")
    public Booking booking;

    public String notificationType;

    @Column(columnDefinition = "TEXT")
    public String notificationMessage;

    public LocalDateTime notificationDate;
    public String notificationStatus;
    public String deliveryMethod;
}
