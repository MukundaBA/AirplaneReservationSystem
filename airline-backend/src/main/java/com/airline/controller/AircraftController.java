package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Aircraft;
import com.airline.repository.AircraftRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/aircraft")
@CrossOrigin(origins = "http://localhost:4200")
public class AircraftController extends CrudController<Aircraft> {

    public AircraftController(AircraftRepository repository, CrudService service) {
        super(repository, service);
    }
}