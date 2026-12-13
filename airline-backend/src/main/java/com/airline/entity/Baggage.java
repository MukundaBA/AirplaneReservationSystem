
package com.airline.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "baggage")
public class Baggage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long baggageId;

    @ManyToOne
    @JoinColumn(name = "ticket_id", nullable = false)
    public Ticket ticket;

    public String baggageType;
    public BigDecimal totalWeight;
    public String baggageStatus;

    @Column(unique = true, length = 40)
    public String baggageTag;

    @Column(precision = 12, scale = 2)
    public BigDecimal excessFeeAmount;

    public LocalDateTime registeredAt;

    @JsonIgnore
    @OneToMany(mappedBy = "baggage",
               cascade = CascadeType.ALL,
               orphanRemoval = true)
    public List<BaggageItem> baggageItems = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "baggage", cascade = CascadeType.ALL, orphanRemoval = true)
    public List<BaggageStatusHistory> statusHistory = new ArrayList<>();
}
