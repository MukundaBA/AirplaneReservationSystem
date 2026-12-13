package com.airline.controller;

import static com.airline.dto.BaggageDtos.*;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.security.UserPrincipal;
import com.airline.service.BaggageService;
import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/api/baggage")
@CrossOrigin(origins = "http://localhost:4200")
public class CustomerBaggageController {
    private final BaggageService service;
    public CustomerBaggageController(BaggageService service) { this.service=service; }

    @GetMapping("/mine")
    public List<BaggageView> mine(@AuthenticationPrincipal UserPrincipal user) {
        return service.mine(user.userId());
    }

    @GetMapping("/booking/{bookingId}")
    public BaggageBookingView booking(@PathVariable Long bookingId,@AuthenticationPrincipal UserPrincipal user) {
        return service.booking(bookingId,user.userId());
    }

    @PostMapping("/quote")
    public BaggageQuoteView quote(@Valid @RequestBody BaggageRequest request,@AuthenticationPrincipal UserPrincipal user) {
        return service.quote(request,user.userId());
    }

    @PostMapping("/register")
    public BaggageView register(@Valid @RequestBody BaggageRequest request,@AuthenticationPrincipal UserPrincipal user) {
        return service.register(request,user.userId());
    }

    @GetMapping("/{baggageId}/tracking")
    public List<BaggageHistoryView> tracking(@PathVariable Long baggageId,@AuthenticationPrincipal UserPrincipal user) {
        return service.tracking(baggageId,user.userId());
    }
}
