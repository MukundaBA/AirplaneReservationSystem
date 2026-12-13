package com.airline.controller;

import static com.airline.dto.AnalyticsDtos.*;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.airline.service.AdminAnalyticsService;
import com.airline.service.AnalyticsWindow;

@RestController
@RequestMapping("/api/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnalyticsController {
    private final AdminAnalyticsService service;
    public AdminAnalyticsController(AdminAnalyticsService service) { this.service = service; }

    @GetMapping("/overview")
    public Overview overview(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.overview(AnalyticsWindow.resolve(period, from, to));
    }
    @GetMapping("/bookings")
    public BookingAnalytics bookings(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.bookings(AnalyticsWindow.resolve(period, from, to));
    }
    @GetMapping("/revenue")
    public RevenueAnalytics revenue(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.revenue(AnalyticsWindow.resolve(period, from, to));
    }
    @GetMapping("/flights")
    public FlightAnalytics flights(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.flights(AnalyticsWindow.resolve(period, from, to));
    }
    @GetMapping("/passengers")
    public PassengerAnalytics passengers(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.passengers(AnalyticsWindow.resolve(period, from, to));
    }
    @GetMapping("/baggage")
    public BaggageAnalytics baggage(@RequestParam(defaultValue = "last30days") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.baggage(AnalyticsWindow.resolve(period, from, to));
    }
}
