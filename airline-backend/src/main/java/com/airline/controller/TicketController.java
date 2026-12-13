package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Ticket;
import com.airline.repository.TicketRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/tickets")
@CrossOrigin(origins = "http://localhost:4200")
public class TicketController extends CrudController<Ticket> {

    public TicketController(TicketRepository repository, CrudService service) {
        super(repository, service);
    }
}