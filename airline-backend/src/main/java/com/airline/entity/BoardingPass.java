package com.airline.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name="boarding_pass")
public class BoardingPass {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long boardingPassId;
    @Column(unique=true,nullable=false,length=40) public String boardingPassNumber;
    @OneToOne @JoinColumn(name="checkin_id",unique=true,nullable=false) public CheckIn checkIn;
    @OneToOne @JoinColumn(name="ticket_id",unique=true,nullable=false) public Ticket ticket;
    @Column(length=32) public String boardingGate;
    public LocalDateTime issuedAt;
}
