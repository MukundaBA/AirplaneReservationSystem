package com.airline.security;

public record UserPrincipal(Long userId, String fullName, String email, String role) {}
