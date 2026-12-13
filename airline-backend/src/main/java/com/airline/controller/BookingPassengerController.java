package com.airline.controller;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.airline.entity.BookingPassenger;
import com.airline.entity.BookingPassengerId;
import com.airline.repository.BookingPassengerRepository;

@RestController
@RequestMapping("/api/booking-passengers")
@CrossOrigin(origins = "http://localhost:4200")
public class BookingPassengerController {

    private final BookingPassengerRepository repository;

    public BookingPassengerController(BookingPassengerRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<BookingPassenger> getAll() {
        return repository.findAll();
    }

    @PostMapping
    public BookingPassenger create(@RequestBody BookingPassenger item) {
        return repository.save(item);
    }

    @GetMapping("/{bookingId}/{passengerId}")
    public BookingPassenger getById(
            @PathVariable Long bookingId,
            @PathVariable Long passengerId) {

        BookingPassengerId id = new BookingPassengerId();
        id.booking = bookingId;
        id.passenger = passengerId;

        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));
    }

    @DeleteMapping("/{bookingId}/{passengerId}")
    public String delete(
            @PathVariable Long bookingId,
            @PathVariable Long passengerId) {

        BookingPassengerId id = new BookingPassengerId();
        id.booking = bookingId;
        id.passenger = passengerId;

        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        }
        repository.deleteById(id);
        return "Booking passenger deleted";
    }
}