package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Seat;
import com.airline.repository.SeatRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/seats")
@CrossOrigin(origins = "http://localhost:4200")
public class SeatController extends CrudController<Seat> {

    public SeatController(SeatRepository repository, CrudService service) {
        super(repository, service);
    }
}