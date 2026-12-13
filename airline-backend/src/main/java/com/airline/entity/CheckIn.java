
package com.airline.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "check_in")
public class CheckIn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long checkinId;

    @OneToOne
    @JoinColumn(name = "ticket_id", unique = true, nullable = false)
    public Ticket ticket;

    public LocalDateTime checkinDatetime;
    public String checkinMethod;
    public String checkinStatus;
    public String boardingGroup;
}
