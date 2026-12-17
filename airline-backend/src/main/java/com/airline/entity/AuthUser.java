package com.airline.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "app_user", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class AuthUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long userId;
    @Column(nullable = false, length = 160) public String fullName;
    @Column(nullable = false, length = 254) public String email;
    @JsonIgnore @Column(nullable = false, length = 32) public String phoneNumber;
    @JsonIgnore @Column(nullable = false) public String passwordHash;
    @JsonIgnore @Column(nullable = false, length = 16) public String role;
    @JsonIgnore @OneToOne @JoinColumn(name = "passenger_id", unique = true) public Passenger passenger;
}
