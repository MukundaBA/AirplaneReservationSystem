package com.airline.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.airline.dto.BookingPassengerRequest;
import com.airline.entity.Booking;
import com.airline.entity.BookingPassenger;
import com.airline.entity.BookingPassengerId;
import com.airline.entity.Passenger;
import com.airline.repository.BookingPassengerRepository;
import com.airline.repository.BookingRepository;
import com.airline.repository.PassengerRepository;
import com.airline.service.DeletionPolicyService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/booking-passengers")
@CrossOrigin(origins = "http://localhost:4200")
@PreAuthorize("hasRole('ADMIN')")
public class BookingPassengerController {

    private final BookingPassengerRepository repository;
    private final BookingRepository bookingRepository;
    private final PassengerRepository passengerRepository;
    private final DeletionPolicyService deletionPolicy;

    public BookingPassengerController(
            BookingPassengerRepository repository,
            BookingRepository bookingRepository,
            PassengerRepository passengerRepository,
            DeletionPolicyService deletionPolicy) {
        this.repository = repository;
        this.bookingRepository = bookingRepository;
        this.passengerRepository = passengerRepository;
        this.deletionPolicy = deletionPolicy;
    }

    @GetMapping
    public List<BookingPassenger> getAll() {
        return repository.findAll();
    }

    @PostMapping
    @Transactional
    public BookingPassenger create(@Valid @RequestBody BookingPassengerRequest request) {
        if (request.bookingId() == null || request.passengerId() == null) {
            throw badRequest("Choose an existing booking and passenger.");
        }
        Booking booking = bookingRepository.findById(request.bookingId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Booking not found: " + request.bookingId()));
        Passenger passenger = passengerRepository.findById(request.passengerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Passenger not found: " + request.passengerId()));
        BookingPassengerId id = id(booking.bookingId, passenger.passengerId);
        if (repository.existsById(id)) {
            throw conflict("This passenger is already associated with the selected booking.");
        }
        ensureSequenceAvailable(booking.bookingId, request.passengerSequence(), null);

        BookingPassenger item = new BookingPassenger();
        item.booking = booking;
        item.passenger = passenger;
        applyDetails(item, request);
        return repository.saveAndFlush(item);
    }

    @GetMapping("/{bookingId}/{passengerId}")
    public BookingPassenger getById(
            @PathVariable Long bookingId,
            @PathVariable Long passengerId) {
        return repository.findById(id(bookingId, passengerId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking-passenger link not found."));
    }

    @PutMapping("/{bookingId}/{passengerId}")
    @Transactional
    public BookingPassenger update(
            @PathVariable Long bookingId,
            @PathVariable Long passengerId,
            @Valid @RequestBody BookingPassengerRequest request) {
        if ((request.bookingId() != null && !request.bookingId().equals(bookingId))
                || (request.passengerId() != null && !request.passengerId().equals(passengerId))) {
            throw badRequest("The booking and passenger keys cannot be changed when editing a link.");
        }
        BookingPassenger item = repository.findById(id(bookingId, passengerId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking-passenger link not found."));
        ensureSequenceAvailable(bookingId, request.passengerSequence(), passengerId);
        applyDetails(item, request);
        return repository.saveAndFlush(item);
    }

    @DeleteMapping("/{bookingId}/{passengerId}")
    @Transactional
    public String delete(
            @PathVariable Long bookingId,
            @PathVariable Long passengerId) {
        BookingPassengerId id = id(bookingId, passengerId);
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking-passenger link not found.");
        }
        deletionPolicy.assertBookingPassengerLinkCanDelete(bookingId, passengerId);
        repository.deleteById(id);
        return "Booking passenger deleted";
    }

    private void applyDetails(BookingPassenger item, BookingPassengerRequest request) {
        item.passengerSequence = request.passengerSequence();
        item.passengerType = request.passengerType();
        item.specialRequest = request.specialRequest();
    }

    private void ensureSequenceAvailable(Long bookingId, Integer sequence, Long currentPassengerId) {
        if (repository.countSequenceConflicts(bookingId, sequence, currentPassengerId) > 0) {
            throw conflict("Passenger sequence " + sequence + " is already used in this booking.");
        }
    }

    private BookingPassengerId id(Long bookingId, Long passengerId) {
        BookingPassengerId id = new BookingPassengerId();
        id.booking = bookingId;
        id.passenger = passengerId;
        return id;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
