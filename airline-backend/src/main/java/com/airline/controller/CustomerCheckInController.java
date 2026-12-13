package com.airline.controller;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.airline.dto.CheckInDtos.*;
import com.airline.security.UserPrincipal;
import com.airline.service.CheckInService;

@RestController @Validated @RequestMapping("/api/check-in") @CrossOrigin(origins="http://localhost:4200")
public class CustomerCheckInController {
    private final CheckInService service;
    public CustomerCheckInController(CheckInService service){this.service=service;}
    @GetMapping("/mine") public List<BookingCheckInView> mine(@AuthenticationPrincipal UserPrincipal user){return service.mine(user.userId());}
    @GetMapping("/booking/{bookingId}") public BookingCheckInView booking(@PathVariable Long bookingId,@AuthenticationPrincipal UserPrincipal user){return service.booking(bookingId,user.userId());}
    @PostMapping("/{bookingId}") public List<BoardingPassView> checkIn(@PathVariable Long bookingId,@AuthenticationPrincipal UserPrincipal user,@Valid @RequestBody CheckInRequest request){return service.checkIn(bookingId,user.userId(),request);}
}
