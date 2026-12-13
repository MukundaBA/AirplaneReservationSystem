package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Terminal;
import com.airline.repository.TerminalRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/terminals")
@CrossOrigin(origins = "http://localhost:4200")
public class TerminalController extends CrudController<Terminal> {

    public TerminalController(TerminalRepository repository, CrudService service) {
        super(repository, service);
    }
}