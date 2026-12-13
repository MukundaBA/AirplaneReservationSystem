package com.airline.service;

import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.airline.dto.AuthDtos.*;
import com.airline.entity.AuthUser;
import com.airline.entity.Passenger;
import com.airline.repository.AuthUserRepository;
import com.airline.repository.PassengerRepository;
import com.airline.security.JwtService;
import com.airline.security.UserPrincipal;

@Service
public class AuthService {
    private final AuthUserRepository users; private final PassengerRepository passengers;
    private final PasswordEncoder encoder; private final JwtService jwt;
    public AuthService(AuthUserRepository users, PassengerRepository passengers, PasswordEncoder encoder, JwtService jwt) {
        this.users=users; this.passengers=passengers; this.encoder=encoder; this.jwt=jwt;
    }
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.password().equals(request.passwordConfirmation())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password confirmation does not match.");
        String email=request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already exists for this email.");
        if (request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes.");
        String[] name=request.fullName().trim().split("\\s+",2);
        Passenger passenger=passengers.findAllByEmailAddressIgnoreCase(email).stream().findFirst().orElseGet(Passenger::new);
        passenger.firstName=name[0]; passenger.lastName=name.length>1?name[1]:"";
        passenger.country=passenger.country==null?"India":passenger.country; passenger.emailAddresses.add(email); passenger.phoneNumbers.add(request.phoneNumber().trim());
        passenger=passengers.saveAndFlush(passenger);
        AuthUser user=new AuthUser(); user.fullName=request.fullName().trim(); user.email=email; user.phoneNumber=request.phoneNumber().trim();
        user.passwordHash=encoder.encode(request.password()); user.role="CUSTOMER"; user.passenger=passenger;
        return response(users.saveAndFlush(user));
    }
    @Transactional(readOnly=true)
    public AuthResponse login(LoginRequest request) {
        AuthUser user=users.findByEmailIgnoreCase(request.email().trim()).orElseThrow(this::invalidCredentials);
        if (!encoder.matches(request.password(),user.passwordHash)) throw invalidCredentials();
        return response(user);
    }
    public AuthResponse response(AuthUser user) {
        UserPrincipal principal=new UserPrincipal(user.userId,user.fullName,user.email,user.role);
        return new AuthResponse(jwt.issue(principal),"Bearer",jwt.ttlMillis()/1000,
                new UserResponse(user.userId,user.fullName,user.email,user.role));
    }
    private ResponseStatusException invalidCredentials(){return new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Email or password is incorrect.");}
}
