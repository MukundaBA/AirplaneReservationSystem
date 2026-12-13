package com.airline.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TravelerRequest(
        @NotNull @Positive Long seatId,
        @NotBlank @Size(max = 80) String firstName,
        @Size(max = 80) String middleName,
        @NotBlank @Size(max = 80) String lastName,
        @NotNull @Past LocalDate dateOfBirth,
        @Size(max = 40) String gender,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Pattern(regexp = "\\+?[0-9][0-9 ()-]{6,19}") String phoneNumber,
        @Size(max = 40) String passportNumber,
        @NotBlank @Pattern(regexp = "Adult|Child|Infant") String passengerType) {
}
