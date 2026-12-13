package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.CancellationRefund;
import com.airline.repository.CancellationRefundRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/cancellations")
@CrossOrigin(origins = "http://localhost:4200")
public class CancellationRefundController extends CrudController<CancellationRefund> {

    public CancellationRefundController(
            CancellationRefundRepository repository,
            CrudService service) {
        super(repository, service);
    }
}