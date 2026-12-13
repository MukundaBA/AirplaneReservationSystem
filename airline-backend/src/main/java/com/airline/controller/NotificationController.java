package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.entity.Notification;
import com.airline.repository.NotificationRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "http://localhost:4200")
public class NotificationController extends CrudController<Notification> {

    public NotificationController(NotificationRepository repository, CrudService service) {
        super(repository, service);
    }
}