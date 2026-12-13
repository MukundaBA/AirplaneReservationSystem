package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Booking;
import com.airline.repository.BookingRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "http://localhost:4200")
public class BookingController extends CrudController<Booking> {

    public BookingController(BookingRepository repository, CrudService service) {
        super(repository, service);
    }
}