package com.airline.controller;

import static com.airline.dto.BaggageDtos.*;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.airline.security.UserPrincipal;
import com.airline.service.BaggageService;
import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/api/admin/baggage")
@CrossOrigin(origins = "http://localhost:4200")
@PreAuthorize("hasRole('ADMIN')")
public class AdminBaggageController {
    private final BaggageService service;
    public AdminBaggageController(BaggageService service) { this.service=service; }

    @GetMapping
    public List<BaggageView> search(@RequestParam(required=false) String pnr,
            @RequestParam(required=false) String baggageTag,
            @RequestParam(required=false) String flightNumber,
            @RequestParam(required=false) String status) {
        return service.adminSearch(pnr,baggageTag,flightNumber,status);
    }

    @GetMapping("/summary")
    public BaggageSummary summary() { return service.summary(); }

    @GetMapping("/{baggageId}/tracking")
    public List<BaggageHistoryView> tracking(@PathVariable Long baggageId) {
        return service.adminTracking(baggageId);
    }

    @PutMapping("/{baggageId}/status")
    public BaggageView status(@PathVariable Long baggageId,@Valid @RequestBody BaggageStatusRequest request,
            @AuthenticationPrincipal UserPrincipal user) {
        return service.updateStatus(baggageId,request.status(),request.note(),user.userId());
    }
}
