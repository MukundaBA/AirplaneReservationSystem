package com.airline.dto;

import jakarta.validation.constraints.Positive;

public record BookingOwnerRequest(@Positive Long ownerUserId) {
}
