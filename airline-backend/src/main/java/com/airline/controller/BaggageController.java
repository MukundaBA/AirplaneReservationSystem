package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import com.airline.entity.Baggage;
import com.airline.repository.BaggageRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/baggage")
@CrossOrigin(origins = "http://localhost:4200")
@PreAuthorize("hasRole('ADMIN')")
public class BaggageController extends CrudController<Baggage> {

    public BaggageController(BaggageRepository repository, CrudService service) {
        super(repository, service);
    }
}
