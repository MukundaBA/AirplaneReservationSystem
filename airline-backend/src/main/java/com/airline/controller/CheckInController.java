package com.airline.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.CheckIn;
import com.airline.repository.CheckInRepository;
import com.airline.service.BookingService;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/checkins")
@CrossOrigin(origins = "http://localhost:4200")
public class CheckInController extends CrudController<CheckIn> {

    private final BookingService bookingService;

    public CheckInController(
            CheckInRepository repository,
            CrudService service,
            BookingService bookingService) {
        super(repository, service);
        this.bookingService = bookingService;
    }

    @Override
    @PostMapping
    public CheckIn create(@RequestBody CheckIn checkIn) {
        throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.CONFLICT,
                "Use the booking check-in endpoint so eligibility and boarding pass rules are applied.");
    }

    @Override @org.springframework.web.bind.annotation.PutMapping("/{id}")
    public CheckIn update(@org.springframework.web.bind.annotation.PathVariable Long id,@RequestBody CheckIn checkIn) {
        throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Check-in records are immutable.");
    }

    @Override @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    public String delete(@org.springframework.web.bind.annotation.PathVariable Long id) {
        throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Check-in history cannot be deleted.");
    }
}
