package com.airline.controller;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.dto.SeatAvailabilityResponse;
import com.airline.entity.Flight;
import com.airline.repository.FlightRepository;
import com.airline.service.BookingService;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/flights")
@CrossOrigin(origins = "http://localhost:4200")
public class FlightController extends CrudController<Flight> {

    private final BookingService bookingService;

    public FlightController(
            FlightRepository repository,
            CrudService service,
            BookingService bookingService) {
        super(repository, service);
        this.bookingService = bookingService;
    }

    @GetMapping("/{flightId}/seats")
    public List<SeatAvailabilityResponse> getSeatAvailability(@PathVariable Long flightId) {
        return bookingService.getSeatAvailability(flightId);
    }
}
