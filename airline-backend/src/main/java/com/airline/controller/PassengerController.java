package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Passenger;
import com.airline.repository.PassengerRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/passengers")
@CrossOrigin(origins = "http://localhost:4200")
public class PassengerController extends CrudController<Passenger> {

    public PassengerController(
            PassengerRepository repository,
            CrudService service) {
        super(repository, service);
    }
}