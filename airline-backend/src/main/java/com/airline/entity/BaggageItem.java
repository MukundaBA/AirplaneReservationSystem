
package com.airline.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "baggage_item")
@IdClass(BaggageItemId.class)
public class BaggageItem {

    @Id
    @ManyToOne
    @JoinColumn(name = "baggage_id", nullable = false)
    public Baggage baggage;

    @Id
    @Column(name = "baggage_sequence")
    public Integer baggageSequence;

    public BigDecimal weight;
    public String baggageCategory;
    public String baggageItemStatus;
}
