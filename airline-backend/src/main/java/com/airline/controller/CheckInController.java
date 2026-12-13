package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.CheckIn;
import com.airline.repository.CheckInRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/checkins")
@CrossOrigin(origins = "http://localhost:4200")
public class CheckInController extends CrudController<CheckIn> {

    public CheckInController(CheckInRepository repository, CrudService service) {
        super(repository, service);
    }
}