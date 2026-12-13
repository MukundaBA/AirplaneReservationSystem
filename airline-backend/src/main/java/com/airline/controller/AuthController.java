package com.airline.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.airline.dto.AuthDtos.*;
import com.airline.service.AuthService;
import com.airline.security.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController @RequestMapping("/api/auth") @CrossOrigin(origins="http://localhost:4200")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth){this.auth=auth;}
    @PostMapping("/register") public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request){return ResponseEntity.status(HttpStatus.CREATED).body(auth.register(request));}
    @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest request){return auth.login(request);}
    @GetMapping("/me") @PreAuthorize("isAuthenticated()") public UserResponse me(@AuthenticationPrincipal UserPrincipal user){return new UserResponse(user.userId(),user.fullName(),user.email(),user.role());}
}
