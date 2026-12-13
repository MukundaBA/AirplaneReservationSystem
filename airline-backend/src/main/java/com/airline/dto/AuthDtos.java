package com.airline.dto;

import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}
    public record RegisterRequest(@NotBlank @Size(max=160) String fullName, @NotBlank @Email @Size(max=254) String email,
            @NotBlank @Pattern(regexp="\\+?[0-9][0-9 ()-]{6,19}") String phoneNumber,
            @NotBlank @Size(min=8,max=72) String password, @NotBlank String passwordConfirmation) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record UserResponse(Long userId, String fullName, String email, String role) {}
    public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}
}
