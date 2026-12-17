package com.airline.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.dto.AdminCustomerResponse;
import com.airline.repository.AuthUserRepository;

@RestController
@RequestMapping("/api/admin/customers")
@CrossOrigin(origins = "http://localhost:4200")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCustomerController {

    private final AuthUserRepository users;

    public AdminCustomerController(AuthUserRepository users) {
        this.users = users;
    }

    @GetMapping
    public List<AdminCustomerResponse> getCustomers() {
        return users.findAllByRoleIgnoreCaseOrderByFullNameAsc("CUSTOMER").stream()
                .map(user -> new AdminCustomerResponse(user.userId, user.fullName, user.email))
                .toList();
    }
}
