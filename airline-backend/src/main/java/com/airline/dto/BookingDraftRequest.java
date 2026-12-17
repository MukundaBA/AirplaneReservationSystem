package com.airline.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Positive;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BookingDraftRequest(LocalDateTime bookingDate, @Positive Long ownerUserId) {
}
