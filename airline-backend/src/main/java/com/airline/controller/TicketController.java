package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Ticket;
import com.airline.repository.TicketRepository;
import com.airline.service.BookingService;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/tickets")
@CrossOrigin(origins = "http://localhost:4200")
public class TicketController extends CrudController<Ticket> {

    private final BookingService bookingService;

    public TicketController(
            TicketRepository repository,
            CrudService service,
            BookingService bookingService) {
        super(repository, service);
        this.bookingService = bookingService;
    }

    @Override
    @PostMapping
    public Ticket create(@RequestBody Ticket ticket) {
        return bookingService.createTicket(ticket);
    }

    @Override
    @PutMapping("/{id}")
    public Ticket update(@PathVariable Long id, @RequestBody Ticket ticket) {
        return bookingService.updateTicket(id, ticket);
    }

    @Override
    @DeleteMapping("/{id}")
    public String delete(@PathVariable Long id) {
        bookingService.deleteTicket(id);
        return "Ticket deleted";
    }
}
