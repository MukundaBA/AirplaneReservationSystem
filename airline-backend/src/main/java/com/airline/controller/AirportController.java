package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Airport;
import com.airline.repository.AirportRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/airports")
@CrossOrigin(origins = "http://localhost:4200")
public class AirportController extends CrudController<Airport> {

    public AirportController(AirportRepository repository, CrudService service) {
        super(repository, service);
    }
}