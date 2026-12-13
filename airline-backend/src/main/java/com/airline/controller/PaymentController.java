package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Payment;
import com.airline.repository.PaymentRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "http://localhost:4200")
public class PaymentController extends CrudController<Payment> {

    public PaymentController(PaymentRepository repository, CrudService service) {
        super(repository, service);
    }
}