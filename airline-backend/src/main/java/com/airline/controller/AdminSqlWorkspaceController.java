package com.airline.controller;

import static com.airline.sql.SqlWorkspaceDtos.*;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.airline.sql.SqlWorkspaceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/sql")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class AdminSqlWorkspaceController {
    private final SqlWorkspaceService service;

    public AdminSqlWorkspaceController(SqlWorkspaceService service) {
        this.service = service;
    }

    @GetMapping("/options")
    public OptionsResponse options() {
        return service.options();
    }

    @PostMapping("/execute")
    public ExecuteResponse execute(@Valid @RequestBody ExecuteRequest request) {
        return service.execute(request);
    }
}
