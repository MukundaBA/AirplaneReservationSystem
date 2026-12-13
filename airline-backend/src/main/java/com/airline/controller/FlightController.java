package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Flight;
import com.airline.repository.FlightRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/flights")
@CrossOrigin(origins = "http://localhost:4200")
public class FlightController extends CrudController<Flight> {

    public FlightController(FlightRepository repository, CrudService service) {
        super(repository, service);
    }
}